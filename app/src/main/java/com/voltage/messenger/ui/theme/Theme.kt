package com.voltage.messenger.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voltage.messenger.model.AppThemeConfig

enum class UiDesignStyle {
    MATERIAL_YOU,
    LIQUID_GLASS
}

val LocalDesignStyle = staticCompositionLocalOf { UiDesignStyle.MATERIAL_YOU }
val LocalThemeConfig = staticCompositionLocalOf { AppThemeConfig() }

private fun presetColorScheme(preset: Int, dark: Boolean): ColorScheme = when (preset) {
    2 -> if (dark) darkColorScheme(
        primary = Color(0xFF6EE7B7), onPrimary = Color(0xFF003826),
        primaryContainer = Color(0xFF065F46), onPrimaryContainer = Color(0xFFD1FAE5),
        secondaryContainer = Color(0xFF1F2F2A), surface = Color(0xFF0E1412), surfaceContainer = Color(0xFF19221F)
    ) else lightColorScheme(
        primary = Color(0xFF059669), onPrimary = Color.White,
        primaryContainer = Color(0xFFD1FAE5), onPrimaryContainer = Color(0xFF022C22),
        secondaryContainer = Color(0xFFE6F4EE), surface = Color(0xFFF6FBF9), surfaceContainer = Color(0xFFEAF3EF)
    )

    3 -> if (dark) darkColorScheme(
        primary = Color(0xFFD8B4FE), onPrimary = Color(0xFF3B0764),
        primaryContainer = Color(0xFF581C87), onPrimaryContainer = Color(0xFFF3E8FF),
        secondaryContainer = Color(0xFF2B2233), surface = Color(0xFF131017), surfaceContainer = Color(0xFF1E1924)
    ) else lightColorScheme(
        primary = Color(0xFF7C3AED), onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE9FE), onPrimaryContainer = Color(0xFF2E1065),
        secondaryContainer = Color(0xFFF3EFFB), surface = Color(0xFFFAF8FE), surfaceContainer = Color(0xFFF0EBF9)
    )

    4 -> if (dark) darkColorScheme(
        primary = Color(0xFFFDBA74), onPrimary = Color(0xFF431407),
        primaryContainer = Color(0xFF9A3412), onPrimaryContainer = Color(0xFFFFEDD5),
        secondaryContainer = Color(0xFF31241E), surface = Color(0xFF16110F), surfaceContainer = Color(0xFF221B18)
    ) else lightColorScheme(
        primary = Color(0xFFEA580C), onPrimary = Color.White,
        primaryContainer = Color(0xFFFFEDD5), onPrimaryContainer = Color(0xFF431407),
        secondaryContainer = Color(0xFFFBEFE8), surface = Color(0xFFFFFAF7), surfaceContainer = Color(0xFFF7EEE8)
    )

    else -> if (dark) darkColorScheme(
        primary = Color(0xFFA8C7FA), onPrimary = Color(0xFF062E6F),
        primaryContainer = Color(0xFF1E3A8A), onPrimaryContainer = Color(0xFFD3E3FD),
        secondaryContainer = Color(0xFF232834), surface = Color(0xFF101319), surfaceContainer = Color(0xFF1B202A)
    ) else lightColorScheme(
        primary = Color(0xFF2563EB), onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE), onPrimaryContainer = Color(0xFF172554),
        secondaryContainer = Color(0xFFE8EEF7), surface = Color(0xFFF8FAFE), surfaceContainer = Color(0xFFEDF2FA)
    )
}

fun resolveFontFamily(preset: Int): FontFamily = when (preset) {
    1 -> FontFamily.SansSerif
    2 -> FontFamily.Monospace
    3 -> FontFamily.Serif
    else -> FontFamily.Default
}

private fun buildCustomTypography(preset: Int, scale: Float): Typography {
    val base = Typography()
    val ff = resolveFontFamily(preset)
    val s = scale.coerceIn(0.85f, 1.25f)
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = ff, fontSize = base.displayLarge.fontSize * s),
        headlineMedium = base.headlineMedium.copy(fontFamily = ff, fontSize = base.headlineMedium.fontSize * s),
        titleLarge = base.titleLarge.copy(fontFamily = ff, fontSize = base.titleLarge.fontSize * s),
        titleMedium = base.titleMedium.copy(fontFamily = ff, fontSize = base.titleMedium.fontSize * s),
        titleSmall = base.titleSmall.copy(fontFamily = ff, fontSize = base.titleSmall.fontSize * s),
        bodyLarge = base.bodyLarge.copy(fontFamily = ff, fontSize = base.bodyLarge.fontSize * s),
        bodyMedium = base.bodyMedium.copy(fontFamily = ff, fontSize = base.bodyMedium.fontSize * s),
        bodySmall = base.bodySmall.copy(fontFamily = ff, fontSize = base.bodySmall.fontSize * s),
        labelLarge = base.labelLarge.copy(fontFamily = ff, fontSize = base.labelLarge.fontSize * s),
        labelMedium = base.labelMedium.copy(fontFamily = ff, fontSize = base.labelMedium.fontSize * s),
        labelSmall = base.labelSmall.copy(fontFamily = ff, fontSize = base.labelSmall.fontSize * s)
    )
}

fun outgoingBubbleBrush(gradientPreset: Int, scheme: ColorScheme): Brush = when (gradientPreset) {
    0 -> Brush.linearGradient(listOf(scheme.primaryContainer, scheme.primaryContainer))
    2 -> Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF2563EB)))
    3 -> Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFDB2777)))
    4 -> Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0D9488)))
    5 -> Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)))
    else -> Brush.linearGradient(listOf(scheme.primaryContainer, scheme.tertiaryContainer))
}

fun outgoingBubbleTextColor(gradientPreset: Int, scheme: ColorScheme): Color = when (gradientPreset) {
    2, 3, 4, 5 -> Color.White
    else -> scheme.onPrimaryContainer
}

fun chatWallpaperBrush(style: Int, scheme: ColorScheme): Brush = when (style) {
    0 -> Brush.verticalGradient(listOf(scheme.surface, scheme.surface))
    2 -> Brush.linearGradient(listOf(scheme.surface, scheme.primaryContainer.copy(alpha = 0.24f), scheme.tertiaryContainer.copy(alpha = 0.22f)))
    3 -> Brush.verticalGradient(listOf(scheme.surfaceContainerLowest, scheme.secondaryContainer.copy(alpha = 0.28f), scheme.surface))
    else -> Brush.verticalGradient(listOf(scheme.surface, scheme.surfaceContainerLow, scheme.primaryContainer.copy(alpha = 0.14f)))
}

@Composable
fun VoltMessengerTheme(
    config: AppThemeConfig = AppThemeConfig(),
    designStyle: UiDesignStyle = if (config.blurEnabled) UiDesignStyle.LIQUID_GLASS else UiDesignStyle.MATERIAL_YOU,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (config.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (config.accentPreset == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        presetColorScheme(config.accentPreset, darkTheme)
    }

    val typography = buildCustomTypography(config.fontFamilyPreset, config.fontScale)

    CompositionLocalProvider(
        LocalDesignStyle provides designStyle,
        LocalThemeConfig provides config
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

@Composable
fun AppSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    val cfg = LocalThemeConfig.current
    val style = LocalDesignStyle.current
    val isGlass = style == UiDesignStyle.LIQUID_GLASS && cfg.blurEnabled
    val alpha = if (isGlass) (0.86f - cfg.blurIntensity * 0.28f).coerceIn(0.50f, 0.88f) else 1f
    val border = if (isGlass) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    } else null

    Surface(
        modifier = modifier,
        shape = shape,
        color = color.copy(alpha = alpha),
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        border = border,
        content = content
    )
}
