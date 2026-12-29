package com.trikoma.app.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.trikoma.app.R
import com.trikoma.app.settings.Global

/**
 * 3-state runtime storage permission flow (check -> rationale -> request -> permanent denial settings).
 */
@Composable
fun rememberStoragePermissionRequester(
    onGranted: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var showRationale by remember { mutableStateOf(false) }
    var showSettingsRedirect by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        Global.initStorage(context)
        if (Global.hasStoragePermission(context)) {
            onGranted()
        } else {
            val shouldShow = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            if (!shouldShow) {
                showSettingsRedirect = true
            }
        }
    }

    if (showRationale) {
        Md3ConfirmDialog(
            title = stringResource(R.string.requesting_storage_access),
            message = stringResource(R.string.request_storage_manager_summary),
            icon = Icons.Rounded.Folder,
            confirmText = stringResource(R.string.ok),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                showRationale = false
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) {
                    launcher.launch(
                        arrayOf(
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        )
                    )
                } else {
                    onGranted()
                }
            },
            onDismiss = { showRationale = false }
        )
    }

    if (showSettingsRedirect) {
        Md3ConfirmDialog(
            title = stringResource(R.string.requesting_storage_access),
            message = stringResource(R.string.request_storage_manager_summary),
            icon = Icons.Rounded.Folder,
            confirmText = stringResource(R.string.open_app_settings),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                showSettingsRedirect = false
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            onDismiss = { showSettingsRedirect = false }
        )
    }

    return {
        when {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R ||
                Global.hasStoragePermission(context) -> onGranted()
            activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) -> showRationale = true
            else -> launcher.launch(
                arrayOf(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            )
        }
    }
}

/**
 * 3-state runtime POST_NOTIFICATIONS flow (Android 13+ / API 33+).
 */
@Composable
fun rememberNotificationPermissionRequester(
    onResult: (Boolean) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("Settings", android.content.Context.MODE_PRIVATE) }
    val explanationKey = "download_notification_explained"
    var showRationale by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onResult(granted)
    }

    if (showRationale && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        Md3ConfirmDialog(
            title = stringResource(R.string.notification_permission_title),
            message = stringResource(R.string.notification_permission_rationale),
            icon = Icons.Rounded.Notifications,
            confirmText = stringResource(R.string.ok),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                showRationale = false
                prefs.edit().putBoolean(explanationKey, true).apply()
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onDismiss = {
                showRationale = false
                prefs.edit().putBoolean(explanationKey, true).apply()
                onResult(false)
            }
        )
    }

    return {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            onResult(true)
        } else {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            when {
                ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED ->
                    onResult(true)
                prefs.getBoolean(explanationKey, false) -> onResult(false)
                else -> showRationale = true
            }
        }
    }
}
