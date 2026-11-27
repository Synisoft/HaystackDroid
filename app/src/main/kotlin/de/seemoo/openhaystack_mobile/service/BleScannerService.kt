package de.seemoo.openhaystack_mobile.service

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import de.seemoo.openhaystack_mobile.model.Beacon
import de.seemoo.openhaystack_mobile.model.BleScanResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class BleScannerService(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private var scanCallback: ScanCallback? = null
    private var isScanningInternal = false
    val isScanning: Boolean get() = isScanningInternal

    private val _nearbyFlow = MutableSharedFlow<BleScanResult>(extraBufferCapacity = 64)
    val nearbyFlow: SharedFlow<BleScanResult> = _nearbyFlow.asSharedFlow()

    fun startScanning(beaconsToMatch: List<Beacon>) {
        if (isScanningInternal) return
        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: return

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
            .build()

        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                result ?: return
                val scanRecord = result.scanRecord ?: return
                // Apple Company ID: 76 (0x004C)
                val manufacturerData = scanRecord.getManufacturerSpecificData(76) ?: return

                // Find My payload: length >= 25, byte[0] == 0x12
                if (manufacturerData.size >= 25 && manufacturerData[0] == 0x12.toByte()) {
                    val keyBytes = if (manufacturerData.size >= 27) {
                        manufacturerData.copyOfRange(2, 26)
                    } else {
                        manufacturerData.copyOfRange(3, 25)
                    }
                    val keyHex = keyBytes.joinToString("") { "%02x".format(it) }

                    val match = beaconsToMatch.find { b ->
                        b.advertisedKeyHex.lowercase().startsWith(keyHex.lowercase()) ||
                                keyHex.lowercase().startsWith(b.advertisedKeyHex.lowercase().take(keyHex.length))
                    }
                    if (match != null) {
                        match.lastSeenAt = System.currentTimeMillis()
                    }

                    _nearbyFlow.tryEmit(
                        BleScanResult(
                            advertisedKeyHex = keyHex,
                            rssi = result.rssi,
                            timestamp = System.currentTimeMillis(),
                            deviceAddress = result.device?.address ?: "Unknown"
                        )
                    )
                }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>?) {
                results?.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
            }

            override fun onScanFailed(errorCode: Int) {
                isScanningInternal = false
            }
        }

        try {
            scanner.startScan(null, settings, scanCallback)
            isScanningInternal = true
        } catch (_: SecurityException) {
            isScanningInternal = false
        } catch (_: Exception) {
            isScanningInternal = false
        }
    }

    fun stopScanning() {
        if (!isScanningInternal) return
        val scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner != null && scanCallback != null) {
            try {
                scanner.stopScan(scanCallback)
            } catch (_: SecurityException) {
            } catch (_: Exception) {}
        }
        scanCallback = null
        isScanningInternal = false
    }
}
