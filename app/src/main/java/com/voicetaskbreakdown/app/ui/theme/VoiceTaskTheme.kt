package com.voicetaskbreakdown.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun VoiceTaskTheme(
    appearance: AppearanceSettings,
    content: @Composable () -> Unit
) {
    val useDark = when (appearance.surfaceMode) {
        SurfaceMode.SYSTEM -> isSystemInDarkTheme()
        SurfaceMode.LIGHT -> false
        SurfaceMode.DARK -> true
    }

    val palette = appearance.colorTheme
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = Color(0xFF0F172A),
            primaryContainer = palette.primaryContainerDark,
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = palette.secondaryDark,
            onSecondary = Color(0xFF0F172A),
            background = Color(0xFF0F172A),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF1E293B),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF283548),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF475569)
        )
    } else {
        lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = Color.White,
            primaryContainer = palette.primaryContainerLight,
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = palette.secondaryLight,
            onSecondary = Color.White,
            background = Color(0xFFF8FAFC),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1)
        )
    }

    val s = appearance.fontSize.scaleFactor
    val scaledTypography = Typography(
        headlineMedium = TextStyle(
            fontSize = (24f * s).sp,
            lineHeight = (30f * s).sp,
            fontWeight = FontWeight.Bold
        ),
        titleLarge = TextStyle(
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp,
            fontWeight = FontWeight.SemiBold
        ),
        titleMedium = TextStyle(
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
            fontWeight = FontWeight.SemiBold
        ),
        titleSmall = TextStyle(
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            fontWeight = FontWeight.SemiBold
        ),
        bodyLarge = TextStyle(
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp,
            fontWeight = FontWeight.Normal
        ),
        bodyMedium = TextStyle(
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            fontWeight = FontWeight.Normal
        ),
        bodySmall = TextStyle(
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            fontWeight = FontWeight.Normal
        ),
        labelLarge = TextStyle(
            fontSize = (14f * s).sp,
            lineHeight = (18f * s).sp,
            fontWeight = FontWeight.Medium
        ),
        labelMedium = TextStyle(
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            fontWeight = FontWeight.Medium
        ),
        labelSmall = TextStyle(
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            fontWeight = FontWeight.Medium
        )
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = scaledTypography,
        content = content
    )
}
