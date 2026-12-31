package com.bookverse.contacts.ui.screens.qr

import androidx.compose.material.icons.filled.CameraAlt
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.util.Size
import android.app.Activity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.bookverse.contacts.domain.qr.SharedContactParser
import com.bookverse.contacts.utils.PermissionUtils
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.feature.qr.R
import com.bookverse.contacts.integration.QrCodeDecoder
import com.bookverse.contacts.integration.createQrCodeDecoder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.PermissionRationaleSheet
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.LoaderDialog
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.ContactAccountPromptSheet
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.components.rememberContactAccountPrompt
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.QRHistoryViewModel
import com.bookverse.contacts.data.qr.QRType
import com.bookverse.contacts.utils.ClipboardUtils
import com.bookverse.contacts.utils.ImageProcessingResult
import com.bookverse.contacts.utils.ImageProcessor
import com.bookverse.contacts.utils.ImageTarget
import com.bookverse.contacts.utils.UrlUtils
import com.bookverse.contacts.utils.ContactShareFormat
import com.bookverse.contacts.utils.QRContentClassifier
import com.bookverse.contacts.utils.QRContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val QR_GALLERY_MAX_LONG_EDGE = 2000

internal val QrGalleryImageTarget = ImageTarget(
    maxLongEdge = QR_GALLERY_MAX_LONG_EDGE,
    maxPixels = QR_GALLERY_MAX_LONG_EDGE.toLong() * QR_GALLERY_MAX_LONG_EDGE.toLong(),
)

private val QrAnalysisResolution = ResolutionSelector.Builder()
    .setResolutionStrategy(
        ResolutionStrategy(
            Size(1280, 960),
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
        ),
    )
    .build()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRScannerScreen(
    onBackClick: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    onCreateContact: (contact: Contact, successMessage: String, account: ContactAccount) -> Unit,
    qrHistoryViewModel: QRHistoryViewModel,
    accounts: List<ContactAccount> = emptyList(),
    onContactSaved: ((Contact) -> Unit)? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val accountPrompt = rememberContactAccountPrompt(accounts, appSettingsViewModel)
    val successMessage = stringResource(CoreUiR.string.add_contact_success)
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraPermanentlyDenied by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var scannedContent by remember { mutableStateOf<String?>(null) }
    var scannedContentType by remember { mutableStateOf<QRContentType?>(null) }
    var contactAdded by remember { mutableStateOf<Contact?>(null) }
    var isLoadingContact by remember { mutableStateOf(false) }
    var pendingContact by remember { mutableStateOf<Contact?>(null) }
    var scanningEnabled by remember { mutableStateOf(true) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var historySaved by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val snackbar = rememberAppSnackbarState()

    ContactAccountPromptSheet(accountPrompt, accounts, appSettingsViewModel)

    pendingContact?.let { scanned ->
        ConfirmDialog(
            onDismiss = {
                pendingContact = null
                scanningEnabled = true
            },
            onConfirm = {
                pendingContact = null
                accountPrompt.withAccount(onCancel = { scanningEnabled = true }) { account ->
                    val contactToSave = scanned.copy(accounts = listOf(account))
                    coroutineScope.launch {
                        isLoadingContact = true
                        try {
                            onCreateContact(contactToSave, successMessage, account)
                            contactAdded = contactToSave
                            onContactSaved?.invoke(contactToSave)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            scanningEnabled = true
                            snackbar.show(resources.getString(R.string.contact_qr_error), SnackbarType.Error)
                        } finally {
                            isLoadingContact = false
                        }
                    }
                }
            },
            title = stringResource(R.string.contact_qr_confirm_title),
            message = SharedContactParser.summary(scanned),
            confirmButtonLabel = stringResource(CoreUiR.string.save),
            isDestructive = false,
        )
    }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { it ->
            scanningEnabled = false
            val galleryScanner = runCatching { createQrCodeDecoder() }.getOrNull()
            if (galleryScanner == null) {
                scanningEnabled = true
                snackbar.show(resources.getString(R.string.qr_error_scanning), SnackbarType.Error)
                return@let
            }
            coroutineScope.launch {
                try {
                    val decodedImage = ImageProcessor.decode(
                        context = context,
                        uri = it,
                        target = QrGalleryImageTarget,
                    )
                    val bitmap = checkNotNull((decodedImage as? ImageProcessingResult.Success)?.bitmap)
                    galleryScanner.decodeBitmap(
                        bitmap = bitmap,
                        onSuccess = { decoded ->
                            galleryScanner.close()
                            if (decoded != null) {
                                val rawValue = decoded.rawValue
                                val contentType = QRContentClassifier.classify(
                                    rawValue,
                                    detectedAsUrl = decoded.isUrl,
                                )
                                val isContactContent =
                                    rawValue.startsWith(ContactShareFormat.CONTACT_OBJECT)
                                if (isContactContent && onContactSaved != null) {
                                    val contact = SharedContactParser.parse(rawValue)
                                    if (contact == null) {
                                        scanningEnabled = true
                                        snackbar.show(resources.getString(R.string.contact_qr_error), SnackbarType.Error)
                                    } else {
                                        scanningEnabled = false
                                        pendingContact = contact
                                    }
                                } else {
                                    scannedContent = rawValue
                                    scannedContentType = contentType
                                    historySaved = false
                                }
                            } else {
                                scanningEnabled = true
                                snackbar.show(resources.getString(R.string.qr_error_scanning), SnackbarType.Error)
                            }
                        },
                        onFailure = {
                            galleryScanner.close()
                            scanningEnabled = true
                            snackbar.show(resources.getString(R.string.qr_error_scanning), SnackbarType.Error)
                        },
                    )
                } catch (error: CancellationException) {
                    galleryScanner.close()
                    throw error
                } catch (_: Exception) {
                    galleryScanner.close()
                    scanningEnabled = true
                    snackbar.show(resources.getString(R.string.qr_error_scanning), SnackbarType.Error)
                }
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            cameraPermanentlyDenied = (context as? Activity)?.let { activity ->
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            } ?: true
            showPermissionDialog = true
        }
    }
    val requestCameraAccess: () -> Unit = {
        if (cameraPermanentlyDenied) {
            PermissionUtils.openAppSettings(context)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    LaunchedEffect(Unit) {
        isTorchEnabled = false
        if (!hasCameraPermission) cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCameraPermission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    Scaffold(
        topBar = {
            SecondaryTopBar(
                title = stringResource(CoreUiR.string.qr_scanner_title),
                onBackClick = onBackClick,
                actions = {
                    IconAction(
                        imageVector = Icons.Default.Image,
                        contentDescription = stringResource(R.string.qr_pick_image),
                        onClick = { imagePicker.launch("image/*") }
                    )
                    IconAction(
                        imageVector = if (isTorchEnabled) Icons.Default.FlashOff else Icons.Default.FlashOn,
                        contentDescription = if (isTorchEnabled) {
                            stringResource(R.string.qr_flash_off)
                        } else {
                            stringResource(R.string.qr_flash_on)
                        },
                        onClick = { isTorchEnabled = !isTorchEnabled }
                    )
                },
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(paddingValues)
        ) {
            if (contactAdded == null && scannedContent == null) {
                if (hasCameraPermission) {
                    QRCodeScanner(
                        onQrCodeScanned = { content, isUrlContent ->
                            if (!scanningEnabled) return@QRCodeScanner
                            val isContactContent = content.startsWith(ContactShareFormat.CONTACT_OBJECT)
                            if (isContactContent && onContactSaved != null) {
                                val contact = SharedContactParser.parse(content)
                                if (contact == null) {
                                    DiagnosticLog.error(DiagnosticEvent.QR_CONTACT_PARSE_FAILED)
                                    snackbar.show(resources.getString(R.string.contact_qr_error), SnackbarType.Error)
                                } else {
                                    scanningEnabled = false
                                    pendingContact = contact
                                }
                            } else {
                                scanningEnabled = false
                                scannedContent = content
                                scannedContentType = QRContentClassifier.classify(
                                    content,
                                    detectedAsUrl = isUrlContent,
                                )
                                historySaved = false
                            }
                        },
                        isTorchEnabled = isTorchEnabled,
                        isScanningEnabled = scanningEnabled,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(32.dp))
                        Text(
                            text = stringResource(CoreUiR.string.qr_scanner_permission_message),
                            color = textColor,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        AppButton(
                            text = stringResource(CoreUiR.string.grant_permission),
                            onClick = requestCameraAccess,
                        )
                    }
                }
            }
            if (showPermissionDialog) {
                PermissionRationaleSheet(
                    message = stringResource(CoreUiR.string.qr_scanner_permission_message),
                    icon = Icons.Default.CameraAlt,
                    onGrant = {
                        showPermissionDialog = false
                        requestCameraAccess()
                    },
                    onDismiss = { showPermissionDialog = false },
                )
            }
            if (scannedContent != null) {
                QRContentDialog(
                    content = scannedContent!!,
                    contentType = scannedContentType
                        ?: QRContentClassifier.classify(scannedContent!!),
                    onDismiss = {
                        scannedContent = null
                        scannedContentType = null
                        historySaved = false
                        scanningEnabled = true
                    },
                    onSaveToHistory = {
                        if (!historySaved) {
                            qrHistoryViewModel.addQRHistory(
                                content = scannedContent!!,
                                isUrl = (scannedContentType
                                    ?: QRContentClassifier.classify(scannedContent!!)).isOpenable,
                                type = QRType.SCANNED
                            )
                            historySaved = true
                        }
                    }
                )
            }
            if (isLoadingContact) {
                LoaderDialog(
                    message = stringResource(R.string.loading_contacts),
                )
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun QRCodeScanner(
    onQrCodeScanned: (String, Boolean) -> Unit,
    isTorchEnabled: Boolean,
    isScanningEnabled: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember { PreviewView(context) }
    val cameraRef = remember { mutableStateOf<Camera?>(null) }
    val cameraProviderRef = remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val latestScanningEnabled = rememberUpdatedState(isScanningEnabled)
    val zoomRatio = remember { mutableFloatStateOf(1f) }
    val minZoom = remember { mutableFloatStateOf(1f) }
    val maxZoom = remember { mutableFloatStateOf(1f) }
    var scannerRetryKey by remember { mutableIntStateOf(0) }
    val scanner = remember(scannerRetryKey) {
        runCatching { createQrCodeDecoder() }
            .onFailure { DiagnosticLog.error(DiagnosticEvent.QR_SCANNER_INIT_FAILED) }
            .getOrNull()
    }
    DisposableEffect(scanner) {
        onDispose { scanner?.close() }
    }
    val scaleGestureDetector = remember(previewView) {
        ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val camera = cameraRef.value ?: return false
                val newZoom = (zoomRatio.floatValue * detector.scaleFactor)
                    .coerceIn(minZoom.floatValue, maxZoom.floatValue)
                camera.cameraControl.setZoomRatio(newZoom)
                zoomRatio.floatValue = newZoom
                return true
            }
        })
    }
    val tapGestureDetector = remember(previewView) {
        GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val factory = previewView.meteringPointFactory
                val point = factory.createPoint(e.x, e.y)
                cameraRef.value?.cameraControl?.startFocusAndMetering(
                    FocusMeteringAction.Builder(point).build()
                )
                previewView.performClick()
                return true
            }
        })
    }
    DisposableEffect(lifecycleOwner) {
        onDispose {
            cameraProviderRef.value?.unbindAll()
            cameraRef.value?.cameraControl?.enableTorch(false)
            cameraRef.value = null
            cameraProviderRef.value = null
            cameraExecutor.shutdown()
        }
    }
    if (scanner == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.qr_scanner_error_title),
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.qr_scanner_error_message),
                    color = textColor,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                AppButton(
                    text = stringResource(CoreUiR.string.qr_scanner_retry),
                    onClick = { scannerRetryKey++ },
                )
            }
        }
        return
    }
    AndroidView(
        factory = {
            previewView.apply {
                setOnTouchListener { _, event ->
                    val scaleHandled = scaleGestureDetector.onTouchEvent(event)
                    val tapHandled = if (event.pointerCount == 1) {
                        tapGestureDetector.onTouchEvent(event)
                    } else {
                        false
                    }
                    scaleHandled || tapHandled
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { view ->
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = view.surfaceProvider
            }
            val imageAnalysis = ImageAnalysis.Builder()
                .setResolutionSelector(QrAnalysisResolution)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(
                        cameraExecutor,
                        QRCodeAnalyzer(
                            scanner = scanner,
                            isScanningEnabled = { latestScanningEnabled.value },
                        ) { content, isUrl ->
                            onQrCodeScanned(content, isUrl)
                        },
                    )
                }
            try {
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
                cameraProviderRef.value = cameraProvider
                cameraRef.value = camera
                minZoom.floatValue = camera.cameraInfo.zoomState.value?.minZoomRatio ?: 1f
                maxZoom.floatValue = camera.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
                zoomRatio.floatValue = camera.cameraInfo.zoomState.value?.zoomRatio ?: 1f
            } catch (_: Exception) {
                DiagnosticLog.error(DiagnosticEvent.QR_CAMERA_BIND_FAILED)
            }
        }, ContextCompat.getMainExecutor(context))
    }
    LaunchedEffect(isTorchEnabled, cameraRef.value) {
        cameraRef.value?.cameraControl?.enableTorch(isTorchEnabled)
    }
}

class QRCodeAnalyzer(
    private val scanner: QrCodeDecoder,
    private val isScanningEnabled: () -> Boolean = { true },
    private val onQrCodeDetected: (String, Boolean) -> Unit
) : ImageAnalysis.Analyzer {
    private val processing = AtomicBoolean(false)

    override fun analyze(imageProxy: ImageProxy) {
        if (!isScanningEnabled() || !processing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }
        scanner.decodeFrame(imageProxy) { decoded ->
            if (decoded != null && isScanningEnabled()) {
                onQrCodeDetected(decoded.rawValue, decoded.isUrl)
            }
            processing.set(false)
            imageProxy.close()
        }
    }
}

@Composable
fun QRContentDialog(
    content: String,
    contentType: QRContentType,
    onDismiss: () -> Unit,
    onSaveToHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val copyAndDismiss = {
        onSaveToHistory()
        ClipboardUtils.copyToClipboard(context, content)
        onDismiss()
    }
    ButtonSheetScaffold(
        title = stringResource(
            if (contentType.isOpenable) {
                R.string.qr_content_link
            } else {
                R.string.qr_content_text
            }
        ),
        onDismiss = {
            onSaveToHistory()
            onDismiss()
        },
    ) {
        Text(
            text = content,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        )
        Spacer(modifier = Modifier.height(20.dp))
        AppActionRow {
            if (contentType.isOpenable) {
                AppButton(
                    text = stringResource(R.string.qr_copy_text),
                    onClick = copyAndDismiss,
                    modifier = Modifier.weight(1f),
                    variant = AppButtonVariant.Text,
                )
                AppButton(
                    text = stringResource(R.string.qr_open_link),
                    onClick = {
                        onSaveToHistory()
                        UrlUtils.openUrl(context, content)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                AppButton(
                    text = stringResource(CoreUiR.string.close),
                    onClick = {
                        onSaveToHistory()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    variant = AppButtonVariant.Text,
                )
                AppButton(
                    text = stringResource(R.string.qr_copy_text),
                    onClick = copyAndDismiss,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
