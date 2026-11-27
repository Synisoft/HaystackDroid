package de.seemoo.openhaystack_mobile.model

data class BleScanResult(
    val advertisedKeyHex: String,
    val rssi: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val deviceAddress: String
)
