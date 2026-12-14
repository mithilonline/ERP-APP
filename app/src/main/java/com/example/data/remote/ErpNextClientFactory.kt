package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object ErpNextClientFactory {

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

        val requestBuilder = original.newBuilder()
            .url(finalUrl)
            .header("Accept", "application/json")
            .header("X-Frappe-Client", "OrderPulse-Android")

        val isLoginRequest = finalUrl.encodedPath.endsWith("/api/method/login")
        if (!isLoginRequest) {
            val session = ErpNextConfig.getActiveSession()
            val sessionHost = session?.siteUrl?.let { "$it/".toHttpUrlOrNull()?.host }
            if (session != null &&
                session.sessionId.isNotBlank() &&
                !session.sessionId.equals("Guest", ignoreCase = true) &&
                sessionHost != null &&
                sessionHost.equals(finalUrl.host, ignoreCase = true)
            ) {
                requestBuilder.header("Cookie", "sid=${session.sessionId}")
            } else if (ErpNextConfig.hasStaticApiToken) {
                requestBuilder.header(
                    "Authorization",
                    "token ${ErpNextConfig.apiKey}:${ErpNextConfig.apiSecret}"
                )
            }
        }
        chain.proceed(requestBuilder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
        redactHeader("Authorization")
        redactHeader("Cookie")
        redactHeader("Set-Cookie")
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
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
            .addConverterFactory(MoshiConverterFactory.create(moshi))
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
