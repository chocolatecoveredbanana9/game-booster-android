package com.gamebooster.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.gamebooster.app.domain.model.AppThemeStyle

@Composable
fun GameBoosterTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.OLED_BLACK,
    content: @Composable () -> Unit
) {
    val bg = when (themeStyle) {
        AppThemeStyle.OLED_BLACK -> PureBlack
        AppThemeStyle.CARBON_DARK -> DarkBackground
        AppThemeStyle.STEALTH_GREEN -> StealthBackground
    }
    val card = when (themeStyle) {
        AppThemeStyle.OLED_BLACK -> DarkCard
        AppThemeStyle.CARBON_DARK -> Color(0xFF141914)
        AppThemeStyle.STEALTH_GREEN -> Color(0xFF0E1B0F)
    }

    val colorScheme = darkColorScheme(
        primary = NeonGreen,
        onPrimary = PureBlack,
        primaryContainer = DimGreen,
        onPrimaryContainer = NeonGreen,
        secondary = SecondaryGreen,
        onSecondary = PureBlack,
        background = bg,
        onBackground = PureWhite,
        surface = card,
        onSurface = PureWhite,
        surfaceVariant = DarkCardElevated,
        onSurfaceVariant = SecondaryText,
        outline = CardBorderSubtle,
        error = RiskRed,
        onError = PureWhite
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GameBoosterTypography,
        content = content
    )
}
