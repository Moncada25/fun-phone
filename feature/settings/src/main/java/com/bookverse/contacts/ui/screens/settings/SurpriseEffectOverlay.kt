package com.bookverse.contacts.ui.screens.settings

import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.SurpriseEffect
import kotlinx.coroutines.delay
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.models.Shape
import nl.dionsegijn.konfetti.xml.image.ImageUtil
import kotlin.time.Duration.Companion.milliseconds

@Immutable
internal data class SurpriseBurst(val id: Int, val effect: SurpriseEffect)

@Composable
internal fun SurpriseEffectOverlay(burst: SurpriseBurst, onFinished: () -> Unit) {
    val heart = rememberParticleShape(R.drawable.surprise_heart)
    val star = rememberParticleShape(R.drawable.surprise_star)
    key(burst.id) {
        KonfettiView(
            modifier = Modifier.fillMaxSize(),
            parties = remember { surpriseParties(burst.effect, heart = heart, star = star) },
        )
    }
    LaunchedEffect(burst.id) {
        delay(SURPRISE_EFFECT_DURATION_MILLIS.milliseconds)
        onFinished()
    }
}

@Composable
private fun rememberParticleShape(@DrawableRes drawableRes: Int): Shape {
    val context = LocalContext.current
    return remember(context, drawableRes) {
        val drawable: Drawable = checkNotNull(ContextCompat.getDrawable(context, drawableRes))
        ImageUtil.loadDrawable(drawable.mutate())
    }
}
