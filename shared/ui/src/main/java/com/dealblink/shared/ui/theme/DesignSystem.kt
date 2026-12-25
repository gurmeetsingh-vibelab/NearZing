package com.dealblink.shared.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppRole {
    CUSTOMER,
    BUSINESS
}

@Immutable
data class DealColors(
    val flashSale: Color,
    val onFlashSale: Color,
    val flashSaleContainer: Color,
    val onFlashSaleContainer: Color,
    val discountBadge: Color,
    val onDiscountBadge: Color,
    val liveGreen: Color,
    val liveGreenContainer: Color,
    val onLiveGreenContainer: Color,
    val eventPurple: Color,
    val eventPurpleContainer: Color,
    val onEventPurpleContainer: Color,
    val warningAmber: Color,
    val warningAmberContainer: Color,
    val onWarningAmberContainer: Color,
    val expiredNeutral: Color,
    val expiredContainer: Color,
    val onExpiredContainer: Color,
    val verifiedBlue: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color
)

private val LightDealColors = DealColors(
    flashSale = Color(0xFFEA580C),
    onFlashSale = Color(0xFFFFFFFF),
    flashSaleContainer = Color(0xFFFFF1E8),
    onFlashSaleContainer = Color(0xFF9A3412),
    discountBadge = Color(0xFFDC2626),
    onDiscountBadge = Color(0xFFFFFFFF),
    liveGreen = Color(0xFF15803D),
    liveGreenContainer = Color(0xFFDCFCE7),
    onLiveGreenContainer = Color(0xFF14532D),
    eventPurple = Color(0xFF7C3AED),
    eventPurpleContainer = Color(0xFFF3E8FF),
    onEventPurpleContainer = Color(0xFF4C1D95),
    warningAmber = Color(0xFFD97706),
    warningAmberContainer = Color(0xFFFEF3C7),
    onWarningAmberContainer = Color(0xFF78350F),
    expiredNeutral = Color(0xFF71717A),
    expiredContainer = Color(0xFFE4E4E7),
    onExpiredContainer = Color(0xFF3F3F46),
    verifiedBlue = Color(0xFF155EEF),
    shimmerBase = Color(0xFFE7E8EC),
    shimmerHighlight = Color(0xFFF6F7F9)
)

// Pure neutral carbon/charcoal dark semantic tokens (0% navy/blue tint on neutrals)
private val DarkDealColors = DealColors(
    flashSale = Color(0xFFFB923C),
    onFlashSale = Color(0xFF1F0C02),
    flashSaleContainer = Color(0xFF331E12),
    onFlashSaleContainer = Color(0xFFFED7AA),
    discountBadge = Color(0xFFF87171),
    onDiscountBadge = Color(0xFF2B0B0E),
    liveGreen = Color(0xFF4ADE80),
    liveGreenContainer = Color(0xFF142B1E),
    onLiveGreenContainer = Color(0xFFBBF7D0),
    eventPurple = Color(0xFFC4B5FD),
    eventPurpleContainer = Color(0xFF281D3D),
    onEventPurpleContainer = Color(0xFFEDE9FE),
    warningAmber = Color(0xFFFBBF24),
    warningAmberContainer = Color(0xFF2F2512),
    onWarningAmberContainer = Color(0xFFFEF3C7),
    expiredNeutral = Color(0xFFA1A1AA),
    expiredContainer = Color(0xFF27272A),
    onExpiredContainer = Color(0xFFD4D4D8),
    verifiedBlue = Color(0xFF60A5FA),
    shimmerBase = Color(0xFF202024),
    shimmerHighlight = Color(0xFF303036)
)

val LocalDealColors = staticCompositionLocalOf { LightDealColors }

object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
    val screenHorizontal = 16.dp
    val cardPadding = 12.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

private val CrispPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val CenteredLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

// Standard big-platform typography: zero legacy Android font padding, optical vertical centering,
// and refined tight negative tracking on headings for consistent visual polish across all displays.
val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.35).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.25).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.05.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        platformStyle = CrispPlatformTextStyle,
        lineHeightStyle = CenteredLineHeightStyle
    )
)

// Unified NearZing Brand Blue Light — crisp neutral grays + NearZing Blue primary
private val CustomerLightColorScheme = lightColorScheme(
    primary = Color(0xFF155EEF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8F0FE),
    onPrimaryContainer = Color(0xFF0F3D99),
    secondary = Color(0xFF15803D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF1F2F5),
    onSurfaceVariant = Color(0xFF71717A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Color(0xFFF1F2F5),
    surfaceContainerHigh = Color(0xFFEAECEF),
    surfaceContainerHighest = Color(0xFFE4E4E7),
    outline = Color(0xFFD4D4D8),
    outlineVariant = Color(0xFFE4E4E7),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFF991B1B)
)

// Pure neutral carbon/charcoal Dark (0% navy/blue tint) + NearZing Brand Blue primary
private val CustomerDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1B2A44),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF142B1E),
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Color(0xFF280D59),
    tertiaryContainer = Color(0xFF281D3D),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF1F1F23),
    surfaceContainerHigh = Color(0xFF26262B),
    surfaceContainerHighest = Color(0xFF2F2F35),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF2A2A2F),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0B0E),
    errorContainer = Color(0xFF2C1B1E),
    onErrorContainer = Color(0xFFFCA5A5)
)

// NearZing Partner Light — identical NearZing Brand Blue + neutral grays + amber highlight
private val BusinessLightColorScheme = lightColorScheme(
    primary = Color(0xFF155EEF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8F0FE),
    onPrimaryContainer = Color(0xFF0F3D99),
    secondary = Color(0xFF15803D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF1F2F5),
    onSurfaceVariant = Color(0xFF71717A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Color(0xFFF1F2F5),
    surfaceContainerHigh = Color(0xFFEAECEF),
    surfaceContainerHighest = Color(0xFFE4E4E7),
    outline = Color(0xFFD4D4D8),
    outlineVariant = Color(0xFFE4E4E7),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFF991B1B)
)

// NearZing Partner Dark — identical pure neutral carbon/charcoal Dark + NearZing Brand Blue
private val BusinessDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1B2A44),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF142B1E),
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3B1D04),
    tertiaryContainer = Color(0xFF2F2512),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF1F1F23),
    surfaceContainerHigh = Color(0xFF26262B),
    surfaceContainerHighest = Color(0xFF2F2F35),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF2A2A2F),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0B0E),
    errorContainer = Color(0xFF2C1B1E),
    onErrorContainer = Color(0xFFFCA5A5)
)

/**
 * Shared high-contrast OutlinedTextField colors for BOTH Light and Pure Carbon Dark themes.
 * Guarantees crisp input text, visible cursor, solid surface container, and unmistakable
 * focused/unfocused borders across every phone and keyboard state.
 */
@Composable
fun NearZingTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.primary,
    errorCursorColor = MaterialTheme.colorScheme.error,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    errorContainerColor = MaterialTheme.colorScheme.surface,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
    errorBorderColor = MaterialTheme.colorScheme.error,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorLabelColor = MaterialTheme.colorScheme.error,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
    focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorSupportingTextColor = MaterialTheme.colorScheme.error
)

object NearZingTheme {
    val colors: DealColors
        @Composable get() = LocalDealColors.current
}

@Composable
fun NearZingTheme(
    appRole: AppRole = AppRole.CUSTOMER,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (appRole) {
        AppRole.CUSTOMER -> if (darkTheme) CustomerDarkColorScheme else CustomerLightColorScheme
        AppRole.BUSINESS -> if (darkTheme) BusinessDarkColorScheme else BusinessLightColorScheme
    }
    val dealColors = if (darkTheme) DarkDealColors else LightDealColors
    val currentDensity = LocalDensity.current
    val clampedDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale.coerceIn(0.90f, 1.12f)
    )

    CompositionLocalProvider(
        LocalDealColors provides dealColors,
        LocalDensity provides clampedDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

/** Backwards-compatible alias delegating to [NearZingTheme]. */
object DealBlinkTheme {
    val colors: DealColors
        @Composable get() = NearZingTheme.colors
}

/** Backwards-compatible alias delegating to [NearZingTheme]. */
@Composable
fun DealBlinkTheme(
    appRole: AppRole = AppRole.CUSTOMER,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    NearZingTheme(
        appRole = appRole,
        darkTheme = darkTheme,
        content = content
    )
}
