package com.folio.vault.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.folio.vault.data.local.FolderColor

@Immutable
data class FolioColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val fillSecondary: Color,
    val hairline: Color,
    val primaryLabel: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val accent: Color,
    val accentMuted: Color,
    val destructive: Color,
    val warning: Color,
    val success: Color,
    val frostedBackground: Color,
    val pressHighlight: Color
) {
    fun folderColor(tag: FolderColor?): Color {
        val resolved = tag ?: FolderColor.BLUE
        return Color(if (isDark) resolved.darkHex else resolved.lightHex)
    }
}

val LightFolioColors = FolioColors(
    isDark = false,
    canvas = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFFFFFFF),
    fillSecondary = Color(0xFFE5E5EA),
    hairline = Color(0xFFC6C6C8),
    primaryLabel = Color(0xFF000000),
    secondaryLabel = Color(0xFF8E8E93),
    tertiaryLabel = Color(0xFFAEAEB2),
    accent = Color(0xFF007AFF),
    accentMuted = Color(0x1A007AFF),
    destructive = Color(0xFFFF3B30),
    warning = Color(0xFFFF9500),
    success = Color(0xFF34C759),
    frostedBackground = Color(0xFAF9F9FB),
    pressHighlight = Color(0x0D000000)
)

val DarkFolioColors = FolioColors(
    isDark = true,
    canvas = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    elevatedSurface = Color(0xFF2C2C2E),
    fillSecondary = Color(0xFF2C2C2E),
    hairline = Color(0xFF38383A),
    primaryLabel = Color(0xFFFFFFFF),
    secondaryLabel = Color(0xFF8E8E93),
    tertiaryLabel = Color(0xFF636366),
    accent = Color(0xFF0A84FF),
    accentMuted = Color(0x260A84FF),
    destructive = Color(0xFFFF453A),
    warning = Color(0xFFFF9F0A),
    success = Color(0xFF30D158),
    frostedBackground = Color(0xFA141416),
    pressHighlight = Color(0x14FFFFFF)
)

val LocalFolioColors = staticCompositionLocalOf { LightFolioColors }
