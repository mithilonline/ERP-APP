package com.example.data.remote

import com.example.util.SessionExpiredException
import com.example.util.UnexpectedHtmlResponseException
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ErpNextClientFactory {

    private val htmlTitleRegex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private const val CLIENT_USER_AGENT = "OrderPulse-Android/1.0 (Linux; Android)"

    private val hostCookieStore = ConcurrentHashMap<String, ConcurrentHashMap<String, Cookie>>()

    /**
     * Preserves reverse-proxy, load-balancer, Cloudflare, and Frappe session cookies per host
     * across requests while ensuring `sid` stays synchronized with [ErpNextConfig.getActiveSession].
     */
    private val sessionCookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val hostKey = url.host.lowercase()
            val hostMap = hostCookieStore.getOrPut(hostKey) { ConcurrentHashMap() }
            val now = System.currentTimeMillis()
            for (cookie in cookies) {
                if (cookie.expiresAt < now) {
                    hostMap.remove(cookie.name)
                } else {
                    hostMap[cookie.name] = cookie
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val hostKey = url.host.lowercase()
            val hostMap = hostCookieStore[hostKey]
            val now = System.currentTimeMillis()
            val valid = mutableMapOf<String, Cookie>()
            if (hostMap != null) {
                val iterator = hostMap.entries.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    if (entry.value.expiresAt < now) {
                        iterator.remove()
                    } else if (entry.value.matches(url)) {
                        valid[entry.key] = entry.value
                    }
                }
            }

            // Always ensure the persisted Frappe `sid` cookie is attached for the matching host
            val isLogin = url.encodedPath.lowercase().endsWith("/api/method/login")
            if (!isLogin) {
                val session = ErpNextConfig.getActiveSession()
                val sessionHost = session?.siteUrl?.let { "$it/".toHttpUrlOrNull()?.host }
                if (session != null &&
                    session.sessionId.isNotBlank() &&
                    !session.sessionId.equals("Guest", ignoreCase = true) &&
                    sessionHost != null &&
                    sessionHost.equals(url.host, ignoreCase = true)
                ) {
                    valid["sid"] = Cookie.Builder()
                        .name("sid")
                        .value(session.sessionId)
                        .domain(url.host)
                        .path("/")
                        .secure()
                        .build()
                }
            }
            return valid.values.toList()
        }
    }

    fun clearCookies() {
        hostCookieStore.clear()
    }

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val authAndHttpsInterceptor = Interceptor { chain ->
        val original = chain.request()
        val activeBase = ErpNextConfig.rawBaseUrl
        val targetBaseUrl = if (ErpNextConfig.isValidHttpsUrl(activeBase)) {
            "$activeBase/".toHttpUrlOrNull()
        } else {
            null
        }

        val finalUrl = if (targetBaseUrl != null) {
            original.url.newBuilder()
                .scheme(targetBaseUrl.scheme)
                .host(targetBaseUrl.host)
                .port(targetBaseUrl.port)
                .build()
        } else {
            original.url
        }

        if (!finalUrl.isHttps) {
            throw IOException("Refusing to send ERPNext credentials over non-HTTPS transport.")
        }

        val requestPath = finalUrl.encodedPath.lowercase()
        val isLoginRequest = requestPath.endsWith("/api/method/login")
        val isLogoutRequest = requestPath.endsWith("/api/method/logout")
        val isPdfDownload = requestPath.contains("download_pdf")

        val requestBuilder = original.newBuilder()
            .url(finalUrl)
            .header("Accept", if (isPdfDownload) "application/pdf, */*" else "application/json")
            .header("User-Agent", CLIENT_USER_AGENT)
            .header("X-Frappe-Client", "OrderPulse-Android")

        // Tell Frappe this is an AJAX/API call so expired sessions return JSON 401/403
        // instead of issuing a browser 302 redirect to the HTML /login page.
        if (!isPdfDownload) {
            requestBuilder.header("X-Requested-With", "XMLHttpRequest")
        }

        if (!isLoginRequest) {
            val session = ErpNextConfig.getActiveSession()
            val sessionHost = session?.siteUrl?.let { "$it/".toHttpUrlOrNull()?.host }
            val hasMatchingSession = session != null &&
                session.sessionId.isNotBlank() &&
                !session.sessionId.equals("Guest", ignoreCase = true) &&
                sessionHost != null &&
                sessionHost.equals(finalUrl.host, ignoreCase = true)
            if (!hasMatchingSession && ErpNextConfig.hasStaticApiToken) {
                requestBuilder.header(
                    "Authorization",
                    "token ${ErpNextConfig.apiKey}:${ErpNextConfig.apiSecret}"
                )
            }
        }

        val response = chain.proceed(requestBuilder.build())
        if (isPdfDownload || isLogoutRequest) {
            return@Interceptor response
        }

        validateAndSanitizeJsonResponse(
            originalPath = requestPath,
            isLoginRequest = isLoginRequest,
            response = response
        )
    }

    internal fun validateAndSanitizeJsonResponse(
        originalPath: String,
        isLoginRequest: Boolean,
        response: Response
    ): Response {
        val finalUrl = response.request.url
        val finalPath = finalUrl.encodedPath.lowercase()
        val contentType = response.header("Content-Type").orEmpty().lowercase()
        val shortContentType = contentType.substringBefore(';').trim().ifBlank { "unknown" }

        // Detect silent redirect of an /api/ call to a web login or SSO page
        if (!isLoginRequest && originalPath.startsWith("/api/") && !finalPath.startsWith("/api/")) {
            val preview = runCatching { response.peekBody(4096).string() }.getOrDefault("")
            val isLoginRedirect = finalPath.contains("/login") ||
                finalPath.contains("oauth") ||
                finalPath.contains("sso") ||
                looksLikeLoginHtml(preview)
            response.close()
            if (isLoginRedirect) {
                throw SessionExpiredException("Your Frappe session expired (server redirected to $finalPath). Please sign in again.")
            }
            val pageTitle = extractHtmlTitle(preview)
            val detail = pageTitle?.let { " ($it)" } ?: ""
            throw UnexpectedHtmlResponseException(
                "ERPNext redirected API call to $finalPath$detail [HTTP ${response.code}, $shortContentType]. Check your server URL or sign in again."
            )
        }

        if (!response.isSuccessful) {
            return response
        }

        val peekedBytes = runCatching { response.peekBody(4096).bytes() }.getOrDefault(ByteArray(0))
        val hasUtf8Bom = peekedBytes.size >= 3 &&
            peekedBytes[0] == 0xEF.toByte() &&
            peekedBytes[1] == 0xBB.toByte() &&
            peekedBytes[2] == 0xBF.toByte()

        val previewWithoutBom = String(
            if (hasUtf8Bom) peekedBytes.copyOfRange(3, peekedBytes.size) else peekedBytes,
            Charsets.UTF_8
        ).trimStart()

        val hasXssiPrefix = previewWithoutBom.startsWith(")]}',")
        val previewText = if (hasXssiPrefix) {
            previewWithoutBom.removePrefix(")]}',").trimStart()
        } else {
            previewWithoutBom
        }

        val isHtmlResponse = contentType.contains("text/html") ||
            contentType.contains("application/xhtml") ||
            previewText.startsWith("<")

        if (isHtmlResponse) {
            response.close()
            throw buildHtmlResponseException(
                htmlSnippet = previewText,
                isLoginRequest = isLoginRequest,
                httpCode = response.code,
                host = finalUrl.host,
                path = finalPath
            )
        }

        if (previewText.isBlank()) {
            response.close()
            throw UnexpectedHtmlResponseException(
                "ERPNext returned an empty response [HTTP ${response.code}, $shortContentType on ${finalUrl.host}]. Check your server URL or sign in again."
            )
        }

        val firstChar = previewText.first()
        if (firstChar != '{' && firstChar != '[') {
            val snippet = previewText.take(80).replace(Regex("\\s+"), " ").trim()
            response.close()
            throw UnexpectedHtmlResponseException(
                "ERPNext returned non-JSON ($shortContentType on ${finalUrl.host}): \"$snippet\". Check your server URL or sign in again."
            )
        }

        // If the server prepended a UTF-8 BOM or XSSI guard `)]}',` before valid JSON, strip it cleanly
        if (hasUtf8Bom || hasXssiPrefix) {
            val fullBytes = response.body?.bytes() ?: ByteArray(0)
            var cleanedText = String(
                if (fullBytes.size >= 3 &&
                    fullBytes[0] == 0xEF.toByte() &&
                    fullBytes[1] == 0xBB.toByte() &&
                    fullBytes[2] == 0xBF.toByte()
                ) {
                    fullBytes.copyOfRange(3, fullBytes.size)
                } else {
                    fullBytes
                },
                Charsets.UTF_8
            ).trimStart()
            if (cleanedText.startsWith(")]}',")) {
                cleanedText = cleanedText.removePrefix(")]}',").trimStart()
            }
            val mediaType = response.body?.contentType()
            return response.newBuilder()
                .body(cleanedText.toByteArray(Charsets.UTF_8).toResponseBody(mediaType))
                .build()
        }

        return response
    }

    internal fun buildHtmlResponseException(
        htmlSnippet: String,
        isLoginRequest: Boolean,
        httpCode: Int = 200,
        host: String = "",
        path: String = ""
    ): IOException {
        val title = extractHtmlTitle(htmlSnippet)
        val lower = htmlSnippet.lowercase()
        val lowerTitle = title?.lowercase().orEmpty()
        val hostTag = host.takeIf { it.isNotBlank() }?.let { " on $it" }.orEmpty()

        if (!isLoginRequest && looksLikeLoginHtml(htmlSnippet)) {
            return SessionExpiredException(
                "Your Frappe session expired (server returned the login page$hostTag). Please sign in again."
            )
        }

        if (lower.contains("cloudflare") ||
            lowerTitle.contains("just a moment") ||
            lowerTitle.contains("attention required") ||
            lower.contains("cf-browser-verification") ||
            lower.contains("enable javascript and cookies")
        ) {
            return UnexpectedHtmlResponseException(
                "ERPNext server's security/Cloudflare firewall$hostTag returned a verification webpage instead of JSON [HTTP $httpCode]. Switch networks or allow API traffic."
            )
        }

        if (lowerTitle.contains("updating") ||
            lowerTitle.contains("maintenance") ||
            lowerTitle.contains("waking") ||
            lowerTitle.contains("bad gateway") ||
            lowerTitle.contains("service unavailable") ||
            lowerTitle.contains("not found") ||
            lower.contains("site is updating") ||
            lower.contains("does not exist") ||
            lower.contains("site not found")
        ) {
            val label = title ?: "server maintenance or unavailable"
            return UnexpectedHtmlResponseException(
                "ERPNext$hostTag returned a webpage ($label) instead of JSON [HTTP $httpCode]. Check that your ERPNext site is online and verify the server URL."
            )
        }

        val titleSuffix = title?.let { " ($it)" } ?: ""
        val pathSuffix = path.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
        return UnexpectedHtmlResponseException(
            "ERPNext$hostTag returned an HTML webpage$titleSuffix instead of JSON [HTTP $httpCode]$pathSuffix. Check your server URL or sign out and sign in again."
        )
    }

    private fun looksLikeLoginHtml(html: String): Boolean {
        val lower = html.lowercase()
        return lower.contains("id=\"login_email\"") ||
            lower.contains("for=\"login_email\"") ||
            lower.contains("frappe.login") ||
            (lower.contains("page-card-head") && lower.contains("login")) ||
            (lower.contains("<title") && (extractHtmlTitle(html)?.lowercase()?.contains("login") == true))
    }

    private fun extractHtmlTitle(html: String): String? {
        val raw = htmlTitleRegex.find(html)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = raw.replace(Regex("<[^>]*>"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.takeIf { it.isNotBlank() }?.take(60)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
        redactHeader("Authorization")
        redactHeader("Cookie")
        redactHeader("Set-Cookie")
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(sessionCookieJar)
            .addInterceptor(authAndHttpsInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun createService(): ErpNextApiService {
        return Retrofit.Builder()
            .baseUrl(ErpNextConfig.normalizedBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi).asLenient())
            .build()
            .create(ErpNextApiService::class.java)
    }

    /**
     * Safely encodes Frappe REST API filter tuples as JSON using Moshi so user-entered
     * values (such as phone numbers or customer names) cannot break or inject filter syntax.
     */
    fun encodeFilters(filters: List<List<Any>>): String {
        val innerType = Types.newParameterizedType(List::class.java, Any::class.java)
        val outerType = Types.newParameterizedType(List::class.java, innerType)
        val adapter = moshi.adapter<List<List<Any>>>(outerType)
        return adapter.toJson(filters)
    }
}
