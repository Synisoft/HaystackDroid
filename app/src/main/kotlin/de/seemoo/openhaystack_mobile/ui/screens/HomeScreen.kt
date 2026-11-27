package de.seemoo.openhaystack_mobile.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.seemoo.openhaystack_mobile.model.Beacon
import de.seemoo.openhaystack_mobile.viewmodel.BeaconViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BeaconViewModel,
    onNavigateToAddBeacon: () -> Unit,
    onNavigateToBeaconDetail: (Beacon) -> Unit
) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    val beacons by viewModel.beacons.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isFetchingReports by viewModel.isFetchingReports.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val advertisingBeaconId by viewModel.advertisingBeaconId.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (selectedIndex) {
                            0 -> "My Beacons"
                            1 -> "Device Locations"
                            else -> "Settings & Export"
                        }
                    )
                },
                actions = {
                    if (selectedIndex == 0) {
                        IconButton(onClick = { viewModel.toggleBleScan() }) {
                            Icon(
                                imageVector = if (isScanning) Icons.AutoMirrored.Filled.BluetoothSearching else Icons.Default.Bluetooth,
                                contentDescription = if (isScanning) "Stop BLE Scan" else "Start BLE Scan",
                                tint = if (isScanning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { viewModel.fetchLocationReports() },
                            enabled = !isFetchingReports
                        ) {
                            if (isFetchingReports) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Fetch Locations"
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedIndex == 0,
                    onClick = { selectedIndex = 0 },
                    icon = { Icon(Icons.Default.Tag, contentDescription = "Beacons") },
                    label = { Text("Beacons") }
                )
                NavigationBarItem(
                    selected = selectedIndex == 1,
                    onClick = { selectedIndex = 1 },
                    icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
                    label = { Text("Map") }
                )
                NavigationBarItem(
                    selected = selectedIndex == 2,
                    onClick = { selectedIndex = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        },
        floatingActionButton = {
            if (selectedIndex == 0) {
                FloatingActionButton(onClick = onNavigateToAddBeacon) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Tag")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Tag")
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Crossfade(targetState = selectedIndex, label = "TabSwitch") { index ->
                when (index) {
                    0 -> BeaconsTab(
                        beacons = beacons,
                        isLoading = isLoading,
                        advertisingBeaconId = advertisingBeaconId,
                        onBeaconClick = onNavigateToBeaconDetail,
                        onToggleAdvertising = { viewModel.toggleAdvertising(it) },
                        onRemoveBeacon = { viewModel.removeBeacon(it.id) }
                    )
                    1 -> MapScreen(
                        beacons = beacons,
                        onBeaconClick = onNavigateToBeaconDetail
                    )
                    2 -> SettingsScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun BeaconsTab(
    beacons: List<Beacon>,
    isLoading: Boolean,
    advertisingBeaconId: String?,
    onBeaconClick: (Beacon) -> Unit,
    onToggleAdvertising: (Beacon) -> Unit,
    onRemoveBeacon: (Beacon) -> Unit
) {
    var beaconToDelete by remember { mutableStateOf<Beacon?>(null) }

    beaconToDelete?.let { beacon ->
        AlertDialog(
            onDismissRequest = { beaconToDelete = null },
            title = { Text("Remove Tag") },
            text = { Text("Are you sure you want to remove \"${beacon.name}\"? This will delete its cryptographic keys and location history.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveBeacon(beacon)
                        beaconToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { beaconToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (beacons.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.BluetoothAudio,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No Beacons Registered",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add your first custom Find My beacon by tapping \"Add Tag\" below. Broadcast it directly from your phone or flash it to an ESP32/nRF52 board.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray)
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        items(beacons, key = { it.id }) { beacon ->
            BeaconCard(
                beacon = beacon,
                isBroadcasting = advertisingBeaconId == beacon.id,
                onClick = { onBeaconClick(beacon) },
                onToggleAdvertising = { onToggleAdvertising(beacon) },
                onDeleteClick = { beaconToDelete = beacon }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BeaconCard(
    beacon: Beacon,
    isBroadcasting: Boolean,
    onClick: () -> Unit,
    onToggleAdvertising: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val lastLoc = beacon.lastLocation

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(beacon.colorValue), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Tag,
                    contentDescription = null,
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = beacon.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (isBroadcasting) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "• BROADCASTING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (lastLoc != null) {
                    Text(
                        text = "Location: ${"%.4f".format(lastLoc.latitude)}, ${"%.4f".format(lastLoc.longitude)} (±${lastLoc.accuracy.toInt()}m)",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.DarkGray)
                    )
                } else {
                    Text(
                        text = "No reports yet",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Reports: ${beacon.reports.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            IconButton(onClick = onToggleAdvertising) {
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = "Toggle Phone BLE Broadcast",
                    tint = if (isBroadcasting) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove Tag",
                    tint = Color.Gray
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
    }
}
