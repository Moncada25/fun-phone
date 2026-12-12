package com.bookverse.contacts.ui.screens.qr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.qr.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.IconTile
import com.bookverse.contacts.ui.components.IconTileSize
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.viewmodel.QRHistoryViewModel
import com.bookverse.contacts.data.qr.QRType
import com.bookverse.contacts.utils.UrlUtils
import com.bookverse.contacts.utils.QRContentClassifier
import com.bookverse.contacts.utils.QRContentType
import com.bookverse.contacts.utils.QrStyle
import com.bookverse.contacts.utils.generateStyledQrBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRGeneratorScreen(
    onBackClick: () -> Unit,
    qrHistoryViewModel: QRHistoryViewModel
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val accentColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val outlineColor = MaterialTheme.colorScheme.outline

    var inputText by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var qrStyle by remember { mutableStateOf(QrStyle()) }
    var generationRequest by remember { mutableStateOf<QrGenerationRequest?>(null) }
    var recordedRequestId by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var linkPreviewState by remember { mutableStateOf<LinkPreviewState>(LinkPreviewState.None) }
    val templateState = remember { QrTemplateState() }
    val payload = templateState.payload(inputText)
    val contentType = remember(payload) { QRContentClassifier.classify(payload) }
    val isWebUrl = contentType == QRContentType.WEB_URL
    val snackbar = rememberAppSnackbarState()
    var showHistoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(payload) {
        val trimmed = payload.trim()
        if (!isWebUrl) {
            linkPreviewState = LinkPreviewState.None
            return@LaunchedEffect
        }

        if (linkPreviewState is LinkPreviewState.Ready) {
            val ready = linkPreviewState as LinkPreviewState.Ready
            if (ready.originalInput == trimmed) return@LaunchedEffect
        }

        linkPreviewState = LinkPreviewState.Loading
        delay(350.milliseconds)
        linkPreviewState = fetchLinkPreview(trimmed)
    }

    LaunchedEffect(generationRequest, qrStyle) {
        val request = generationRequest ?: return@LaunchedEffect
        try {
            qrBitmap = generateStyledQrBitmap(request.content, qrStyle)
            errorMessage = null
            if (request.recordHistory && request.id != recordedRequestId) {
                recordedRequestId = request.id
                qrHistoryViewModel.addQRHistory(
                    content = request.content,
                    isUrl = request.isOpenable,
                    type = QRType.GENERATED
                )
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            errorMessage = resources.getString(CoreUiR.string.qr_error_generating)
        }
    }

    Scaffold(
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.qr_generator_title),
                onBackClick = onBackClick,
                actions = {
                    IconAction(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.qr_history_title),
                        onClick = { showHistoryDialog = true }
                    )
                },
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.qr_generator_instructions),
                color = textColor,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            QrTemplateSelector(
                selected = templateState.template,
                onSelect = {
                    if (it != templateState.template) {
                        templateState.template = it
                        errorMessage = null
                        qrBitmap = null
                        generationRequest = null
                    }
                },
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (templateState.template == QrTemplate.TEXT) {
                TextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        errorMessage = null
                        if (it.isBlank()) {
                            qrBitmap = null
                            generationRequest = null
                        }
                    },
                    label = stringResource(R.string.qr_generator_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                QrTemplateForm(
                    state = templateState,
                    onChanged = {
                        errorMessage = null
                        qrBitmap = null
                        generationRequest = null
                    },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedVisibility(
                visible = payload.isNotBlank(),
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(200))
            ) {
                Text(
                    text = stringResource(
                        if (contentType.isOpenable) {
                            R.string.qr_content_link
                        } else {
                            R.string.qr_content_text
                        }
                    ),
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }

            AnimatedVisibility(
                visible = linkPreviewState !is LinkPreviewState.None,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(200))
            ) {
                LinkPreviewCard(
                    state = linkPreviewState,
                    onOpenLink = { normalizedUrl ->
                        UrlUtils.openUrl(context, normalizedUrl)
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            QrStylePicker(
                style = qrStyle,
                onStyleChange = { qrStyle = it },
            )

            Spacer(modifier = Modifier.height(16.dp))

            AppButton(
                text = stringResource(R.string.qr_generator_button),
                onClick = {
                    if (payload.isBlank()) {
                        errorMessage = resources.getString(
                            if (templateState.template == QrTemplate.TEXT) {
                                R.string.qr_generator_hint
                            } else {
                                R.string.qr_template_incomplete
                            },
                        )
                        return@AppButton
                    }

                    generationRequest = QrGenerationRequest(
                        content = payload,
                        recordHistory = templateState.template != QrTemplate.WIFI,
                        isOpenable = contentType.isOpenable,
                        id = (generationRequest?.id ?: 0) + 1,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .border(
                        width = 1.dp,
                        color = outlineColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(24.dp)
                    ),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = qrBitmap,
                        animationSpec = tween(durationMillis = 350)
                    ) { qr ->
                        if (qr != null) {
                            Image(
                                bitmap = qr.asImageBitmap(),
                                contentDescription = stringResource(R.string.qr_generator_title),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            EmptyState(
                                title = stringResource(R.string.qr_empty_state_message),
                                icon = Icons.Default.QrCode2,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = qrBitmap != null,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppActionRow(modifier = Modifier.padding(top = 8.dp)) {
                        AppButton(
                            text = stringResource(CoreUiR.string.share),
                            onClick = {
                                qrBitmap?.let { bitmap ->
                                    val result = shareQRCode(context, bitmap)
                                    if (result.isSuccess) {
                                        snackbar.show(
                                            message = resources.getString(R.string.qr_share_ready),
                                            type = SnackbarType.Info
                                        )
                                    } else {
                                        snackbar.show(
                                            message = resources.getString(R.string.qr_share_error),
                                            type = SnackbarType.Error
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            variant = AppButtonVariant.Secondary,
                            icon = Icons.Default.Share,
                        )

                        AppButton(
                            text = stringResource(CoreUiR.string.save),
                            onClick = {
                                qrBitmap?.let { bitmap ->
                                    val result = saveQRCodeToGallery(context, bitmap)
                                    if (result.isSuccess) {
                                        snackbar.show(
                                            message = resources.getString(R.string.qr_saved_success),
                                            type = SnackbarType.Success
                                        )
                                    } else {
                                        snackbar.show(
                                            message = resources.getString(R.string.qr_saved_error),
                                            type = SnackbarType.Error
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            variant = AppButtonVariant.Secondary,
                            icon = Icons.Default.Save,
                        )
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        QRHistoryDialog(
            onDismiss = { showHistoryDialog = false },
            qrHistoryViewModel = qrHistoryViewModel,
        )
    }
}

@Composable
private fun LinkPreviewCard(
    state: LinkPreviewState,
    onOpenLink: (String) -> Unit
) {
    AppCard(
        modifier = Modifier.padding(bottom = 8.dp),
        contentPadding = PaddingValues(0.dp),
    ) {
        when (state) {
            LinkPreviewState.None -> Unit
            LinkPreviewState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = stringResource(CoreUiR.string.loading),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is LinkPreviewState.Ready -> {
                ListRow(
                    title = state.title,
                    supportingText = state.displayUrl,
                    leading = {
                        IconTile(
                            icon = Icons.Default.QrCode2,
                            size = IconTileSize.Large,
                            contentDescription = stringResource(R.string.qr_link_preview_icon),
                        )
                    },
                    onClick = { onOpenLink(state.normalizedUrl) },
                    titleMaxLines = 1,
                    supportingMaxLines = 1,
                )
            }
        }
    }
}

private sealed interface LinkPreviewState {
    object None : LinkPreviewState
    object Loading : LinkPreviewState
    data class Ready(
        val title: String,
        val normalizedUrl: String,
        val displayUrl: String,
        val originalInput: String
    ) : LinkPreviewState
}

private fun fetchLinkPreview(rawInput: String): LinkPreviewState {
    val normalized = normalizeUrl(rawInput)
    val displayHost = runCatching {
        normalized.toUri().host?.removePrefix("www.")
    }.getOrNull().orEmpty()
    val displayUrl = displayHost.ifBlank { normalized }
    return LinkPreviewState.Ready(
        title = displayUrl,
        normalizedUrl = normalized,
        displayUrl = displayUrl,
        originalInput = rawInput
    )
}

private fun normalizeUrl(rawUrl: String): String {
    return QRContentClassifier.normalizeForOpening(rawUrl)
        ?.replace(" ", "%20")
        ?: rawUrl.trim()
}

private data class QrGenerationRequest(
    val content: String,
    val recordHistory: Boolean,
    val isOpenable: Boolean,
    val id: Int,
)

private fun shareQRCode(context: Context, bitmap: Bitmap): Result<Unit> {
    return runCatching {
        val cachePath = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(cachePath, "qr_code_${System.currentTimeMillis()}.png")

        FileOutputStream(file).use { outputStream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)) {
                throw IllegalStateException("QR compression failed")
            }
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            context.packageName + ".provider",
            file
        )

        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(
                shareIntent,
                context.getString(R.string.qr_share_title)
            )
        )
    }
}

private fun saveQRCodeToGallery(context: Context, bitmap: Bitmap): Result<Unit> {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
    val filename = "QR_${timestamp}.png"

    return runCatching {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
        }

        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ) ?: throw IllegalStateException("Unable to create MediaStore entry")

        context.contentResolver.openOutputStream(uri)?.use { fos ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                throw IllegalStateException("QR compression failed")
            }
        } ?: throw IllegalStateException("Unable to open MediaStore stream")
    }
}
