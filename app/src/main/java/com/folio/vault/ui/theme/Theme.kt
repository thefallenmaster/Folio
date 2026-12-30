package com.folio.vault.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.folio.vault.data.local.ThemeMode

object FolioTheme {
    val colors: FolioColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFolioColors.current
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val folioColors = if (useDarkTheme) DarkFolioColors else LightFolioColors

    val materialScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = folioColors.accent,
            onPrimary = folioColors.primaryLabel,
            secondary = folioColors.accent,
            background = folioColors.canvas,
            onBackground = folioColors.primaryLabel,
            surface = folioColors.surface,
            onSurface = folioColors.primaryLabel,
            surfaceVariant = folioColors.elevatedSurface,
            onSurfaceVariant = folioColors.secondaryLabel,
            outline = folioColors.hairline,
            outlineVariant = folioColors.hairline,
            error = folioColors.destructive
        )
    } else {
        lightColorScheme(
            primary = folioColors.accent,
            onPrimary = folioColors.surface,
            secondary = folioColors.accent,
            background = folioColors.canvas,
            onBackground = folioColors.primaryLabel,
            surface = folioColors.surface,
            onSurface = folioColors.primaryLabel,
            surfaceVariant = folioColors.fillSecondary,
            onSurfaceVariant = folioColors.secondaryLabel,
            outline = folioColors.hairline,
            outlineVariant = folioColors.hairline,
            error = folioColors.destructive
        )
    }

    CompositionLocalProvider(
        LocalFolioColors provides folioColors,
        LocalRippleConfiguration provides null
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = FolioMaterialTypography,
            shapes = FolioMaterialShapes,
            content = content
        )
    }
}
