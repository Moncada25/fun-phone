package com.bookverse.contacts.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bookverse.contacts.settings.AccentColorCatalog
import com.bookverse.contacts.settings.AppDataStore
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.theme.DarkGrayBackgroundColor
import com.bookverse.contacts.ui.theme.DarkGraySurfaceColor
import com.bookverse.contacts.ui.theme.DarkGrayTextColor
import com.bookverse.contacts.ui.theme.DefaultAccentSeed
import com.bookverse.contacts.ui.theme.LightBackgroundColor
import com.bookverse.contacts.ui.theme.LightSurfaceColor
import com.bookverse.contacts.ui.theme.LightTextColor
import com.bookverse.contacts.ui.theme.createAccentPalette
import com.bookverse.contacts.ui.theme.withAccentPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val FallbackWidgetColors = ColorProviders(
    light = lightColorScheme(primary = DefaultAccentSeed),
    dark = darkColorScheme(primary = DefaultAccentSeed),
)

internal fun Context.widgetStrings(): Context = LocaleController.localizedContext(applicationContext)

internal val LocalWidgetBackground = staticCompositionLocalOf<ColorProvider?> { null }

internal fun accentWidgetColors(seed: Color): ColorProviders {
    val lightBase = lightColorScheme(
        background = LightBackgroundColor,
        onBackground = LightTextColor,
        surface = LightSurfaceColor,
        onSurface = LightTextColor,
    )
    val darkBase = darkColorScheme(
        background = DarkGrayBackgroundColor,
        onBackground = DarkGrayTextColor,
        surface = DarkGraySurfaceColor,
        onSurface = DarkGrayTextColor,
    )
    val light = lightBase.withAccentPalette(
        createAccentPalette(seed, lightBase.background, lightBase.surface, lightBase.onBackground, isDark = false),
    )
    val dark = darkBase.withAccentPalette(
        createAccentPalette(seed, darkBase.background, darkBase.surface, darkBase.onBackground, isDark = true),
    )
    return ColorProviders(light = light, dark = dark)
}

internal suspend fun loadWidgetAccentSeed(context: Context): Color = withContext(Dispatchers.IO) {
    val prefs = runCatching { AppDataStore.getDataStore(context).data.first() }.getOrNull()
    AccentColorCatalog.resolve(
        prefs?.get(stringPreferencesKey(AccentColorCatalog.ACCENT_COLOR_NAME_KEY_NAME)),
        prefs?.get(stringPreferencesKey(AccentColorCatalog.ACCENT_COLOR_KEY_NAME)),
    )
}

internal suspend fun loadWidgetOptions(context: Context, id: GlanceId): WidgetOptions =
    runCatching { getAppWidgetState(context, PreferencesGlanceStateDefinition, id).toWidgetOptions() }
        .getOrDefault(WidgetOptions())

@Composable
internal fun currentWidgetOptions(): WidgetOptions {
    val preferences = currentState<Preferences>()
    return remember(preferences) { preferences.toWidgetOptions() }
}

@Composable
internal fun FunPhoneWidgetTheme(
    options: WidgetOptions = WidgetOptions(),
    accentSeed: Color = DefaultAccentSeed,
    content: @Composable () -> Unit,
) {
    val accent = options.colorSource == WidgetColorSource.APP_ACCENT
    val alpha = options.backgroundAlpha
    val themed: @Composable () -> Unit = {
        val background = when {
            accent -> remember(alpha) {
                ColorProvider(
                    day = LightSurfaceColor.copy(alpha = alpha),
                    night = DarkGraySurfaceColor.copy(alpha = alpha),
                )
            }
            alpha >= 1f -> GlanceTheme.colors.widgetBackground
            else -> translucentWidgetBackground(alpha)
        }
        CompositionLocalProvider(LocalWidgetBackground provides background, content = content)
    }
    when {
        accent -> GlanceTheme(colors = remember(accentSeed) { accentWidgetColors(accentSeed) }, content = themed)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> GlanceTheme(content = themed)
        else -> GlanceTheme(colors = FallbackWidgetColors, content = themed)
    }
}

@Composable
private fun translucentWidgetBackground(alpha: Float): ColorProvider {
    val base = GlanceTheme.colors.widgetBackground
    val context = LocalContext.current
    return remember(base, alpha, context) {
        ColorProvider(
            day = base.getColor(context.withNightMode(false)).copy(alpha = alpha),
            night = base.getColor(context.withNightMode(true)).copy(alpha = alpha),
        )
    }
}

private fun Context.withNightMode(night: Boolean): Context {
    val configuration = Configuration(resources.configuration)
    val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
    return createConfigurationContext(configuration)
}

@Composable
internal fun WidgetSurface(
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rounded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        GlanceModifier
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .appWidgetBackground()
            .then(rounded)
            .background(LocalWidgetBackground.current ?: GlanceTheme.colors.widgetBackground)
            .padding(12.dp),
        content = content,
    )
}

@Composable
internal fun WidgetHeader(
    title: String,
    onTitleClick: Action,
    actionIcon: Int? = null,
    actionLabel: String? = null,
    onAction: Action? = null,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight().clickable(onTitleClick).padding(vertical = 4.dp),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            ),
        )
        if (actionIcon != null && onAction != null) {
            Box(
                modifier = GlanceModifier
                    .size(32.dp)
                    .cornerRadius(16.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .clickable(onAction),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(actionIcon),
                    contentDescription = actionLabel,
                    modifier = GlanceModifier.size(18.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                )
            }
        }
    }
}

@Composable
internal fun WidgetMessage(text: String, onClick: Action, icon: Int? = null) {
    Box(
        modifier = GlanceModifier.fillMaxSize().clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Image(
                    provider = ImageProvider(icon),
                    contentDescription = null,
                    modifier = GlanceModifier.size(24.dp).padding(bottom = 4.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                )
            }
            Text(
                text = text,
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
            )
        }
    }
}
