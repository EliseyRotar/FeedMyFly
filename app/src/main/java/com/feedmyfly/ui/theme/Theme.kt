package com.feedmyfly.ui.theme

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

// Warm, friendly palette taken from the fly itself: chitin browns, eye red,
// wing iridescence. Roles stay consistent across the app.
val Chitin = Color(0xFFB07C47)
val ChitinDark = Color(0xFF6E4A27)
val EyeRed = Color(0xFFB5362C)
val WingBlue = Color(0xFF6FB3C9)
val Honey = Color(0xFFE8A33D)
val Leaf = Color(0xFF5E8F4A)
val Cream = Color(0xFFFBF2E2)
val Ink = Color(0xFF2C1F14)

private val light = lightColorScheme(
    primary = Chitin, onPrimary = Color.White,
    primaryContainer = Color(0xFFF2DCBE), onPrimaryContainer = ChitinDark,
    secondary = WingBlue, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EDF4), onSecondaryContainer = Color(0xFF17424F),
    tertiary = Honey, onTertiary = Color(0xFF3A2606),
    error = EyeRed, onError = Color.White,
    background = Cream, onBackground = Ink,
    surface = Color(0xFFFFF9EF), onSurface = Ink,
    surfaceVariant = Color(0xFFEFE2CE), onSurfaceVariant = Color(0xFF574434),
    outline = Color(0xFF9C8A6E),
)

private val dark = darkColorScheme(
    primary = Color(0xFFE2B57E), onPrimary = Color(0xFF3B2611),
    primaryContainer = Color(0xFF55381C), onPrimaryContainer = Color(0xFFF7DEBE),
    secondary = Color(0xFF9DD3E4), onSecondary = Color(0xFF053543),
    tertiary = Color(0xFFF0C176), onTertiary = Color(0xFF402B05),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    background = Color(0xFF1A140E), onBackground = Color(0xFFF1E3D2),
    surface = Color(0xFF221A12), onSurface = Color(0xFFF1E3D2),
    surfaceVariant = Color(0xFF4D3F31), onSurfaceVariant = Color(0xFFD5C3AE),
)

private val typography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 32.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 17.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp),
)

@Composable
fun FeedMyFlyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) dark else light, typography = typography, content = content)
}
