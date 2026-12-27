package com.bookverse.contacts.ui.screens.calls

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.domain.call.CallBackdropPolicy
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundPolicy
import com.bookverse.contacts.domain.call.ResolvedCallBackground
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.settings.CallPreferences
import com.bookverse.contacts.settings.GlobalCallBackgroundStore
import kotlinx.coroutines.flow.map

private const val MAX_BACKDROP_FADE_MILLIS = 250

private val themeBackground = ResolvedCallBackground<Uri>(image = null, preset = null)

private data class GlobalCallBackground(val choice: CallBackgroundChoice, val image: Uri?)

private object LastGlobalCallBackground {
    @Volatile
    var value: GlobalCallBackground? = null
}

@Composable
fun rememberCallBackground(contactBackground: ResolvedCallBackground<Uri>?): ResolvedCallBackground<Uri> =
    rememberLoadedCallBackground(contactBackground) ?: themeBackground

@Composable
fun rememberLoadedCallBackground(contactBackground: ResolvedCallBackground<Uri>?): ResolvedCallBackground<Uri>? {
    val context = LocalContext.current
    val globalFlow = remember(context) {
        CallPreferences.callBackground(context).map { choice ->
            val image = if (choice == CallBackgroundChoice.CustomImage) {
                GlobalCallBackgroundStore(context).resolve()
            } else {
                null
            }
            GlobalCallBackground(choice, image).also { LastGlobalCallBackground.value = it }
        }
    }
    val global by globalFlow.collectAsStateWithLifecycle(initialValue = LastGlobalCallBackground.value)
    return remember(contactBackground, global) {
        global?.let { CallBackgroundPolicy.resolve(contactBackground, it.choice, it.image) }
            ?: contactBackground
    }
}

@Composable
fun CallBackdropHost(
    background: ResolvedCallBackground<Uri>?,
    callerSettled: Boolean,
    modifier: Modifier = Modifier,
    animateChanges: Boolean = true,
    onReady: () -> Unit = {},
    content: @Composable (ResolvedCallBackground<Uri>) -> Unit,
) {
    var shown by remember { mutableStateOf(background?.takeIf { it.image == null }) }
    var loadedImage by remember { mutableStateOf<Uri?>(null) }
    var failedImage by remember { mutableStateOf<Uri?>(null) }
    val fadeMillis = LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_BACKDROP_FADE_MILLIS)
    val fade = remember { Animatable(0f) }
    val currentOnReady by rememberUpdatedState(onReady)

    val next = CallBackdropPolicy.next(
        shown = shown,
        requested = background?.let { if (it.image != null && it.image == failedImage) themeBackground else it },
        callerSettled = callerSettled,
    )
    val nextIsLoaded = next != null && (next.image == null || next.image == loadedImage)

    LaunchedEffect(next, nextIsLoaded) {
        if (next == null || next == shown || !nextIsLoaded) return@LaunchedEffect
        fade.snapTo(0f)
        if (animateChanges && shown != null) fade.animateTo(1f, tween(fadeMillis))
        shown = next
    }

    val ready = callerSettled && background != null && shown == next
    LaunchedEffect(ready) {
        if (ready) currentOnReady()
    }

    Box(modifier = modifier.fillMaxSize()) {
        val layers = listOfNotNull(shown, next).distinct()
        if (layers.isEmpty()) CallBackdrop(imageUri = null, onImageFailed = {})
        layers.forEach { layer ->
            key(layer) {
                CallBackdrop(
                    imageUri = layer.image,
                    onImageFailed = { failedImage = layer.image },
                    onImageLoaded = { loadedImage = layer.image },
                    preset = layer.preset,
                    modifier = Modifier.graphicsLayer {
                        alpha = if (shown == null || layer == shown) 1f else fade.value
                    },
                )
            }
        }
        content(shown ?: next ?: themeBackground)
    }
}
