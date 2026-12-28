package com.bibliatraduzida.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R

private val literata = FontFamily(
    Font(R.font.literata_regular),
    Font(R.font.literata_semibold, weight = FontWeight.SemiBold),
    Font(R.font.literata_italic, style = FontStyle.Italic),
)

private val typography = Typography(
    headlineLarge = TextStyle(fontFamily = literata, fontSize = 32.sp, lineHeight = 43.sp, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontFamily = literata, fontSize = 28.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontFamily = literata, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = literata, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = literata, fontSize = 18.sp, lineHeight = 30.sp),
    bodyMedium = TextStyle(fontFamily = literata, fontSize = 16.sp, lineHeight = 25.sp),
    bodySmall = TextStyle(fontFamily = literata, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = literata, fontSize = 14.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
)

// As duas paletas são verificadas contra shared/tema.json em ReaderThemeTest.
internal val lightColors = lightColorScheme(
    background = Color(0xFFFBF9F5),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1F1B16),
    onSurface = Color(0xFF1F1B16),
    onSurfaceVariant = Color(0xFF3B342C),
    secondary = Color(0xFF6F655A),
    outlineVariant = Color(0xFFE6DFD3),
    outline = Color(0xFFCDC2B2),
    primary = Color(0xFF9A2F1F),
    primaryContainer = Color(0xFFF5E9E3),
    tertiaryContainer = Color(0xFFFFF2A8),
    error = Color(0xFFA12828),
)

internal val darkColors = darkColorScheme(
    background = Color(0xFF171411),
    surface = Color(0xFF211D18),
    onBackground = Color(0xFFEBE3D6),
    onSurface = Color(0xFFEBE3D6),
    onSurfaceVariant = Color(0xFFD6CCBD),
    secondary = Color(0xFFA39887),
    outlineVariant = Color(0xFF352E27),
    outline = Color(0xFF52483C),
    primary = Color(0xFFE39A83),
    primaryContainer = Color(0xFF3A2620),
    tertiaryContainer = Color(0xFF51462A),
    error = Color(0xFFFFA09A),
)

@Composable
fun ReaderTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) darkColors else lightColors,
        typography = typography,
        content = content,
    )
}
