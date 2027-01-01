package com.riyadm.wakenudge.ui.theme

import android.app.Activity
import android.graphics.Color.parseColor
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.riyadm.wakenudge.domain.model.ThemeMode

/**
 * Auriora uses the suite’s fixed green/purple identity with system/light/dark modes and an independent accent override.
 * with light, dark and pure-black AMOLED variants.
 */
@Composable
fun WakeNudgeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    haptics: Boolean = true,
    accentHex: String = "",
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.EGIRL, ThemeMode.KAWAII -> true
        ThemeMode.MINIMALIST -> systemDark
    }
    val context = LocalContext.current
    val useDynamic = dynamicColor && themeMode in setOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.AMOLED) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val accent = runCatching { Color(parseColor(accentHex.trim())) }.getOrNull()?.takeIf { it.alpha == 1f }
    val baseScheme = when {
        useDynamic -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        themeMode == ThemeMode.EGIRL -> EgirlDark
        themeMode == ThemeMode.KAWAII -> KawaiiDark
        else -> suiteColorScheme(dark)
    }
    val palette = if (themeMode == ThemeMode.AMOLED) baseScheme.amoled() else baseScheme
    val resolvedScheme = accent?.let {
        palette.copy(primary = it, onPrimary = if (it.luminance() > 0.179f) Color.Black else Color.White, surfaceTint = it)
    } ?: palette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalWakeHaptics provides rememberWakeHaptics(haptics)) {
        MaterialTheme(
            colorScheme = resolvedScheme,
            content = content,
            typography = WakeTypography,
            shapes = WakeShapes,
        )
    }
}
