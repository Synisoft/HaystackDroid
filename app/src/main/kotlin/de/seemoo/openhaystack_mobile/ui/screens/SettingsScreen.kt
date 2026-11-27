package de.seemoo.openhaystack_mobile.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import de.seemoo.openhaystack_mobile.viewmodel.BeaconViewModel

@Composable
fun SettingsScreen(
    viewModel: BeaconViewModel
) {
    val context = LocalContext.current

    val initialAppleId by viewModel.appleId.collectAsState()
    val initialToken by viewModel.searchPartyToken.collectAsState()
    val initialAnisette by viewModel.anisetteServer.collectAsState()

    var appleId by remember(initialAppleId) { mutableStateOf(initialAppleId ?: "") }
    var searchPartyToken by remember(initialToken) { mutableStateOf(initialToken ?: "") }
    var anisetteServer by remember(initialAnisette) { mutableStateOf(initialAnisette ?: "") }

    fun shareFile(isCsv: Boolean) {
        val file = viewModel.exportToFile(isCsv)
        val uri = FileProvider.getUriForFile(
            context,
            "de.seemoo.openhaystack_mobile.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (isCsv) "text/csv" else "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share OpenHaystack Export"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Apple Find My Credentials",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Required to authenticate with Apple SearchParty gateway to download encrypted location reports.",
            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = appleId,
            onValueChange = { appleId = it },
            label = { Text("Apple ID (Email)") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchPartyToken,
            onValueChange = { searchPartyToken = it },
            label = { Text("SearchParty Token") },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = anisetteServer,
            onValueChange = { anisetteServer = it },
            label = { Text("Anisette Server URL (Optional)") },
            placeholder = { Text("http://192.168.1.50:6969") },
            leadingIcon = { Icon(Icons.Default.CloudSync, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                viewModel.saveCredentials(
                    appleId = appleId.trim(),
                    searchPartyToken = searchPartyToken.trim(),
                    anisetteServer = anisetteServer.trim().ifEmpty { null }
                )
                Toast.makeText(context, "Settings saved securely", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Credentials")
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Data Export & Backup",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { shareFile(isCsv = true) }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.TableChart, contentDescription = null, tint = Color(0xFF009688))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Export Locations to CSV", fontWeight = FontWeight.SemiBold)
                Text("Export all coordinates, timestamps, and confidence reports", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Icon(Icons.Default.ArrowForwardIos, contentDescription = null, modifier = Modifier.padding(start = 8.dp), tint = Color.Gray)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { shareFile(isCsv = false) }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF3F51B5))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Export All Beacons & Keys (JSON)", fontWeight = FontWeight.SemiBold)
                Text("Complete backup of private/public keys and settings", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Icon(Icons.Default.ArrowForwardIos, contentDescription = null, modifier = Modifier.padding(start = 8.dp), tint = Color.Gray)
        }
    }
}
