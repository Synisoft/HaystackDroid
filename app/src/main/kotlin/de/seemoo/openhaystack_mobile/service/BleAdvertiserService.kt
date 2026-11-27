package de.seemoo.openhaystack_mobile.service

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import de.seemoo.openhaystack_mobile.model.Beacon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BleAdvertiserService(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private var advertiseCallback: AdvertiseCallback? = null

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _advertisingBeaconId = MutableStateFlow<String?>(null)
    val advertisingBeaconId: StateFlow<String?> = _advertisingBeaconId.asStateFlow()

    fun isBleAdvertisingSupported(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        if (!adapter.isEnabled) return false
        return adapter.isMultipleAdvertisementSupported || adapter.bluetoothLeAdvertiser != null
    }

    /**
     * Builds the exact 27-byte Find My manufacturer-data payload for Apple ID 0x004C.
     * Record: 0x12, 0x19 (length 25), status (0x00), key bytes 6..27 (22 bytes), key bits (top 2 bits of byte 0), hint (0x00)
     */
    fun buildFindMyPayload(publicKey: ByteArray): ByteArray {
        require(publicKey.size == 28) { "Public key must be 28 bytes, got ${publicKey.size}" }
        val out = ByteArray(27)
        out[0] = 0x12.toByte()                                      // Find My type
        out[1] = 0x19.toByte()                                      // length: 25 bytes follow
        out[2] = 0x00.toByte()                                      // status byte
        System.arraycopy(publicKey, 6, out, 3, 22)                 // key bytes 6..27
        out[25] = ((publicKey[0].toInt() and 0xFF) shr 6).toByte()  // top 2 bits of byte 0
        out[26] = 0x00.toByte()                                     // hint
        return out
    }

    fun startAdvertising(beacon: Beacon, onError: (String) -> Unit = {}): Boolean {
        stopAdvertising()

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            onError("Bluetooth is turned off. Please enable Bluetooth.")
            return false
        }

        val advertiser = adapter.bluetoothLeAdvertiser
        if (!adapter.isMultipleAdvertisementSupported && advertiser == null) {
            onError("This device hardware (${android.os.Build.MODEL}) does not support BLE Peripheral Advertising.")
            return false
        }

        if (advertiser == null) {
            onError("BLE Advertiser unavailable on this device.")
            return false
        }

        val publicKey = CryptoService.hexToBytes(beacon.advertisedKeyHex)
        val payload = try {
            buildFindMyPayload(publicKey)
        } catch (e: Exception) {
            onError("Invalid advertised key: ${e.message}")
            return false
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .build()

        val advertiseData = AdvertiseData.Builder()
            .addManufacturerData(0x004C, payload) // 0x004C = 76 (Apple Inc.)
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .build()

        // Set state immediately for UI responsiveness
        _isAdvertising.value = true
        _advertisingBeaconId.value = beacon.id

        advertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                _isAdvertising.value = true
                _advertisingBeaconId.value = beacon.id
            }

            override fun onStartFailure(errorCode: Int) {
                _isAdvertising.value = false
                _advertisingBeaconId.value = null
                val reason = when (errorCode) {
                    ADVERTISE_FAILED_DATA_TOO_LARGE -> "Data payload too large for this device's Bluetooth stack"
                    ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Too many active BLE advertisers"
                    ADVERTISE_FAILED_ALREADY_STARTED -> "Advertising already started"
                    ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal Bluetooth driver error"
                    ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "BLE Advertising unsupported on this hardware (${android.os.Build.MODEL})"
                    else -> "BLE Advertising failed (code $errorCode)"
                }
                onError(reason)
            }
        }

        return try {
            advertiser.startAdvertising(settings, advertiseData, advertiseCallback)
            true
        } catch (e: SecurityException) {
            _isAdvertising.value = false
            _advertisingBeaconId.value = null
            onError("Bluetooth permissions required for advertising.")
            false
        } catch (e: Exception) {
            _isAdvertising.value = false
            _advertisingBeaconId.value = null
            onError("Advertising error: ${e.message}")
            false
        }
    }

    fun stopAdvertising() {
        val advertiser = bluetoothAdapter?.bluetoothLeAdvertiser
        if (advertiser != null && advertiseCallback != null) {
            try {
                advertiser.stopAdvertising(advertiseCallback)
            } catch (_: SecurityException) {
            } catch (_: Exception) {}
        }
        advertiseCallback = null
        _isAdvertising.value = false
        _advertisingBeaconId.value = null
    }
}
