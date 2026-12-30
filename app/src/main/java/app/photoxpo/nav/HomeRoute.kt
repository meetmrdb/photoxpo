package app.photoxpo.nav

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.photoxpo.backup.BackupController
import app.photoxpo.backup.rememberBackupStartFlow
import app.photoxpo.drive.rememberDrivePicker
import app.photoxpo.home.HomeScreen
import app.photoxpo.home.HomeViewModel

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    onOpenHistory: () -> Unit = {},
    bottomClearance: Dp = 0.dp,
    onChooseDrive: (() -> Unit)? = null,
    onUseThisDriveInstead: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val controller = remember { BackupController.get(context) }
    val viewModel: HomeViewModel = viewModel {
        HomeViewModel(controller)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) controller.refreshDrive()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val pickDrive = rememberDrivePicker { controller.refreshDrive() }
    val model by viewModel.model.collectAsStateWithLifecycle()
    val startBackup = rememberBackupStartFlow(onStart = viewModel::start)

    var refreshing by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()
    HomeScreen(
        model = model,
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            refreshScope.launch {
                try {
                    controller.refreshNow()
                } finally {
                    refreshing = false
                }
            }
        },
        onPrimary = {
            if (model.primaryPauses) {
                viewModel.pause()
            } else {
                startBackup()
            }
        },
        onOpenHistory = onOpenHistory,
        bottomClearance = bottomClearance,
        onChooseDrive = onChooseDrive ?: pickDrive,
        onUseThisDriveInstead = onUseThisDriveInstead ?: controller::useThisDriveInstead,
        onOpenSettings = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                // The phone has no Settings screen for this app.
            }
        },
        modifier = modifier,
    )
}
