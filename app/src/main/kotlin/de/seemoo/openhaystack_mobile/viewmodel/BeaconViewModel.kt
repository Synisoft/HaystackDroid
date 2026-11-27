package de.seemoo.openhaystack_mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.seemoo.openhaystack_mobile.model.Beacon
import de.seemoo.openhaystack_mobile.service.BleAdvertiserService
import de.seemoo.openhaystack_mobile.service.BleScannerService
import de.seemoo.openhaystack_mobile.service.FindMyFetcherService
import de.seemoo.openhaystack_mobile.service.StorageService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class BeaconViewModel(application: Application) : AndroidViewModel(application) {
    private val _beacons = MutableStateFlow<List<Beacon>>(emptyList())
    val beacons: StateFlow<List<Beacon>> = _beacons.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isFetchingReports = MutableStateFlow(false)
    val isFetchingReports: StateFlow<Boolean> = _isFetchingReports.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _appleId = MutableStateFlow<String?>(null)
    val appleId: StateFlow<String?> = _appleId.asStateFlow()

    private val _searchPartyToken = MutableStateFlow<String?>(null)
    val searchPartyToken: StateFlow<String?> = _searchPartyToken.asStateFlow()

    private val _anisetteServer = MutableStateFlow<String?>(null)
    val anisetteServer: StateFlow<String?> = _anisetteServer.asStateFlow()

    private val bleScanner = BleScannerService(application.applicationContext)
    private val bleAdvertiser = BleAdvertiserService(application.applicationContext)

    val isAdvertising: StateFlow<Boolean> = bleAdvertiser.isAdvertising
    val advertisingBeaconId: StateFlow<String?> = bleAdvertiser.advertisingBeaconId

    fun isBleAdvertisingSupported(): Boolean = bleAdvertiser.isBleAdvertisingSupported()

    init {
        initialize()
    }

    fun initialize() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val ctx = getApplication<Application>().applicationContext
                _beacons.value = StorageService.loadBeacons(ctx)
                val creds = StorageService.getCredentials(ctx)
                _appleId.value = creds["appleId"]
                _searchPartyToken.value = creds["searchPartyToken"]
                _anisetteServer.value = creds["anisetteServer"]
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load storage: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addBeacon(beacon: Beacon) {
        viewModelScope.launch {
            val newList = _beacons.value.toMutableList().apply { add(beacon) }
            _beacons.value = newList
            StorageService.saveBeacons(getApplication(), newList)
        }
    }

    fun removeBeacon(id: String) {
        viewModelScope.launch {
            if (advertisingBeaconId.value == id) {
                bleAdvertiser.stopAdvertising()
            }
            val newList = _beacons.value.filter { it.id != id }
            _beacons.value = newList
            StorageService.saveBeacons(getApplication(), newList)
        }
    }

    fun updateBeacon(beacon: Beacon) {
        viewModelScope.launch {
            val newList = _beacons.value.toMutableList()
            val idx = newList.indexOfFirst { it.id == beacon.id }
            if (idx != -1) {
                newList[idx] = beacon
                _beacons.value = newList
                StorageService.saveBeacons(getApplication(), newList)
            }
        }
    }

    fun toggleAdvertising(beacon: Beacon) {
        if (advertisingBeaconId.value == beacon.id) {
            bleAdvertiser.stopAdvertising()
        } else {
            bleAdvertiser.startAdvertising(beacon) { errorMsg ->
                _errorMessage.value = errorMsg
            }
        }
    }

    fun stopAdvertising() {
        bleAdvertiser.stopAdvertising()
    }

    fun saveCredentials(appleId: String, searchPartyToken: String, anisetteServer: String?) {
        viewModelScope.launch {
            _appleId.value = appleId
            _searchPartyToken.value = searchPartyToken
            _anisetteServer.value = anisetteServer
            StorageService.saveCredentials(
                context = getApplication(),
                appleId = appleId,
                searchPartyToken = searchPartyToken,
                anisetteServer = anisetteServer
            )
        }
    }

    fun fetchLocationReports() {
        val id = _appleId.value
        val token = _searchPartyToken.value
        if (id.isNullOrEmpty() || token.isNullOrEmpty()) {
            _errorMessage.value = "Please configure your Apple ID and SearchParty token in Settings first."
            return
        }

        viewModelScope.launch {
            _isFetchingReports.value = true
            _errorMessage.value = null
            try {
                FindMyFetcherService.fetchReportsForBeacons(
                    beacons = _beacons.value,
                    appleId = id,
                    searchPartyToken = token,
                    customAnisetteServerUrl = _anisetteServer.value
                )
                StorageService.saveBeacons(getApplication(), _beacons.value)
                _beacons.value = _beacons.value.toList() // Trigger state update
            } catch (e: Exception) {
                _errorMessage.value = "Error fetching reports: ${e.message}"
            } finally {
                _isFetchingReports.value = false
            }
        }
    }

    fun toggleBleScan() {
        if (bleScanner.isScanning) {
            bleScanner.stopScanning()
            _isScanning.value = false
        } else {
            bleScanner.startScanning(_beacons.value)
            _isScanning.value = bleScanner.isScanning
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun exportToFile(isCsv: Boolean): File {
        return StorageService.exportToFile(getApplication(), _beacons.value, isCsv)
    }

    override fun onCleared() {
        super.onCleared()
        bleAdvertiser.stopAdvertising()
        bleScanner.stopScanning()
    }
}
