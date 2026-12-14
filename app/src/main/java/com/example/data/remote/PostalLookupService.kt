package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class PostalLookupResult(
    val pincode: String,
    val city: String,
    val state: String,
    val country: String,
    val areaName: String = ""
)

/**
 * Looks up City, State, and Country from a postal PIN code using free public HTTPS databases
 * (primary: India Post API `api.postalpincode.in`, fallback: `api.zippopotam.us`).
 */
class PostalLookupService(
    private val isOnline: () -> Boolean = { true }
) {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun lookupByPincode(rawPincode: String): Result<PostalLookupResult> = withContext(Dispatchers.IO) {
        val digits = rawPincode.filter { it.isDigit() }
        if (digits.length != 6) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a 6-digit PIN code to auto-fill city and state.")
            )
        }

        if (!isOnline()) {
            return@withContext Result.failure(
                IllegalStateException("Offline — PIN auto-fill unavailable. Enter city and state manually.")
            )
        }

        // Primary: India Post public HTTPS API
        val indiaPostResult = runCatching { fetchFromIndiaPost(digits) }.getOrNull()
        if (indiaPostResult != null) {
            return@withContext Result.success(indiaPostResult)
        }

        // Fallback: Zippopotam.us public HTTPS API for India
        val zippoResult = runCatching { fetchFromZippopotam(digits) }.getOrNull()
        if (zippoResult != null) {
            return@withContext Result.success(zippoResult)
        }

        Result.failure(
            IllegalStateException("PIN code $digits could not be looked up. Enter city and state manually.")
        )
    }

    private fun fetchFromIndiaPost(pincode: String): PostalLookupResult? {
        val request = Request.Builder()
            .url("https://api.postalpincode.in/pincode/$pincode")
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || !body.startsWith("[")) return null

            val rootArray = JSONArray(body)
            if (rootArray.length() == 0) return null
            val firstEntry = rootArray.optJSONObject(0) ?: return null
            if (!firstEntry.optString("Status").equals("Success", ignoreCase = true)) return null

            val offices = firstEntry.optJSONArray("PostOffice") ?: return null
            if (offices.length() == 0) return null
            val office = offices.optJSONObject(0) ?: return null

            val district = office.optString("District").trim()
            val block = office.optString("Block").trim()
            val name = office.optString("Name").trim()
            val state = office.optString("State").trim()
            val country = office.optString("Country").trim().ifBlank { "India" }

            val city = when {
                district.isNotBlank() && !district.equals("NA", ignoreCase = true) -> district
                block.isNotBlank() && !block.equals("NA", ignoreCase = true) -> block
                else -> name
            }
            if (city.isBlank() && state.isBlank()) return null

            return PostalLookupResult(
                pincode = pincode,
                city = city,
                state = state,
                country = country,
                areaName = name
            )
        }
    }

    private fun fetchFromZippopotam(pincode: String): PostalLookupResult? {
        val request = Request.Builder()
            .url("https://api.zippopotam.us/in/$pincode")
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || !body.startsWith("{")) return null

            val root = JSONObject(body)
            val country = root.optString("country").trim().ifBlank { "India" }
            val places = root.optJSONArray("places") ?: return null
            if (places.length() == 0) return null
            val place = places.optJSONObject(0) ?: return null

            val city = place.optString("place name").trim()
            val state = place.optString("state").trim()
            if (city.isBlank() && state.isBlank()) return null

            return PostalLookupResult(
                pincode = pincode,
                city = city,
                state = state,
                country = country,
                areaName = city
            )
        }
    }
}
