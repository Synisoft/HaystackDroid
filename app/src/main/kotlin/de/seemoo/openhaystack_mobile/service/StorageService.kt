package de.seemoo.openhaystack_mobile.service

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import de.seemoo.openhaystack_mobile.model.Beacon
import java.io.File

object StorageService {
    private const val PREFS_NAME = "openhaystack_prefs"
    private const val KEY_BEACONS = "openhaystack_beacons_v1"
    private const val KEY_APPLE_ID = "openhaystack_apple_id"
    private const val KEY_SEARCH_PARTY_TOKEN = "openhaystack_search_party_token"
    private const val KEY_ANISETTE_SERVER = "openhaystack_anisette_server"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun loadBeacons(context: Context): List<Beacon> {
        return try {
            val rawData = getPrefs(context).getString(KEY_BEACONS, null)
            if (rawData.isNullOrEmpty()) return emptyList()
            val array = JsonParser.parseString(rawData).asJsonArray
            val list = mutableListOf<Beacon>()
            for (elem in array) {
                if (elem.isJsonObject) {
                    list.add(Beacon.fromJsonObject(elem.asJsonObject))
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveBeacons(context: Context, beacons: List<Beacon>) {
        val array = JsonArray()
        for (b in beacons) {
            array.add(b.toJsonObject())
        }
        getPrefs(context).edit().putString(KEY_BEACONS, array.toString()).apply()
    }

    fun saveCredentials(
        context: Context,
        appleId: String,
        searchPartyToken: String,
        anisetteServer: String?
    ) {
        getPrefs(context).edit().apply {
            putString(KEY_APPLE_ID, appleId)
            putString(KEY_SEARCH_PARTY_TOKEN, searchPartyToken)
            putString(KEY_ANISETTE_SERVER, anisetteServer)
            apply()
        }
    }

    fun getCredentials(context: Context): Map<String, String?> {
        val prefs = getPrefs(context)
        return mapOf(
            "appleId" to prefs.getString(KEY_APPLE_ID, null),
            "searchPartyToken" to prefs.getString(KEY_SEARCH_PARTY_TOKEN, null),
            "anisetteServer" to prefs.getString(KEY_ANISETTE_SERVER, null)
        )
    }

    fun exportToFile(context: Context, beacons: List<Beacon>, isCsv: Boolean): File {
        val timestamp = System.currentTimeMillis()
        val ext = if (isCsv) "csv" else "json"
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "openhaystack_export_$timestamp.$ext")

        if (isCsv) {
            val sb = StringBuilder()
            sb.appendLine("beacon_name,beacon_id,timestamp,latitude,longitude,accuracy,confidence")
            for (beacon in beacons) {
                for (r in beacon.reports) {
                    val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                    val dateStr = isoFormat.format(java.util.Date(r.timestamp))
                    sb.appendLine("\"${beacon.name}\",\"${beacon.id}\",\"$dateStr\",${r.latitude},${r.longitude},${r.accuracy},${r.confidence}")
                }
            }
            file.writeText(sb.toString())
        } else {
            val array = JsonArray()
            for (b in beacons) {
                array.add(b.toJsonObject())
            }
            file.writeText(array.toString())
        }
        return file
    }

    fun importFromJson(rawJson: String): List<Beacon> {
        val array = JsonParser.parseString(rawJson).asJsonArray
        val list = mutableListOf<Beacon>()
        for (elem in array) {
            if (elem.isJsonObject) {
                list.add(Beacon.fromJsonObject(elem.asJsonObject))
            }
        }
        return list
    }
}
