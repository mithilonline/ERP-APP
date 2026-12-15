package com.example.util

import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Thrown internally when an online-only action is invoked while the device has no internet connection.
 */
class OfflineException(
    message: String = "No internet connection. Please check Wi-Fi or mobile data and try again."
) : IOException(message)

/**
 * Thrown when the Frappe server rejects the stored session cookie (401, Guest user, or redirect to /login).
 */
class SessionExpiredException(
    message: String = "Your Frappe session has expired. Please sign in again."
) : IOException(message)

/**
 * Thrown when an ERPNext JSON API endpoint unexpectedly returns HTML (e.g., maintenance, Cloudflare,
 * captive portal, or wrong server URL) or non-JSON text with an HTTP 2xx status.
 */
class UnexpectedHtmlResponseException(
    message: String
) : IOException(message)

/**
 * Translates low-level OkHttp, Retrofit, TLS, and Frappe ERPNext HTTP errors into clear,
 * plain-language messages without exposing raw stack traces or hostnames.
 */
object NetworkErrorMapper {

    fun isConnectivityError(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        while (cur != null) {
            if (cur is OfflineException ||
                cur is UnknownHostException ||
                cur is ConnectException ||
                cur is NoRouteToHostException ||
                cur is SocketTimeoutException ||
                cur is InterruptedIOException
            ) {
                return true
            }
            if (cur is IOException) {
                val msg = cur.message?.lowercase().orEmpty()
                if (msg.contains("unable to resolve host") ||
                    msg.contains("network is unreachable") ||
                    msg.contains("software caused connection abort") ||
                    msg.contains("connection reset") ||
                    msg.contains("failed to connect") ||
                    msg.contains("timeout")
                ) {
                    return true
                }
            }
            cur = cur.cause
        }
        return false
    }

    fun isAuthenticationError(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        while (cur != null) {
            if (cur is SessionExpiredException) return true
            if (cur is HttpException && cur.code() == 401) return true
            cur = cur.cause
        }
        return false
    }

    fun toUserMessage(throwable: Throwable): String {
        val rootCauseList = buildList {
            var cur: Throwable? = throwable
            while (cur != null && size < 10) {
                add(cur)
                cur = cur.cause
            }
        }
        rootCauseList.firstOrNull {
            it is OfflineException || it is SessionExpiredException || it is UnexpectedHtmlResponseException
        }?.let { matched ->
            return matched.message ?: "No internet connection. Check Wi-Fi or mobile data and try again."
        }
        if (rootCauseList.any { it is JsonEncodingException }) {
            return "ERPNext returned a non-JSON response (such as an HTML login, proxy, or maintenance page). Verify your server URL, sign out and sign in again, or check your network."
        }
        if (rootCauseList.any { it is JsonDataException }) {
            return "ERPNext returned an unexpected data format. Try syncing again or verify your Frappe server version."
        }
        if (rootCauseList.any { it is SocketTimeoutException || it is InterruptedIOException }) {
            return "ERPNext took too long to respond. Check your internet connection and try again."
        }
        if (rootCauseList.any { it is UnknownHostException || it is ConnectException || it is NoRouteToHostException }) {
            return "No internet connection or ERPNext server is unreachable. Check Wi-Fi or mobile data."
        }
        if (rootCauseList.any { it is SSLException }) {
            return "Secure HTTPS connection failed. Check your device date/time or ERPNext SSL certificate."
        }
        rootCauseList.filterIsInstance<HttpException>().firstOrNull()?.let { httpEx ->
            return mapHttpException(httpEx)
        }
        if (isConnectivityError(throwable)) {
            return "Connection dropped while talking to ERPNext. Your data is safe locally — retry when online."
        }
        val raw = throwable.message?.trim().orEmpty()
        if (raw.contains("JsonReader.setLenient", ignoreCase = true) ||
            raw.contains("malformed JSON", ignoreCase = true)
        ) {
            return "ERPNext returned a non-JSON response instead of JSON. Check your ERPNext server URL or sign out and sign in again."
        }
        return if (raw.isBlank()) {
            "Unable to reach Frappe ERPNext right now. Please try again."
        } else {
            raw.take(220)
        }
    }

    fun extractFrappeErrorBodyMessage(rawBody: String?): String? {
        return runCatching {
            val body = rawBody?.trim().orEmpty()
            if (body.isBlank() || !body.startsWith("{")) return null
            val json = JSONObject(body)

            // Frappe encodes user-facing validation errors inside `_server_messages`
            val rawServerMessages = json.optString("_server_messages", "")
            if (rawServerMessages.isNotBlank()) {
                val outer = JSONArray(rawServerMessages)
                if (outer.length() > 0) {
                    val innerText = outer.optString(0)
                    val parsed = runCatching { JSONObject(innerText).optString("message") }.getOrNull()
                    val clean = (parsed ?: innerText).replace(Regex("<[^>]*>"), "").trim()
                    if (clean.isNotBlank()) return clean.take(180)
                }
            }

            val directMessage = json.optString("message", "").replace(Regex("<[^>]*>"), "").trim()
            if (directMessage.isNotBlank() && !directMessage.equals("null", ignoreCase = true)) {
                return directMessage.take(180)
            }

            val excMsg = json.optString("exception", "").trim()
            if (excMsg.isNotBlank()) {
                val afterColon = excMsg.substringAfter(":", excMsg).replace(Regex("<[^>]*>"), "").trim()
                if (afterColon.isNotBlank()) return afterColon.take(180)
            }
            null
        }.getOrNull()
    }

    private fun mapHttpException(ex: HttpException): String {
        val code = ex.code()
        val serverMsg = extractFrappeErrorBodyMessage(runCatching { ex.response()?.errorBody()?.string() }.getOrNull())
        return when (code) {
            401 -> serverMsg ?: "Frappe authentication failed (401). Please sign in again."
            403 -> serverMsg ?: "Permission denied by ERPNext (403). Check your Frappe user role permissions."
            404 -> "ERPNext record or endpoint was not found (404)."
            408 -> "ERPNext request timed out (408). Please try again."
            417, 422 -> serverMsg ?: "ERPNext rejected the submission due to a validation rule (HTTP $code)."
            429 -> "Too many requests to ERPNext (429). Please wait a moment and try again."
            in 500..599 -> "ERPNext server is temporarily unavailable (HTTP $code). Please retry shortly."
            else -> serverMsg ?: "ERPNext returned an error (HTTP $code)."
        }
    }
}
