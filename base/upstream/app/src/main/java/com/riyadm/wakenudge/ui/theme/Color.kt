package com.riyadm.wakenudge.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The shared green/purple suite identity is the fixed fallback and widget scheme.
internal val LightColors = suiteColorScheme(false)
internal val DarkColors = suiteColorScheme(true)

internal val MinimalistLight = lightColorScheme(primary = Color(0xFF202124), onPrimary = Color.White, primaryContainer = Color(0xFFE8EAED), onPrimaryContainer = Color(0xFF171717), secondary = Color(0xFF5F6368), background = Color(0xFFF9FAFB), surface = Color(0xFFF9FAFB))
internal val MinimalistDark = darkColorScheme(primary = Color(0xFFE8EAED), onPrimary = Color(0xFF202124), primaryContainer = Color(0xFF3C4043), onPrimaryContainer = Color.White, secondary = Color(0xFFBDC1C6), background = Color(0xFF171717), surface = Color(0xFF171717))
internal val EgirlLight = lightColorScheme(primary = Color(0xFFB0005A), onPrimary = Color.White, primaryContainer = Color(0xFFFFD9EA), onPrimaryContainer = Color(0xFF3B001C), secondary = Color(0xFF6D3C92), tertiary = Color(0xFF5A4FCF), background = Color(0xFFFFF7FB), surface = Color(0xFFFFF7FB))
internal val EgirlDark = darkColorScheme(primary = Color(0xFFFFA9D0), onPrimary = Color(0xFF5B0030), primaryContainer = Color(0xFF840044), onPrimaryContainer = Color(0xFFFFD9EA), secondary = Color(0xFFE5B8FF), tertiary = Color(0xFFC9C2FF), background = Color(0xFF180F19), surface = Color(0xFF180F19))
internal val KawaiiLight = lightColorScheme(primary = Color(0xFF7C5CBE), onPrimary = Color.White, primaryContainer = Color(0xFFEBDDFF), onPrimaryContainer = Color(0xFF2A124F), secondary = Color(0xFF4F8C8D), tertiary = Color(0xFFE8879E), background = Color(0xFFFFFBFF), surface = Color(0xFFFFFBFF))
internal val KawaiiDark = darkColorScheme(primary = Color(0xFFD8BFFF), onPrimary = Color(0xFF422477), primaryContainer = Color(0xFF5C3D94), onPrimaryContainer = Color(0xFFEBDDFF), secondary = Color(0xFFA8DCDD), tertiary = Color(0xFFFFB1C5), background = Color(0xFF151219), surface = Color(0xFF151219))

/** Pure-black surfaces for OLED panels; accents stay as they are. */
internal fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF222222),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF191919),
    surfaceContainerHighest = Color(0xFF222222),
)
