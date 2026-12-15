package com.example

import com.example.data.remote.ErpNextClientFactory
import com.example.util.NetworkErrorMapper
import com.example.util.SessionExpiredException
import com.example.util.UnexpectedHtmlResponseException
import com.squareup.moshi.JsonEncodingException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ErpNextResponseValidationTest {

    private fun buildResponse(
        url: String,
        code: Int = 200,
        contentType: String = "application/json; charset=utf-8",
        bodyBytes: ByteArray
    ): Response {
        val request = Request.Builder().url(url).build()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "Error")
            .header("Content-Type", contentType)
            .body(bodyBytes.toResponseBody(contentType.toMediaType()))
            .build()
    }

    @Test
    fun validJsonObjectPassesThroughUntouched() {
        val json = """{"data":[{"name":"PROJ-0001"}]}"""
        val response = buildResponse(
            url = "https://erp.example.com/api/resource/Project",
            bodyBytes = json.toByteArray(Charsets.UTF_8)
        )
        val result = ErpNextClientFactory.validateAndSanitizeJsonResponse(
            originalPath = "/api/resource/project",
            isLoginRequest = false,
            response = response
        )
        assertEquals(json, result.body?.string())
    }

    @Test
    fun utf8BomPrefixIsStrippedCleanly() {
        val json = """{"message":"user@example.com"}"""
        val bomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + json.toByteArray(Charsets.UTF_8)
        val response = buildResponse(
            url = "https://erp.example.com/api/method/frappe.auth.get_logged_user",
            bodyBytes = bomBytes
        )
        val result = ErpNextClientFactory.validateAndSanitizeJsonResponse(
            originalPath = "/api/method/frappe.auth.get_logged_user",
            isLoginRequest = false,
            response = response
        )
        assertEquals(json, result.body?.string())
    }

    @Test
    fun redirectToLoginPageThrowsSessionExpired() {
        val html = "<!DOCTYPE html><html><head><title>Login</title></head><body><input id=\"login_email\"></body></html>"
        val response = buildResponse(
            url = "https://erp.example.com/login?redirect-to=/api/resource/Project",
            contentType = "text/html; charset=utf-8",
            bodyBytes = html.toByteArray(Charsets.UTF_8)
        )
        try {
            ErpNextClientFactory.validateAndSanitizeJsonResponse(
                originalPath = "/api/resource/project",
                isLoginRequest = false,
                response = response
            )
            fail("Expected SessionExpiredException")
        } catch (ex: SessionExpiredException) {
            assertTrue(ex.message.orEmpty().contains("expired", ignoreCase = true))
        }
    }

    @Test
    fun htmlLoginBodyOnApiEndpointThrowsSessionExpired() {
        val html = "<!DOCTYPE html><html><head><title>Login</title></head><body><form id=\"login_email\"></form></body></html>"
        val response = buildResponse(
            url = "https://erp.example.com/api/resource/Sales%20Order",
            contentType = "text/html; charset=utf-8",
            bodyBytes = html.toByteArray(Charsets.UTF_8)
        )
        try {
            ErpNextClientFactory.validateAndSanitizeJsonResponse(
                originalPath = "/api/resource/sales%20order",
                isLoginRequest = false,
                response = response
            )
            fail("Expected SessionExpiredException")
        } catch (ex: SessionExpiredException) {
            assertTrue(ex.message.orEmpty().contains("login", ignoreCase = true))
        }
    }

    @Test
    fun cloudflareChallengeThrowsDescriptiveHtmlException() {
        val html = "<!DOCTYPE html><html><head><title>Just a moment...</title></head><body>Cloudflare cf-browser-verification</body></html>"
        val response = buildResponse(
            url = "https://erp.example.com/api/resource/Item",
            contentType = "text/html; charset=utf-8",
            bodyBytes = html.toByteArray(Charsets.UTF_8)
        )
        try {
            ErpNextClientFactory.validateAndSanitizeJsonResponse(
                originalPath = "/api/resource/item",
                isLoginRequest = false,
                response = response
            )
            fail("Expected UnexpectedHtmlResponseException")
        } catch (ex: UnexpectedHtmlResponseException) {
            assertTrue(ex.message.orEmpty().contains("Cloudflare", ignoreCase = true))
        }
    }

    @Test
    fun maintenanceHtmlIncludesPageTitle() {
        val html = "<!DOCTYPE html><html><head><title>Site Updating</title></head><body>Please wait while site is updating.</body></html>"
        val response = buildResponse(
            url = "https://erp.example.com/api/resource/Project",
            contentType = "text/html; charset=utf-8",
            bodyBytes = html.toByteArray(Charsets.UTF_8)
        )
        try {
            ErpNextClientFactory.validateAndSanitizeJsonResponse(
                originalPath = "/api/resource/project",
                isLoginRequest = false,
                response = response
            )
            fail("Expected UnexpectedHtmlResponseException")
        } catch (ex: UnexpectedHtmlResponseException) {
            assertTrue(ex.message.orEmpty().contains("Site Updating", ignoreCase = true))
        }
    }

    @Test
    fun emptyOrPlainTextResponseThrowsDescriptiveException() {
        val response = buildResponse(
            url = "https://erp.example.com/api/resource/Project",
            contentType = "text/plain",
            bodyBytes = "Service temporarily paused".toByteArray(Charsets.UTF_8)
        )
        try {
            ErpNextClientFactory.validateAndSanitizeJsonResponse(
                originalPath = "/api/resource/project",
                isLoginRequest = false,
                response = response
            )
            fail("Expected UnexpectedHtmlResponseException")
        } catch (ex: UnexpectedHtmlResponseException) {
            assertTrue(ex.message.orEmpty().contains("non-JSON", ignoreCase = true))
        }
    }

    @Test
    fun xssiPrefixIsStrippedCleanly() {
        val json = """{"data":[{"name":"SO-001"}]}"""
        val response = buildResponse(
            url = "https://erp.example.com/api/resource/Sales%20Order",
            bodyBytes = ")]}',\n$json".toByteArray(Charsets.UTF_8)
        )
        val result = ErpNextClientFactory.validateAndSanitizeJsonResponse(
            originalPath = "/api/resource/sales%20order",
            isLoginRequest = false,
            response = response
        )
        assertEquals(json, result.body?.string())
    }

    @Test
    fun networkErrorMapperReplacesRawAndWrappedJsonEncodingException() {
        val raw = JsonEncodingException("Use JsonReader.setLenient(true) to accept malformed JSON at path $")
        val wrapped = IllegalStateException("wrapper", raw)
        val msg1 = NetworkErrorMapper.toUserMessage(raw)
        val msg2 = NetworkErrorMapper.toUserMessage(wrapped)
        assertTrue(!msg1.contains("JsonReader"))
        assertTrue(!msg2.contains("JsonReader"))
        assertTrue(msg1.contains("non-JSON", ignoreCase = true))
        assertTrue(msg2.contains("non-JSON", ignoreCase = true))
    }
}
