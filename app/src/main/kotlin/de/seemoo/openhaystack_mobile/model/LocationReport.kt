package de.seemoo.openhaystack_mobile.model

import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class LocationReport(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double,
    val confidence: Int = 100,
    val timestamp: Long,
    val publishedAt: Long,
    val statusCode: Int = 0,
    val rawPayloadBase64: String? = null
) {
    fun toCsvRow(beaconName: String): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateStr = isoFormat.format(Date(timestamp))
        return "\"$beaconName\",\"$dateStr\",$latitude,$longitude,$accuracy,$confidence,$statusCode"
    }

    fun toJsonObject(): JsonObject {
        val obj = JsonObject()
        obj.addProperty("latitude", latitude)
        obj.addProperty("longitude", longitude)
        obj.addProperty("accuracy", accuracy)
        obj.addProperty("confidence", confidence)
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        obj.addProperty("timestamp", isoFormat.format(Date(timestamp)))
        obj.addProperty("publishedAt", isoFormat.format(Date(publishedAt)))
        obj.addProperty("statusCode", statusCode)
        if (rawPayloadBase64 != null) {
            obj.addProperty("rawPayloadBase64", rawPayloadBase64)
        }
        return obj
    }

    companion object {
        fun fromJsonObject(obj: JsonObject): LocationReport {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fun parseDate(key: String): Long {
                return try {
                    val str = obj.get(key)?.asString
                    if (str != null) (isoFormat.parse(str)?.time ?: System.currentTimeMillis()) else System.currentTimeMillis()
                } catch (_: Exception) {
                    System.currentTimeMillis()
                }
            }

            return LocationReport(
                latitude = obj.get("latitude").asDouble,
                longitude = obj.get("longitude").asDouble,
                accuracy = obj.get("accuracy").asDouble,
                confidence = if (obj.has("confidence")) obj.get("confidence").asInt else 100,
                timestamp = parseDate("timestamp"),
                publishedAt = parseDate("publishedAt"),
                statusCode = if (obj.has("statusCode")) obj.get("statusCode").asInt else 0,
                rawPayloadBase64 = if (obj.has("rawPayloadBase64") && !obj.get("rawPayloadBase64").isJsonNull) obj.get("rawPayloadBase64").asString else null
            )
        }
    }
}
