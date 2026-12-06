package com.bookverse.contacts.ui.screens.contacts

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bookverse.contacts.data.model.SocialMediaType
import com.bookverse.contacts.domain.contacts.SocialLinkPolicy
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.SearchableSelectionDialog
import com.bookverse.contacts.ui.components.SelectionDialogHorizontalPadding
import com.bookverse.contacts.utils.ExternalUriLauncher
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Lucide
import java.io.ByteArrayInputStream
import kotlinx.coroutines.delay
import com.bookverse.contacts.core.ui.R as CoreUiR

private const val INPUT_DEBOUNCE_MS = 350L
private const val PREVIEW_TIMEOUT_MS = 20_000L
private val SocialPlatforms: List<SocialMediaType?> = listOf(
    SocialMediaType.INSTAGRAM,
    SocialMediaType.LINKEDIN,
    SocialMediaType.GITHUB,
    null,
)

private enum class PreviewStatus { LOADING, CONTENT, ERROR }

@Composable
fun SocialMediaSearchDialog(
    onDismiss: () -> Unit,
    onSocialNetworkSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    var platformIndex by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val network = SocialPlatforms[platformIndex]
    val typedUrl = resolveSocialLink(network, query)
    val target = previewTarget(network, query, typedUrl)
    var previewUrl by remember { mutableStateOf<String?>(null) }
    var browsedUrl by remember { mutableStateOf<String?>(null) }
    val selectedUrl = if (network == null) browsedUrl ?: typedUrl else typedUrl
    val invalid = network != null && query.isNotBlank() && typedUrl == null
    var retry by remember { mutableIntStateOf(0) }
    var externalError by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val detected = detectPlatform(query)
        if (detected >= 0 && detected != platformIndex) platformIndex = detected
    }

    LaunchedEffect(target) {
        externalError = false
        if (target != null && previewUrl != null) delay(INPUT_DEBOUNCE_MS)
        browsedUrl = null
        previewUrl = target
    }

    SearchableSelectionDialog(
        title = stringResource(R.string.add_website),
        query = query,
        onQueryChange = { query = it },
        searchLabel = network?.let { stringResource(R.string.search_profile, it.socialMediaName) }
            ?: stringResource(R.string.search_website),
        closeLabel = stringResource(CoreUiR.string.close),
        clearSearchLabel = stringResource(CoreUiR.string.clear),
        onDismiss = onDismiss,
        actions = {
            AppButton(
                text = stringResource(R.string.social_add),
                onClick = {
                    selectedUrl?.let {
                        confirmed = true
                        onSocialNetworkSelected(it)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedUrl != null && !confirmed,
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            PlatformSelector(
                selected = platformIndex,
                onSelect = { platformIndex = it },
            )
            if (selectedUrl != null) {
                SocialResultRow(
                    network = network,
                    url = selectedUrl,
                    onOpen = { externalError = ExternalUriLauncher.open(context, selectedUrl) != ExternalUriLauncher.Result.OPENED },
                )
            }
            if (externalError) {
                SupportingMessage(stringResource(R.string.social_preview_unavailable), error = true)
            }
            if (invalid) {
                SupportingMessage(stringResource(R.string.social_preview_invalid_url), error = true)
            }
            EmbeddedWebsitePreview(
                url = previewUrl,
                emptyMessage = stringResource(if (invalid) R.string.social_preview_invalid_url else R.string.social_preview_hint_profile),
                onPageVisited = { visited -> if (network == null) browsedUrl = browsedSelection(visited) },
                retry = retry,
                onRetry = { retry++ },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = SelectionDialogHorizontalPadding)
                    .padding(top = 8.dp, bottom = 8.dp)
                    .clip(MaterialTheme.shapes.large)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            )
        }
    }
}

@Composable
private fun PlatformSelector(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = SelectionDialogHorizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SocialPlatforms.forEachIndexed { index, type ->
            val isSelected = index == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(index) },
                label = { Text(type?.socialMediaName ?: stringResource(CoreUiR.string.website)) },
                leadingIcon = { PlatformIcon(type, Modifier.size(FilterChipDefaults.IconSize)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton },
            )
        }
    }
}

@Composable
private fun PlatformIcon(type: SocialMediaType?, modifier: Modifier) {
    if (type == null) {
        Icon(Lucide.Globe, contentDescription = null, modifier = modifier)
    } else {
        Icon(painterResource(type.icon), contentDescription = null, modifier = modifier)
    }
}

@Composable
private fun SocialResultRow(network: SocialMediaType?, url: String, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = SelectionDialogHorizontalPadding, end = 12.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            PlatformIcon(network, Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = SocialLinkPolicy.display(url),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = network?.socialMediaName ?: stringResource(CoreUiR.string.website),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        IconButton(onClick = onOpen) {
            Icon(
                imageVector = Lucide.ExternalLink,
                contentDescription = stringResource(R.string.social_preview_external),
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SupportingMessage(text: String, error: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = SelectionDialogHorizontalPadding, vertical = 4.dp),
    )
}

@Composable
@SuppressLint("SetJavaScriptEnabled")
private fun EmbeddedWebsitePreview(
    url: String?,
    emptyMessage: String,
    onPageVisited: (String) -> Unit,
    retry: Int,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    var status by remember { mutableStateOf(PreviewStatus.LOADING) }
    var loadedRequest by remember { mutableStateOf<Pair<String?, Int>?>(null) }
    val currentOnPageVisited by rememberUpdatedState(onPageVisited)
    LaunchedEffect(url, retry) {
        status = PreviewStatus.LOADING
        delay(PREVIEW_TIMEOUT_MS)
        if (status == PreviewStatus.LOADING) status = PreviewStatus.ERROR
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.safeBrowsingEnabled = true
                    settings.userAgentString = browserUserAgent(WebSettings.getDefaultUserAgent(context))
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            if (isAllowedPreviewRequest(request.url)) return null
                            return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
                        }
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val blocked = !isAllowedPreviewRequest(request.url)
                            if (blocked && request.isForMainFrame) status = PreviewStatus.ERROR
                            return blocked
                        }
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            if (url != "about:blank") status = PreviewStatus.LOADING
                        }
                        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                            if (url != null && url != "about:blank") currentOnPageVisited(url)
                        }
                        override fun onPageCommitVisible(view: WebView, url: String?) {
                            if (url != "about:blank" && status == PreviewStatus.LOADING) status = PreviewStatus.CONTENT
                        }
                        override fun onPageFinished(view: WebView, url: String?) {
                            if (url != "about:blank" && status != PreviewStatus.ERROR) status = PreviewStatus.CONTENT
                        }
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) status = PreviewStatus.ERROR
                        }
                        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                            if (request.isForMainFrame && response.statusCode >= 400) status = PreviewStatus.ERROR
                        }
                        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                            handler.cancel()
                            status = PreviewStatus.ERROR
                        }
                    }
                }
            },
            update = { view ->
                if (loadedRequest != (url to retry)) {
                    loadedRequest = url to retry
                    view.stopLoading()
                    view.loadUrl(url ?: "about:blank")
                }
            },
            onRelease = { view ->
                view.stopLoading()
                view.webViewClient = WebViewClient()
                view.loadUrl("about:blank")
                view.removeAllViews()
                view.destroy()
            },
        )
        when {
            url == null -> PreviewMessage(emptyMessage, onRetry = null)
            status == PreviewStatus.ERROR -> PreviewMessage(stringResource(R.string.social_preview_unavailable), onRetry = onRetry)
            status == PreviewStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(32.dp), strokeWidth = 3.dp)
            else -> Unit
        }
    }
}

@Composable
private fun PreviewMessage(text: String, onRetry: (() -> Unit)?) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            AppButton(
                text = stringResource(CoreUiR.string.social_preview_retry),
                onClick = onRetry,
                variant = AppButtonVariant.Secondary,
            )
        }
    }
}

private fun isAllowedPreviewRequest(uri: Uri): Boolean =
    uri.userInfo == null && SocialLinkPolicy.isPublicHttps(uri.scheme, uri.host, uri.port)

internal fun browserUserAgent(default: String): String =
    default.replace("; wv)", ")").replace(Regex("""Version/\S+\s"""), "")

internal fun detectPlatform(query: String): Int {
    val platform = SocialPlatforms.indexOfFirst { it != null && SocialLinkPolicy.isDomain(query, it.domain) }
    if (platform >= 0) return platform
    return if ("://" in query && SocialLinkPolicy.website(query) != null) SocialPlatforms.indexOf(null) else -1
}

internal fun previewTarget(network: SocialMediaType?, query: String, typedUrl: String?): String? = when {
    network != null -> typedUrl
    typedUrl != null -> typedUrl
    query.isBlank() -> SocialLinkPolicy.GOOGLE_HOME
    else -> SocialLinkPolicy.googleSearch(query)
}

internal fun browsedSelection(url: String): String? =
    SocialLinkPolicy.website(url)?.takeUnless { SocialLinkPolicy.isSearchEngine(it) }

internal fun resolveSocialLink(network: SocialMediaType?, query: String): String? =
    if (network == null) SocialLinkPolicy.website(query) else buildSocialMediaProfile(network, query)

internal fun buildSocialMediaProfile(networkType: SocialMediaType, username: String): String? =
    SocialLinkPolicy.profile(networkType.domain, username)
