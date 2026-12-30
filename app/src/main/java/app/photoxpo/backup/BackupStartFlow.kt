package app.photoxpo.backup

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Returns the action for every button that starts a Backup run. It asks for the notification
 * permission, then the battery exemption, then calls [onStart] whatever the answers were.
 * Without the notification permission Android hides the run's notification and its Stop button,
 * so no screen should start a run without going through this.
 */
@Composable
fun rememberBackupStartFlow(onStart: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var showBatteryDialog by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }

    val start = {
        showBatteryDialog = false
        asking = false
        onStart()
    }
    val batteryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        start()
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        NotificationPermission.requestContract(),
    ) {
        if (BatteryOptimization.isIgnoring(context)) start() else showBatteryDialog = true
    }

    if (showBatteryDialog) {
        BatteryExemptionDialog(
            onAllow = {
                showBatteryDialog = false
                try {
                    batteryLauncher.launch(BatteryOptimization.requestIgnoreIntent(context))
                } catch (_: ActivityNotFoundException) {
                    start()
                } catch (_: SecurityException) {
                    start()
                }
            },
            onDecline = start,
        )
    }

    return {
        if (!asking) {
            asking = true
            notificationLauncher.launch(Unit)
        }
    }
}

@Composable
private fun BatteryExemptionDialog(
    onAllow: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text("Let the backup finish", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Text(
                "Backing up can take hours, including while the screen is off. " +
                    "Allow Photoxpo under Never sleeping apps so the phone does not stop it.",
            )
        },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text("Allow")
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text("Not now")
            }
        },
    )
}
