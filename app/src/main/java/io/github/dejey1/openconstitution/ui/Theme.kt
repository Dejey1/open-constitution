package io.github.dejey1.openconstitution.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.dejey1.openconstitution.Appearance

private val paper = lightColorScheme(
    primary = Color(0xFF163C5A), onPrimary = Color.White,
    primaryContainer = Color(0xFFDFEAF2), onPrimaryContainer = Color(0xFF11354E),
    secondary = Color(0xFF835421), secondaryContainer = Color(0xFFF5E6C9),
    onSecondaryContainer = Color(0xFF5C3A16),
    surface = Color(0xFFFBF8F1), surfaceContainer = Color(0xFFF1EDE3),
    surfaceContainerHigh = Color(0xFFF7F3E9), onSurface = Color(0xFF182C3A),
    onSurfaceVariant = Color(0xFF52606A), outline = Color(0xFF79786F),
    outlineVariant = Color(0xFFDCD5C6),
)

private val night = darkColorScheme(
    primary = Color(0xFFB9D9F6), onPrimary = Color(0xFF0C3049),
    primaryContainer = Color(0xFF233F54), onPrimaryContainer = Color(0xFFD7EBFC),
    secondary = Color(0xFFE7BE81), secondaryContainer = Color(0xFF443622),
    onSecondaryContainer = Color(0xFFFFE2B5),
    surface = Color(0xFF121C26), surfaceContainer = Color(0xFF1E2A36),
    surfaceContainerHigh = Color(0xFF263543), onSurface = Color(0xFFF5EEE2),
    onSurfaceVariant = Color(0xFFB8C4CE), outline = Color(0xFF8B959F),
    outlineVariant = Color(0xFF384855),
)

private val type = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 26.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 21.sp, lineHeight = 29.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
)

@Composable
fun OpenTheme(appearance: Appearance, content: @Composable (Boolean) -> Unit) {
    val dark = when (appearance) {
        Appearance.System -> isSystemInDarkTheme()
        Appearance.Dark -> true
        Appearance.Light -> false
    }
    MaterialTheme(colorScheme = if (dark) night else paper, typography = type) {
        content(dark)
    }
}

internal val colors @Composable get() = MaterialTheme.colorScheme
internal val systemPaper @Composable get() = if (isSystemInDarkTheme()) night.surface else paper.surface
internal val fonts @Composable get() = MaterialTheme.typography
internal val transcriptStyle = TextStyle(
    fontFamily = FontFamily.Serif, fontSize = 20.sp, lineHeight = 32.sp,
)
