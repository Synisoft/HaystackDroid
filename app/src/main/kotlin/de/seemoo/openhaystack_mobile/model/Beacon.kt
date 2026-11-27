package de.seemoo.openhaystack_mobile.model

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class Beacon(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    val privateKeyHex: String,
    val publicKeyHex: String,
    val advertisedKeyHex: String,
    val hashedKeyBase64: String,
    var colorValue: Long = 0xFF2196F3L,
    var iconName: String = "tag",
    var updateIntervalDays: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    var lastSeenAt: Long? = null,
    var lastLocation: LocationReport? = null,
    val reports: MutableList<LocationReport> = mutableListOf()
) {
    fun toJsonObject(): JsonObject {
        val obj = JsonObject()
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        obj.addProperty("id", id)
        obj.addProperty("name", name)
        obj.addProperty("privateKeyHex", privateKeyHex)
        obj.addProperty("publicKeyHex", publicKeyHex)
        obj.addProperty("advertisedKeyHex", advertisedKeyHex)
        obj.addProperty("hashedKeyBase64", hashedKeyBase64)
        obj.addProperty("colorValue", colorValue)
        obj.addProperty("iconName", iconName)
        obj.addProperty("updateIntervalDays", updateIntervalDays)
        obj.addProperty("createdAt", isoFormat.format(Date(createdAt)))
        if (lastSeenAt != null) {
            obj.addProperty("lastSeenAt", isoFormat.format(Date(lastSeenAt!!)))
        }
        if (lastLocation != null) {
            obj.add("lastLocation", lastLocation!!.toJsonObject())
        }
        val reportsArray = JsonArray()
        for (r in reports) {
            reportsArray.add(r.toJsonObject())
        }
        obj.add("reports", reportsArray)
        return obj
    }

    fun exportToJsonString(): String {
        val gson = GsonBuilder().setPrettyPrinting().create()
        return gson.toJson(toJsonObject())
    }

    fun exportToCsvString(): String {
        val sb = StringBuilder()
        sb.appendLine("beacon_name,timestamp,latitude,longitude,accuracy,confidence,status_code")
        for (report in reports) {
            sb.appendLine(report.toCsvRow(name))
        }
        return sb.toString()
    }

    companion object {
        fun fromJsonObject(obj: JsonObject): Beacon {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fun parseDate(key: String): Long? {
                if (!obj.has(key) || obj.get(key).isJsonNull) return null
                return try {
                    isoFormat.parse(obj.get(key).asString)?.time
                } catch (_: Exception) {
                    null
                }
            }

            val reportsList = mutableListOf<LocationReport>()
            if (obj.has("reports") && obj.get("reports").isJsonArray) {
                val arr = obj.getAsJsonArray("reports")
                for (elem in arr) {
                    if (elem.isJsonObject) {
                        reportsList.add(LocationReport.fromJsonObject(elem.asJsonObject))
                    }
                }
            }

            val lastLoc = if (obj.has("lastLocation") && obj.get("lastLocation").isJsonObject) {
                LocationReport.fromJsonObject(obj.getAsJsonObject("lastLocation"))
            } else null

            return Beacon(
                id = if (obj.has("id")) obj.get("id").asString else UUID.randomUUID().toString(),
                name = obj.get("name").asString,
                privateKeyHex = obj.get("privateKeyHex").asString,
                publicKeyHex = obj.get("publicKeyHex").asString,
                advertisedKeyHex = obj.get("advertisedKeyHex").asString,
                hashedKeyBase64 = obj.get("hashedKeyBase64").asString,
                colorValue = if (obj.has("colorValue")) obj.get("colorValue").asLong else 0xFF2196F3L,
                iconName = if (obj.has("iconName")) obj.get("iconName").asString else "tag",
                updateIntervalDays = if (obj.has("updateIntervalDays")) obj.get("updateIntervalDays").asInt else 1,
                createdAt = parseDate("createdAt") ?: System.currentTimeMillis(),
                lastSeenAt = parseDate("lastSeenAt"),
                lastLocation = lastLoc,
                reports = reportsList
            )
        }
    }
}
