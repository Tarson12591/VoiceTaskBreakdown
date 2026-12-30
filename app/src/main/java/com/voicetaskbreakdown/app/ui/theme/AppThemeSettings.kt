package com.voicetaskbreakdown.app.ui.theme

import androidx.compose.ui.graphics.Color

enum class FontSizePreset(
    val label: String,
    val shortLabel: String,
    val scaleFactor: Float
) {
    SMALL("Small", "S", 0.88f),
    NORMAL("Medium", "M", 1.00f),
    LARGE("Large", "L", 1.16f),
    EXTRA_LARGE("Extra Large", "XL", 1.32f);

    companion object {
        fun fromStored(name: String?): FontSizePreset =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

enum class ColorThemePreset(
    val label: String,
    val primaryLight: Color,
    val secondaryLight: Color,
    val primaryContainerLight: Color,
    val primaryDark: Color,
    val secondaryDark: Color,
    val primaryContainerDark: Color
) {
    INDIGO(
        label = "Indigo",
        primaryLight = Color(0xFF4338CA),
        secondaryLight = Color(0xFF0F766E),
        primaryContainerLight = Color(0xFFE0E7FF),
        primaryDark = Color(0xFFA5B4FC),
        secondaryDark = Color(0xFF5EEAD4),
        primaryContainerDark = Color(0xFF312E81)
    ),
    EMERALD(
        label = "Emerald",
        primaryLight = Color(0xFF047857),
        secondaryLight = Color(0xFF0369A1),
        primaryContainerLight = Color(0xFFD1FAE5),
        primaryDark = Color(0xFF6EE7B7),
        secondaryDark = Color(0xFF7DD3FC),
        primaryContainerDark = Color(0xFF064E3B)
    ),
    OCEAN(
        label = "Ocean",
        primaryLight = Color(0xFF0369A1),
        secondaryLight = Color(0xFF4338CA),
        primaryContainerLight = Color(0xFFE0F2FE),
        primaryDark = Color(0xFF7DD3FC),
        secondaryDark = Color(0xFFA5B4FC),
        primaryContainerDark = Color(0xFF0C4A6E)
    ),
    SUNSET(
        label = "Sunset",
        primaryLight = Color(0xFFC2410C),
        secondaryLight = Color(0xFFB45309),
        primaryContainerLight = Color(0xFFFFEDD5),
        primaryDark = Color(0xFFFDBA74),
        secondaryDark = Color(0xFFFCD34D),
        primaryContainerDark = Color(0xFF7C2D12)
    ),
    PLUM(
        label = "Plum",
        primaryLight = Color(0xFF7E22CE),
        secondaryLight = Color(0xFFBE185D),
        primaryContainerLight = Color(0xFFF3E8FF),
        primaryDark = Color(0xFFD8B4FE),
        secondaryDark = Color(0xFFF9A8D4),
        primaryContainerDark = Color(0xFF581C87)
    ),
    ROSE(
        label = "Rose",
        primaryLight = Color(0xFFBE123C),
        secondaryLight = Color(0xFF9333EA),
        primaryContainerLight = Color(0xFFFFE4E6),
        primaryDark = Color(0xFFFDA4AF),
        secondaryDark = Color(0xFFD8B4FE),
        primaryContainerDark = Color(0xFF881337)
    );

    companion object {
        fun fromStored(name: String?): ColorThemePreset =
            entries.firstOrNull { it.name == name } ?: INDIGO
    }
}

enum class SurfaceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(name: String?): SurfaceMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

data class AppearanceSettings(
    val fontSize: FontSizePreset = FontSizePreset.NORMAL,
    val colorTheme: ColorThemePreset = ColorThemePreset.INDIGO,
    val surfaceMode: SurfaceMode = SurfaceMode.SYSTEM
)
