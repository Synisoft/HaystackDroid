package de.seemoo.openhaystack_mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import de.seemoo.openhaystack_mobile.model.Beacon
import de.seemoo.openhaystack_mobile.ui.screens.AddBeaconScreen
import de.seemoo.openhaystack_mobile.ui.screens.BeaconDetailScreen
import de.seemoo.openhaystack_mobile.ui.screens.HomeScreen
import de.seemoo.openhaystack_mobile.ui.theme.OpenHaystackTheme
import de.seemoo.openhaystack_mobile.viewmodel.BeaconViewModel

sealed class Screen {
    object Home : Screen()
    object AddBeacon : Screen()
    data class BeaconDetail(val beacon: Beacon) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OpenHaystackTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: BeaconViewModel = viewModel()
                    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

                    Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
                        when (screen) {
                            is Screen.Home -> HomeScreen(
                                viewModel = viewModel,
                                onNavigateToAddBeacon = { currentScreen = Screen.AddBeacon },
                                onNavigateToBeaconDetail = { beacon -> currentScreen = Screen.BeaconDetail(beacon) }
                            )
                            is Screen.AddBeacon -> AddBeaconScreen(
                                viewModel = viewModel,
                                onBack = { currentScreen = Screen.Home }
                            )
                            is Screen.BeaconDetail -> BeaconDetailScreen(
                                beacon = screen.beacon,
                                viewModel = viewModel,
                                onBack = { currentScreen = Screen.Home }
                            )
                        }
                    }
                }
            }
        }
    }
}
