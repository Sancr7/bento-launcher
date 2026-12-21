package com.bentolauncher.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bentolauncher.R

val DotGothicFontFamily = FontFamily(
    Font(R.font.dotgothic16_regular, FontWeight.Normal)
)

private val FallbackDarkColors = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFC2C9D6),
    onSecondary = Color(0xFF283141),
    secondaryContainer = Color(0xFF2D3546),
    onSecondaryContainer = Color(0xFFE0E6F2),
    tertiary = Color(0xFFD0BCFF),
    background = Color.Transparent,
    onBackground = Color(0xFFF3F5FA),
    surface = Color(0xFF10141C),
    onSurface = Color(0xFFF3F5FA),
    surfaceVariant = Color(0xFF1C2330),
    onSurfaceVariant = Color(0xFFB8C2D4),
    outline = Color(0xFF475166)
)

private val BentoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DotGothicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 64.sp,
        lineHeight = 68.sp,
        letterSpacing = 1.sp
    ),
    displayMedium = TextStyle(
        fontFamily = DotGothicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 48.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun BentoLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> FallbackDarkColors
    }

    // Keep wallpaper transparent behind the launcher surface while inheriting Material You accents
    val launcherScheme = baseScheme.copy(
        background = Color.Transparent
    )

    MaterialTheme(
        colorScheme = launcherScheme,
        typography = BentoTypography,
        content = content
    )
}

/**
 * Glassy frosted Bento card surface that blends dark translucency with Material You accents
 * and a crisp hairline highlight border so tiles stay legible over any wallpaper.
 */
@Composable
fun Modifier.bentoGlassTile(
    opacity: Float,
    shape: Shape = RoundedCornerShape(22.dp),
    accentHighlight: Boolean = false,
    borderWidth: Dp = 1.dp
): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    val topColor = if (accentHighlight) {
        colorScheme.primaryContainer.copy(alpha = (opacity + 0.14f).coerceAtMost(0.78f))
    } else {
        Color(0xFF0E131D).copy(alpha = (opacity + 0.08f).coerceAtMost(0.78f))
    }
    val bottomColor = Color(0xFF090D15).copy(alpha = (opacity + 0.18f).coerceAtMost(0.84f))
    val borderColor = if (accentHighlight) {
        colorScheme.primary.copy(alpha = 0.52f)
    } else {
        Color.White.copy(alpha = 0.18f)
    }

    return this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor)
            )
        )
        .border(
            width = borderWidth,
            color = borderColor,
            shape = shape
        )
}
