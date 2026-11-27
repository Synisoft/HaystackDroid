package de.seemoo.openhaystack_mobile.service

import android.util.Base64
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.seemoo.openhaystack_mobile.model.Beacon
import de.seemoo.openhaystack_mobile.model.LocationReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object FindMyFetcherService {
    private const val DEFAULT_GATEWAY = "https://gateway.icloud.com/acsnservice/fetch"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetchReportsForBeacons(
        beacons: List<Beacon>,
        appleId: String,
        searchPartyToken: String,
        customAnisetteServerUrl: String? = null,
        queryWindowMs: Long = 7 * 24 * 60 * 60 * 1000L
    ): List<LocationReport> = withContext(Dispatchers.IO) {
        if (beacons.isEmpty()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val startTimestamp = now - queryWindowMs
        val endTimestamp = now

        val idsArray = JsonArray()
        for (b in beacons) {
            idsArray.add(b.hashedKeyBase64)
        }

        val searchObj = JsonObject().apply {
            addProperty("startDate", startTimestamp)
            addProperty("endDate", endTimestamp)
            add("ids", idsArray)
        }

        val requestBodyJson = JsonObject().apply {
            val searchArray = JsonArray().apply { add(searchObj) }
            add("search", searchArray)
        }

        val authRaw = "$appleId:$searchPartyToken"
        val authBase64 = Base64.encodeToString(authRaw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        val anisetteHeaders = getAnisetteHeaders(customAnisetteServerUrl)

        val requestBuilder = Request.Builder()
            .url(DEFAULT_GATEWAY)
            .post(requestBodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("Authorization", "Basic $authBase64")

        for ((key, value) in anisetteHeaders) {
            requestBuilder.header(key, value)
        }

        val response = client.newCall(requestBuilder.build()).execute()
        val responseBodyStr = response.body?.string() ?: ""

        if (!response.isSuccessful) {
            throw Exception("SearchParty fetch failed with HTTP status ${response.code}: $responseBodyStr")
        }

        val responseJson = JsonParser.parseString(responseBodyStr).asJsonObject
        val resultsArray = if (responseJson.has("results")) responseJson.getAsJsonArray("results") else JsonArray()

        val decryptedReports = mutableListOf<LocationReport>()
        val beaconLookup = beacons.associateBy { it.hashedKeyBase64 }

        for (elem in resultsArray) {
            if (!elem.isJsonObject) continue
            val item = elem.asJsonObject

            val id = if (item.has("id") && !item.get("id").isJsonNull) item.get("id").asString else null
            val rawPayloadBase64 = if (item.has("payload") && !item.get("payload").isJsonNull) item.get("payload").asString else null
            val datePublishedMs = if (item.has("datePublished") && !item.get("datePublished").isJsonNull) item.get("datePublished").asLong else null
            val statusCode = if (item.has("statusCode")) item.get("statusCode").asInt else 0

            if (id != null && rawPayloadBase64 != null && beaconLookup.containsKey(id)) {
                val matchingBeacon = beaconLookup[id]!!
                val publishedAt = datePublishedMs ?: System.currentTimeMillis()

                val encryptedBytes = Base64.decode(rawPayloadBase64, Base64.NO_WRAP)
                val privateKeyBytes = CryptoService.hexToBytes(matchingBeacon.privateKeyHex)

                val report = CryptoService.decryptReportPayload(
                    privateKeyBytes = privateKeyBytes,
                    encryptedBlob = encryptedBytes,
                    publishedAt = publishedAt,
                    statusCode = statusCode
                )

                if (report != null) {
                    decryptedReports.add(report)
                    matchingBeacon.reports.add(report)
                    matchingBeacon.lastLocation = report
                    matchingBeacon.lastSeenAt = report.timestamp
                }
            }
        }

        decryptedReports
    }

    private suspend fun getAnisetteHeaders(serverUrl: String?): Map<String, String> = withContext(Dispatchers.IO) {
        if (!serverUrl.isNullOrEmpty()) {
            try {
                val req = Request.Builder().url(serverUrl).get().build()
                val resp = client.newCall(req).execute()
                if (resp.isSuccessful) {
                    val bodyStr = resp.body?.string() ?: ""
                    val json = JsonParser.parseString(bodyStr).asJsonObject
                    val map = mutableMapOf<String, String>()
                    for (entry in json.entrySet()) {
                        map[entry.key] = entry.value.asString
                    }
                    return@withContext map
                }
            } catch (_: Exception) {}
        }

        val utcFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        mapOf(
            "X-Apple-I-Client-Time" to utcFormat.format(Date()),
            "X-Apple-I-TimeZone" to TimeZone.getDefault().id,
            "X-Apple-I-MD-RINFO" to "17106176",
            "X-Apple-I-MD-LU" to "com.apple.dt.Xcode"
        )
    }
}
