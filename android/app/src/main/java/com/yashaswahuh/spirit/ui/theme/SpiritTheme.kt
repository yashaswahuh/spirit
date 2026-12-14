package com.yashaswahuh.spirit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalIsExpressiveUi = staticCompositionLocalOf { true }
val LocalSpiritAccent = staticCompositionLocalOf { SpiritAccents.first() }

object SpiritSemantic {
    val SafeBgDark = Color(0xFF0A3327)
    val SafeFgDark = Color(0xFF34D399)
    val SafeBgLight = Color(0xFFD1FAE5)
    val SafeFgLight = Color(0xFF047857)

    val DangerBgDark = Color(0xFF3F121D)
    val DangerFgDark = Color(0xFFFB7185)
    val DangerBgLight = Color(0xFFFFE4E6)
    val DangerFgLight = Color(0xFFBE123C)

    val WarningBgDark = Color(0xFF3A280A)
    val WarningFgDark = Color(0xFFFBBF24)
    val WarningBgLight = Color(0xFFFEF3C7)
    val WarningFgLight = Color(0xFFB45309)

    val InfoBgDark = Color(0xFF1D1B4B)
    val InfoFgDark = Color(0xFFA5B4FC)
    val InfoBgLight = Color(0xFFE0E7FF)
    val InfoFgLight = Color(0xFF4338CA)
}

data class AccentPaletteSpec(
    val key: String,
    val label: String,
    val seedHex: Long,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightTertiaryContainer: Color,
    val lightOnTertiaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkTertiaryContainer: Color,
    val darkOnTertiaryContainer: Color
)

val SpiritAccents = listOf(
    AccentPaletteSpec(
        key = "indigo", label = "Indigo", seedHex = 0xFF6366F1,
        heroGradientStart = Color(0xFF4F46E5), heroGradientEnd = Color(0xFF7C3AED),
        lightPrimary = Color(0xFF4F46E5), lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFE0E7FF), lightOnPrimaryContainer = Color(0xFF1E1B4B),
        lightSecondaryContainer = Color(0xFFEDE9FE), lightOnSecondaryContainer = Color(0xFF2E1065),
        lightTertiaryContainer = Color(0xFFFCE7F3), lightOnTertiaryContainer = Color(0xFF500724),
        darkPrimary = Color(0xFF818CF8), darkOnPrimary = Color(0xFF0F0D2E),
        darkPrimaryContainer = Color(0xFF312E81), darkOnPrimaryContainer = Color(0xFFE0E7FF),
        darkSecondaryContainer = Color(0xFF2B2552), darkOnSecondaryContainer = Color(0xFFDDD6FE),
        darkTertiaryContainer = Color(0xFF4A1D3D), darkOnTertiaryContainer = Color(0xFFFBCFE8)
    ),
    AccentPaletteSpec(
        key = "emerald", label = "Emerald", seedHex = 0xFF10B981,
        heroGradientStart = Color(0xFF059669), heroGradientEnd = Color(0xFF0D9488),
        lightPrimary = Color(0xFF059669), lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFD1FAE5), lightOnPrimaryContainer = Color(0xFF022C22),
        lightSecondaryContainer = Color(0xFFCCFBF1), lightOnSecondaryContainer = Color(0xFF042F2E),
        lightTertiaryContainer = Color(0xFFE0F2FE), lightOnTertiaryContainer = Color(0xFF082F49),
        darkPrimary = Color(0xFF34D399), darkOnPrimary = Color(0xFF022C22),
        darkPrimaryContainer = Color(0xFF065F46), darkOnPrimaryContainer = Color(0xFFD1FAE5),
        darkSecondaryContainer = Color(0xFF134E4A), darkOnSecondaryContainer = Color(0xFFCCFBF1),
        darkTertiaryContainer = Color(0xFF0C4A6E), darkOnTertiaryContainer = Color(0xFFBAE6FD)
    ),
    AccentPaletteSpec(
        key = "violet", label = "Violet", seedHex = 0xFF8B5CF6,
        heroGradientStart = Color(0xFF7C3AED), heroGradientEnd = Color(0xFFC026D3),
        lightPrimary = Color(0xFF7C3AED), lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFEDE9FE), lightOnPrimaryContainer = Color(0xFF2E1065),
        lightSecondaryContainer = Color(0xFFFAE8FF), lightOnSecondaryContainer = Color(0xFF4A044E),
        lightTertiaryContainer = Color(0xFFFFE4E6), lightOnTertiaryContainer = Color(0xFF4C0519),
        darkPrimary = Color(0xFFA78BFA), darkOnPrimary = Color(0xFF1E0B4B),
        darkPrimaryContainer = Color(0xFF4C1D95), darkOnPrimaryContainer = Color(0xFFEDE9FE),
        darkSecondaryContainer = Color(0xFF581C87), darkOnSecondaryContainer = Color(0xFFF3E8FF),
        darkTertiaryContainer = Color(0xFF881337), darkOnTertiaryContainer = Color(0xFFFFE4E6)
    ),
    AccentPaletteSpec(
        key = "rose", label = "Rose", seedHex = 0xFFF43F5E,
        heroGradientStart = Color(0xFFE11D48), heroGradientEnd = Color(0xFFDB2777),
        lightPrimary = Color(0xFFE11D48), lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFFE4E6), lightOnPrimaryContainer = Color(0xFF4C0519),
        lightSecondaryContainer = Color(0xFFFCE7F3), lightOnSecondaryContainer = Color(0xFF500724),
        lightTertiaryContainer = Color(0xFFFEF3C7), lightOnTertiaryContainer = Color(0xFF451A03),
        darkPrimary = Color(0xFFFB7185), darkOnPrimary = Color(0xFF4C0519),
        darkPrimaryContainer = Color(0xFF881337), darkOnPrimaryContainer = Color(0xFFFFE4E6),
        darkSecondaryContainer = Color(0xFF701A44), darkOnSecondaryContainer = Color(0xFFFCE7F3),
        darkTertiaryContainer = Color(0xFF78350F), darkOnTertiaryContainer = Color(0xFFFEF3C7)
    ),
    AccentPaletteSpec(
        key = "amber", label = "Amber", seedHex = 0xFFF59E0B,
        heroGradientStart = Color(0xFFD97706), heroGradientEnd = Color(0xFFEA580C),
        lightPrimary = Color(0xFFD97706), lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFEF3C7), lightOnPrimaryContainer = Color(0xFF451A03),
        lightSecondaryContainer = Color(0xFFFFEDD5), lightOnSecondaryContainer = Color(0xFF431407),
        lightTertiaryContainer = Color(0xFFECFCCB), lightOnTertiaryContainer = Color(0xFF1A2E05),
        darkPrimary = Color(0xFFFBBF24), darkOnPrimary = Color(0xFF451A03),
        darkPrimaryContainer = Color(0xFF78350F), darkOnPrimaryContainer = Color(0xFFFEF3C7),
        darkSecondaryContainer = Color(0xFF7C2D12), darkOnSecondaryContainer = Color(0xFFFFEDD5),
        darkTertiaryContainer = Color(0xFF365314), darkOnTertiaryContainer = Color(0xFFECFCCB)
    ),
    AccentPaletteSpec(
        key = "cyan", label = "Cyan", seedHex = 0xFF06B6D4,
        heroGradientStart = Color(0xFF0284C7), heroGradientEnd = Color(0xFF0891B2),
        lightPrimary = Color(0xFF0891B2), lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFCFFAFE), lightOnPrimaryContainer = Color(0xFF083344),
        lightSecondaryContainer = Color(0xFFE0F2FE), lightOnSecondaryContainer = Color(0xFF0C4A6E),
        lightTertiaryContainer = Color(0xFFE0E7FF), lightOnTertiaryContainer = Color(0xFF1E1B4B),
        darkPrimary = Color(0xFF38BDF8), darkOnPrimary = Color(0xFF082F49),
        darkPrimaryContainer = Color(0xFF0E4F6B), darkOnPrimaryContainer = Color(0xFFCFFAFE),
        darkSecondaryContainer = Color(0xFF164E63), darkOnSecondaryContainer = Color(0xFFE0F2FE),
        darkTertiaryContainer = Color(0xFF312E81), darkOnTertiaryContainer = Color(0xFFE0E7FF)
    )
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val ExpressiveTypography = Typography(
    displaySmall = TextStyle(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun SpiritTheme(
    themeMode: String = "system",
    accentKey: String = "indigo",
    uiStyle: String = "expressive",
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val isExpressive = uiStyle != "classic"
    val context = LocalContext.current

    val accentSpec = SpiritAccents.firstOrNull { it.key == accentKey } ?: SpiritAccents.first()

    val colorScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (isDark) {
        darkColorScheme(
            primary = accentSpec.darkPrimary,
            onPrimary = accentSpec.darkOnPrimary,
            primaryContainer = accentSpec.darkPrimaryContainer,
            onPrimaryContainer = accentSpec.darkOnPrimaryContainer,
            secondary = accentSpec.darkPrimary.copy(alpha = 0.85f),
            secondaryContainer = accentSpec.darkSecondaryContainer,
            onSecondaryContainer = accentSpec.darkOnSecondaryContainer,
            tertiaryContainer = accentSpec.darkTertiaryContainer,
            onTertiaryContainer = accentSpec.darkOnTertiaryContainer,
            background = Color(0xFF0B0D14),
            onBackground = Color(0xFFF3F4FA),
            surface = Color(0xFF0B0D14),
            onSurface = Color(0xFFF3F4FA),
            onSurfaceVariant = Color(0xFFA2A8C0),
            surfaceContainerLowest = Color(0xFF07080D),
            surfaceContainerLow = Color(0xFF141724),
            surfaceContainer = Color(0xFF1A1E2F),
            surfaceContainerHigh = Color(0xFF22273D),
            surfaceContainerHighest = Color(0xFF2D334E),
            outline = Color(0xFF475070),
            outlineVariant = Color(0xFF2A3047),
            error = Color(0xFFFB7185),
            onError = Color(0xFF4C0519),
            errorContainer = Color(0xFF4A1322),
            onErrorContainer = Color(0xFFFFD6DC)
        )
    } else {
        lightColorScheme(
            primary = accentSpec.lightPrimary,
            onPrimary = accentSpec.lightOnPrimary,
            primaryContainer = accentSpec.lightPrimaryContainer,
            onPrimaryContainer = accentSpec.lightOnPrimaryContainer,
            secondary = accentSpec.lightPrimary,
            secondaryContainer = accentSpec.lightSecondaryContainer,
            onSecondaryContainer = accentSpec.lightOnSecondaryContainer,
            tertiaryContainer = accentSpec.lightTertiaryContainer,
            onTertiaryContainer = accentSpec.lightOnTertiaryContainer,
            background = Color(0xFFF7F7FC),
            onBackground = Color(0xFF111322),
            surface = Color(0xFFF7F7FC),
            onSurface = Color(0xFF111322),
            onSurfaceVariant = Color(0xFF565C75),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFF0F1FA),
            surfaceContainerHigh = Color(0xFFE7E9F6),
            surfaceContainerHighest = Color(0xFFDCDEF0),
            outline = Color(0xFF8C92AD),
            outlineVariant = Color(0xFFD8DCEF),
            error = Color(0xFFE11D48),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFE4E6),
            onErrorContainer = Color(0xFF881337)
        )
    }

    CompositionLocalProvider(
        LocalIsExpressiveUi provides isExpressive,
        LocalSpiritAccent provides accentSpec
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = if (isExpressive) ExpressiveShapes else ClassicShapes,
            typography = if (isExpressive) ExpressiveTypography else Typography(),
            content = content
        )
    }
}
