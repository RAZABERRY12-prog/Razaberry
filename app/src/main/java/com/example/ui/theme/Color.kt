package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Razaberry Signature Orange Spectrum (Default Preset)
val OrangeVibrant = Color(0xFFF97316)
val OrangeBright = Color(0xFFFB923C)
val OrangePeach = Color(0xFFFDBA74)
val OrangeGlow = Color(0xFFFFEDD5)
val OrangeDeep = Color(0xFFEA580C)
val OrangeBurnt = Color(0xFFC2410C)
val OrangeEmber = Color(0xFF9A3412)
val OrangeDarkContainer = Color(0xFF3A1D0B)
val OrangeSubtleSurface = Color(0xFF28180E)

// Warm Obsidian Dark Mode Palette (Default)
val ObsidianBg = Color(0xFF0E0D0C)
val ObsidianSurface = Color(0xFF171412)
val ObsidianCard = Color(0xFF1F1A17)
val ObsidianCardHigh = Color(0xFF28221E)
val ObsidianHighest = Color(0xFF332B26)
val WarmBorder = Color(0xFF3B312B)
val WarmTextPrimary = Color(0xFFF5F0EB)
val WarmTextSecondary = Color(0xFFB5ABA2)
val WarmTextMuted = Color(0xFF8A7F76)

// Warm Neutral Light Mode Palette (Optional Toggle in Settings)
val CreamBg = Color(0xFFFAF7F4)
val CreamSurface = Color(0xFFF2ECE6)
val CreamCard = Color(0xFFFFFFFF)
val CreamBorder = Color(0xFFE3D8CE)
val EspressoText = Color(0xFF1C1714)
val EspressoSecondary = Color(0xFF5C5047)

// Semantic & Module Accent Tokens
val SuccessEmerald = Color(0xFF34D399)
val SuccessDarkBg = Color(0xFF0E2920)
val WarningAmber = Color(0xFFFBBF24)
val WarningDarkBg = Color(0xFF2B210B)
val ErrorCoral = Color(0xFFF87171)
val ErrorDarkBg = Color(0xFF2E1414)

// Friend Sync Accent (Side-by-Side Comparison)
val FriendBlue = Color(0xFF3B82F6)
val FriendBlueSoft = Color(0xFF93C5FD)
val FriendBlueBg = Color(0xFF12223B)

// Cycle Sync Accent (Female-Only Module)
val CycleRose = Color(0xFFFB7185)
val CycleRoseSoft = Color(0xFFFECDD3)
val CycleRoseBg = Color(0xFF30151C)
val CycleRoseDeep = Color(0xFFE11D48)

// Category Accent Tokens (Shades of Orange + Warm Amber)
val CatCollege = Color(0xFFEA580C)
val CatStudy = Color(0xFFF97316)
val CatWorkout = Color(0xFFFB923C)
val CatHabit = Color(0xFFFDBA74)
val CatSleep = Color(0xFF9A3412)
val CatBreak = Color(0xFF78716C)

enum class AccentPreset(
    val key: String,
    val displayName: String,
    val tagline: String,
    val primary: Color,
    val bright: Color,
    val soft: Color,
    val glowHighlight: Color,
    val deep: Color,
    val darkContainer: Color,
    val subtleSurface: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color
) {
    ORANGE(
        key = "ORANGE",
        displayName = "Vibrant Orange",
        tagline = "Signature Razaberry energy",
        primary = Color(0xFFF97316),
        bright = Color(0xFFFB923C),
        soft = Color(0xFFFDBA74),
        glowHighlight = Color(0xFFFFEDD5),
        deep = Color(0xFFEA580C),
        darkContainer = Color(0xFF3A1D0B),
        subtleSurface = Color(0xFF28180E),
        lightPrimary = Color(0xFFEA580C),
        lightContainer = Color(0xFFFFEDD5),
        lightOnContainer = Color(0xFF7C2D12)
    ),
    AMBER(
        key = "AMBER",
        displayName = "Solar Amber",
        tagline = "Warm golden focus glow",
        primary = Color(0xFFF59E0B),
        bright = Color(0xFFFBBF24),
        soft = Color(0xFFFCD34D),
        glowHighlight = Color(0xFFFEF3C7),
        deep = Color(0xFFD97706),
        darkContainer = Color(0xFF382606),
        subtleSurface = Color(0xFF261C0A),
        lightPrimary = Color(0xFFB45309),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF78350F)
    ),
    CRIMSON(
        key = "CRIMSON",
        displayName = "Deep Crimson",
        tagline = "High-contrast obsidian ember",
        primary = Color(0xFFE11D48),
        bright = Color(0xFFFB7185),
        soft = Color(0xFFFDA4AF),
        glowHighlight = Color(0xFFFFE4E6),
        deep = Color(0xFFBE123C),
        darkContainer = Color(0xFF3B0E1A),
        subtleSurface = Color(0xFF280F16),
        lightPrimary = Color(0xFFBE123C),
        lightContainer = Color(0xFFFFE4E6),
        lightOnContainer = Color(0xFF881337)
    ),
    COPPER(
        key = "COPPER",
        displayName = "Sunset Coral",
        tagline = "Smoky terracotta neon",
        primary = Color(0xFFFF6B4A),
        bright = Color(0xFFFF8F75),
        soft = Color(0xFFFFB4A1),
        glowHighlight = Color(0xFFFFE8E2),
        deep = Color(0xFFD94A2B),
        darkContainer = Color(0xFF3D1912),
        subtleSurface = Color(0xFF291410),
        lightPrimary = Color(0xFFC2410C),
        lightContainer = Color(0xFFFFE8E2),
        lightOnContainer = Color(0xFF7C2D12)
    );

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ORANGE
    }
}
