package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.i18n.isRtlLanguage

private val AshaLightColorScheme = lightColorScheme(
    primary = DeepForestGreen,
    onPrimary = PureWhiteSurface,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = DeepMintText,
    secondary = FollowupAmber,
    onSecondary = PureWhiteSurface,
    secondaryContainer = FollowupAmberBg,
    onSecondaryContainer = FollowupAmberInk,
    tertiary = FollowupAmber,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = FollowupAmberBg,
    onTertiaryContainer = FollowupAmberInk,
    error = WarningCrimson,
    onError = PureWhiteSurface,
    errorContainer = WarningCrimsonBg,
    onErrorContainer = WarningCrimsonInk,
    background = CreamBackground,
    onBackground = DeepInkText,
    surface = PureWhiteSurface,
    onSurface = DeepInkText,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = MutedInkText,
    outline = OutlineStone
)

@Composable
fun AshaTheme(
    languageCode: String = "en-IN",
    content: @Composable () -> Unit
) {
    val direction = if (isRtlLanguage(languageCode)) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = typographyForLanguage(languageCode)

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = AshaLightColorScheme,
            typography = typography,
            content = content
        )
    }
}
