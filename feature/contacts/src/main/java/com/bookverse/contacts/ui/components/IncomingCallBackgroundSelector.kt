package com.bookverse.contacts.ui.components

import androidx.compose.material.icons.filled.CameraAlt
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.screens.calls.CallBackgroundPresetPicker
import com.bookverse.contacts.core.ui.R as CoreUiR
import java.io.File

@Composable
fun IncomingCallBackgroundSelector(
    onDismiss: () -> Unit,
    onPreviewBackground: () -> Unit,
    onBackgroundSelected: (Uri) -> Unit,
    selectedPreset: CallBackgroundPreset?,
    onPresetSelected: (CallBackgroundPreset) -> Unit,
    onDeleteBackground: (() -> Unit)?,
    hasExistingBackground: Boolean,
    titleRes: Int = R.string.incoming_call_background_title,
    subtitleRes: Int = R.string.incoming_call_background_description,
    removeLabelRes: Int = R.string.incoming_call_background_remove,
    previewLabelRes: Int = CoreUiR.string.incoming_call_preview_title,
    cameraPermissionRes: Int = R.string.incoming_call_background_camera_permission,
    temporaryFilePrefix: String = "incoming_call_background_",
) {
    val context = LocalContext.current
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCameraPermissionDialog by remember { mutableStateOf(false) }
    var choosingPreset by remember { mutableStateOf(false) }

    fun closeSheet() {
        tempCameraFile?.delete()
        tempCameraFile = null
        tempCameraUri = null
        onDismiss()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onBackgroundSelected(uri)
            onDismiss()
        } else {
            closeSheet()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val selectedFile = tempCameraFile
        if (success && selectedFile != null) {
            tempCameraFile = null
            tempCameraUri = null
            onBackgroundSelected(selectedFile.toUri())
            onDismiss()
        } else {
            closeSheet()
        }
    }

    fun launchCamera() {
        val photoFile = File.createTempFile(
            temporaryFilePrefix,
            ".jpg",
            context.cacheDir,
        )
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            photoFile,
        )
        tempCameraFile = photoFile
        tempCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            showCameraPermissionDialog = true
        }
    }

    ButtonSheetScaffold(
        title = stringResource(if (choosingPreset) R.string.call_background_app_presets else titleRes),
        subtitle = if (choosingPreset) null else stringResource(subtitleRes),
        navigationIcon = if (choosingPreset) {
            { PresetBackButton(onClick = { choosingPreset = false }) }
        } else {
            null
        },
        onDismiss = ::closeSheet,
    ) {
        if (choosingPreset) {
            BackHandler { choosingPreset = false }
            CallBackgroundPresetPicker(
                selected = selectedPreset,
                onSelected = { preset ->
                    onPresetSelected(preset)
                    closeSheet()
                },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            )
            return@ButtonSheetScaffold
        }
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OptionRow(
                option = OptionsDialogItem(
                    label = stringResource(R.string.choose_from_gallery),
                    icon = Icons.Default.PhotoLibrary,
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                ),
                onDismiss = {},
            )
            OptionRow(
                option = OptionsDialogItem(
                    label = stringResource(R.string.take_photo),
                    icon = Icons.Default.PhotoCamera,
                    onClick = {
                        if (
                            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            launchCamera()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                ),
                onDismiss = {},
            )
            OptionRow(
                option = OptionsDialogItem(
                    label = stringResource(R.string.call_background_app_presets),
                    icon = Icons.Default.Palette,
                    selected = selectedPreset != null,
                    onClick = { choosingPreset = true },
                ),
                onDismiss = {},
            )
            if (hasExistingBackground) {
                OptionRow(
                    option = OptionsDialogItem(
                        label = stringResource(previewLabelRes),
                        icon = Icons.Default.Visibility,
                        onClick = {
                            onPreviewBackground()
                            closeSheet()
                        },
                    ),
                    onDismiss = {},
                )
            }
            if (hasExistingBackground && onDeleteBackground != null) {
                OptionRow(
                    option = OptionsDialogItem(
                        label = stringResource(removeLabelRes),
                        icon = Icons.Default.DeleteOutline,
                        destructive = true,
                        onClick = {
                            onDeleteBackground()
                            closeSheet()
                        },
                    ),
                    onDismiss = {},
                )
            }
        }
    }

    if (showCameraPermissionDialog) {
        PermissionRationaleSheet(
            message = stringResource(cameraPermissionRes),
            icon = Icons.Default.CameraAlt,
            onGrant = {
                showCameraPermissionDialog = false
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onDismiss = { showCameraPermissionDialog = false },
        )
    }
}

@Composable
private fun PresetBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(CoreUiR.string.back),
        )
    }
}
