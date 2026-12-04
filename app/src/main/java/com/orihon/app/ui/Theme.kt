package com.orihon.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.sp
import com.orihon.app.BuildConfig
import com.orihon.app.R

val Kozo = Color(0xFFF2EDE4)
val Washi = Color(0xFFD9D2C5)
val Sumi = Color(0xFF16130F)
val Ink = Color(0xFF2A2622)
val Bone = Color(0xFFE8E1D4)
val Shu = Color(0xFFC8442F)
val DisplayFont = FontFamily(Font(R.font.fraunces_light_italic, FontWeight.Light, FontStyle.Italic), Font(R.font.fraunces_weight_300, FontWeight.Light))
val LabelFont = FontFamily(Font(R.font.instrument_sans, FontWeight.Normal), Font(R.font.instrument_medium, FontWeight.Medium))

@Composable
fun OrihonTheme(content: @Composable () -> Unit) {
    val scheme = if (BuildConfig.PAPER_VARIANT == "dark") darkColorScheme(
        primary = Bone, onPrimary = Ink, primaryContainer = Ink, onPrimaryContainer = Bone,
        inversePrimary = Ink,
        secondary = Bone, onSecondary = Ink, secondaryContainer = Ink, onSecondaryContainer = Bone,
        tertiary = Bone, onTertiary = Ink, tertiaryContainer = Ink, onTertiaryContainer = Bone,
        background = Sumi, onBackground = Bone,
        surface = Sumi, onSurface = Bone, surfaceVariant = Ink, onSurfaceVariant = Washi,
        surfaceTint = Color.Transparent, inverseSurface = Bone, inverseOnSurface = Ink,
        error = Bone, onError = Sumi, errorContainer = Ink, onErrorContainer = Bone,
        outline = Washi.copy(alpha = .35f), outlineVariant = Washi.copy(alpha = .25f), scrim = Sumi,
        surfaceBright = Ink, surfaceDim = Sumi,
        surfaceContainerLowest = Sumi, surfaceContainerLow = Sumi, surfaceContainer = Ink,
        surfaceContainerHigh = Ink, surfaceContainerHighest = Ink,
        primaryFixed = Bone, primaryFixedDim = Washi, onPrimaryFixed = Ink, onPrimaryFixedVariant = Ink,
        secondaryFixed = Bone, secondaryFixedDim = Washi, onSecondaryFixed = Ink, onSecondaryFixedVariant = Ink,
        tertiaryFixed = Bone, tertiaryFixedDim = Washi, onTertiaryFixed = Ink, onTertiaryFixedVariant = Ink,
    ) else lightColorScheme(
        primary = Ink, onPrimary = Kozo, primaryContainer = Washi, onPrimaryContainer = Ink,
        inversePrimary = Bone,
        secondary = Ink, onSecondary = Kozo, secondaryContainer = Washi, onSecondaryContainer = Ink,
        tertiary = Ink, onTertiary = Kozo, tertiaryContainer = Washi, onTertiaryContainer = Ink,
        background = Kozo, onBackground = Ink,
        surface = Kozo, onSurface = Ink, surfaceVariant = Washi, onSurfaceVariant = Ink,
        surfaceTint = Color.Transparent, inverseSurface = Ink, inverseOnSurface = Bone,
        error = Ink, onError = Kozo, errorContainer = Washi, onErrorContainer = Ink,
        outline = Ink.copy(alpha = .3f), outlineVariant = Ink.copy(alpha = .2f), scrim = Sumi,
        surfaceBright = Kozo, surfaceDim = Washi,
        surfaceContainerLowest = Kozo, surfaceContainerLow = Kozo, surfaceContainer = Kozo,
        surfaceContainerHigh = Washi, surfaceContainerHighest = Washi,
        primaryFixed = Bone, primaryFixedDim = Washi, onPrimaryFixed = Ink, onPrimaryFixedVariant = Ink,
        secondaryFixed = Bone, secondaryFixedDim = Washi, onSecondaryFixed = Ink, onSecondaryFixedVariant = Ink,
        tertiaryFixed = Bone, tertiaryFixedDim = Washi, onTertiaryFixed = Ink, onTertiaryFixedVariant = Ink,
    )
    MaterialTheme(colorScheme = scheme, typography = Typography(
        displayLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontStyle = FontStyle.Italic, fontSize = 48.sp, lineHeight = 54.sp),
        headlineLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontStyle = FontStyle.Italic, fontSize = 36.sp, lineHeight = 42.sp),
        headlineMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontStyle = FontStyle.Italic, fontSize = 28.sp, lineHeight = 34.sp),
        titleLarge = TextStyle(fontFamily = LabelFont, fontSize = 20.sp, lineHeight = 27.sp),
        titleMedium = TextStyle(fontFamily = LabelFont, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium),
        bodyLarge = TextStyle(fontFamily = LabelFont, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = LabelFont, fontSize = 14.sp, lineHeight = 21.sp),
        bodySmall = TextStyle(fontFamily = LabelFont, fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = LabelFont, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        labelMedium = TextStyle(fontFamily = LabelFont, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 1.8.sp),
        labelSmall = TextStyle(fontFamily = LabelFont, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.8.sp),
    ), content = content)
}
