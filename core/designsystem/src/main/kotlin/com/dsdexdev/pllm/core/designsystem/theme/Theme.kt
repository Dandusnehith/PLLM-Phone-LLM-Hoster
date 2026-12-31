package com.dsdexdev.pllm.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.isNightColorScheme
import androidx.compose.ui.unit.dp
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors

/**
 * PLLM Theme Configuration
 * Dark mode default with sophisticated purple accent system.
 */

// Dark Color Scheme (Default)
private val DarkColorScheme = darkColorScheme(
    primary = Purple500,
    onPrimary = TextOnPurple,
    primaryContainer = Purple900,
    onPrimaryContainer = Purple100,
    secondary = Purple400,
    onSecondary = TextOnPurple,
    secondaryContainer = Purple800,
    onSecondaryContainer = Purple200,
    tertiary = Color(0xFF06B6D4), // Cyan accent
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF164E63),
    onTertiaryContainer = Color(0xFF67E8F9),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedDark,
    onErrorContainer = Color(0xFFFECACA),
    background = SurfaceBlack,
    onBackground = TextPrimary,
    surface = SurfaceCharcoal,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    outlineVariant = SurfaceBorderFocus,
    shadow = ShadowColor,
    scrim = ShadowColor,
    inverseSurface = LightSurfaceWhite,
    inverseOnSurface = LightTextPrimary,
    inversePrimary = Purple600
)

// Light Color Scheme
private val LightColorScheme = lightColorScheme(
    primary = Purple600,
    onPrimary = Color.White,
    primaryContainer = Purple100,
    onPrimaryContainer = Purple900,
    secondary = Purple500,
    onSecondary = Color.White,
    secondaryContainer = Purple200,
    onSecondaryContainer = Purple900,
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF164E63),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFFFECACA),
    onErrorContainer = ErrorRedDark,
    background = LightSurfaceWhite,
    onBackground = LightTextPrimary,
    surface = LightSurfaceGray50,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceGray100,
    onSurfaceVariant = LightTextSecondary,
    outline = LightSurfaceGray300,
    outlineVariant = LightSurfaceGray200,
    shadow = ShadowColor,
    scrim = ShadowColor,
    inverseSurface = SurfaceCharcoal,
    inverseOnSurface = TextPrimary,
    inversePrimary = Purple400
)

/**
 * Main PLLM Theme Composable
 */
@Composable
fun PLLMTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = PLLMTypography
    val shapes = PLLMShapes

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
        content = content
    )
}

/**
 * PLLM Typography
 */
val PLLMTypography = androidx.compose.material3.Typography(
    displayLarge = DisplayLarge,
    displayMedium = DisplayMedium,
    displaySmall = DisplaySmall,
    headlineLarge = HeadlineLarge,
    headlineMedium = HeadlineMedium,
    headlineSmall = HeadlineSmall,
    titleLarge = TitleLarge,
    titleMedium = TitleMedium,
    titleSmall = TitleSmall,
    bodyLarge = BodyLarge,
    bodyMedium = BodyMedium,
    bodySmall = BodySmall,
    labelLarge = LabelLarge,
    labelMedium = LabelMedium,
    labelSmall = LabelSmall
)

/**
 * PLLM Shapes
 */
val PLLMShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
)

/**
 * Extensions for easy access to PLLM-specific colors
 */
@Composable
fun pllmColors(): PLLMColors {
    val colors = MaterialTheme.colorScheme
    val isDark = MaterialTheme.colorScheme.background == DarkColorScheme.background
    return PLLMColors(colors, isDark)
}

data class PLLMColors(
    private val scheme: androidx.compose.material3.ColorScheme,
    val isDark: Boolean
) {
    // Surface colors
    val surfaceBlack: Color = if (isDark) SurfaceBlack else LightSurfaceWhite
    val surfaceCharcoal: Color = if (isDark) SurfaceCharcoal else LightSurfaceGray50
    val surfaceElevated: Color = if (isDark) SurfaceElevated else LightSurfaceGray100
    val surfaceOverlay: Color = if (isDark) SurfaceOverlay else LightSurfaceGray100
    val surfaceCard: Color = if (isDark) SurfaceCard else LightSurfaceWhite
    val surfaceCardHover: Color = if (isDark) SurfaceCardHover else LightSurfaceGray50
    val surfaceBorder: Color = if (isDark) SurfaceBorder else LightSurfaceGray300
    val surfaceBorderFocus: Color = if (isDark) SurfaceBorderFocus else LightSurfaceGray300

    // Text colors
    val textPrimary: Color = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary: Color = if (isDark) TextSecondary else LightTextSecondary
    val textTertiary: Color = if (isDark) TextTertiary else LightTextTertiary
    val textDisabled: Color = if (isDark) TextDisabled else LightTextDisabled

    // Brand colors
    val purple500: Color = Purple500
    val purple400: Color = Purple400
    val purple600: Color = Purple600
    val purple700: Color = Purple700

    // Status colors
    val success: Color = SuccessGreen
    val warning: Color = WarningOrange
    val error: Color = ErrorRed
    val info: Color = InfoBlue

    // Glass effects
    val glassBackground: Color = GlassBackground
    val glassBorder: Color = GlassBorder
    val glassHighlight: Color = GlassHighlight

    // Scheme colors
    val primary: Color = scheme.primary
    val onPrimary: Color = scheme.onPrimary
    val surface: Color = scheme.surface
    val onSurface: Color = scheme.onSurface
    val outline: Color = scheme.outline
}

/**
 * Helper for applying PLLM card styling
 */
@Composable
fun PLLMCard(
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = pllmColors()
    val shape = MaterialTheme.shapes.medium

    androidx.compose.material3.Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .let { if (onClick != null) it.combinedClickable(onClick = onClick) else it },
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (elevated) colors.surfaceElevated else colors.surfaceCard,
            contentColor = colors.textPrimary
        ),
        shape = shape,
        border = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.dp,
            color = colors.surfaceBorder
        ),
        elevation = if (elevated) androidx.compose.material3.CardDefaults.cardElevation(
            defaultElevation = 4.dp
        ) else androidx.compose.material3.CardDefaults.cardElevation(
            defaultElevation = 0.dp
        ),
        content = content
    )
}

/**
 * Helper for PLLM button styling
 */
@Composable
fun PLLMButton(
    onClick: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    enabled: Boolean = true,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    content: @Composable () -> Unit
) {
    val colors = pllmColors()

    val (containerColor, contentColor) = when (variant) {
        ButtonVariant.PRIMARY -> colors.primary to colors.onPrimary
        ButtonVariant.SECONDARY -> colors.surfaceElevated to colors.textPrimary
        ButtonVariant.OUTLINE -> androidx.compose.ui.graphics.Color.Transparent to colors.primary
        ButtonVariant.GHOST -> androidx.compose.ui.graphics.Color.Transparent to colors.textPrimary
        ButtonVariant.DESTRUCTIVE -> colors.error to Color.White
    }

    val border = when (variant) {
        ButtonVariant.OUTLINE -> androidx.compose.ui.graphics.drawscope.Stroke(1.dp, colors.primary)
        else -> null
    }

    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = colors.surfaceBorder,
            disabledContentColor = colors.textDisabled
        ),
        shape = MaterialTheme.shapes.small,
        border = border,
        content = content
    )
}

enum class ButtonVariant {
    PRIMARY, SECONDARY, OUTLINE, GHOST, DESTRUCTIVE
}

/**
 * Helper for PLLM text field styling
 */
@Composable
fun PLLMTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: androidx.compose.ui.text.input.KeyboardOptions = androidx.compose.ui.text.input.KeyboardOptions.Default,
    keyboardActions: androidx.compose.ui.text.input.KeyboardActions = androidx.compose.ui.text.input.KeyboardActions.Default,
    singleLine: Boolean = true,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None
) {
    val colors = pllmColors()

    androidx.compose.material3.TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { label?.let { androidx.compose.material3.Text(it, style = MaterialTheme.typography.labelSmall) } },
        placeholder = { placeholder?.let { androidx.compose.material3.Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.textTertiary) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
            containerColor = colors.surfaceCard,
            focusedContainerColor = colors.surfaceElevated,
            unfocusedContainerColor = colors.surfaceCard,
            disabledContainerColor = colors.surfaceBorder,
            labelColor = colors.textSecondary,
            placeholderColor = colors.textTertiary,
            textColor = colors.textPrimary,
            leadingIconColor = colors.textSecondary,
            trailingIconColor = colors.textSecondary,
            focusedLabelColor = colors.primary,
            cursorColor = colors.primary,
            focusedIndicatorColor = colors.primary,
            unfocusedIndicatorColor = colors.surfaceBorder,
            disabledIndicatorColor = colors.surfaceBorder,
            errorIndicatorColor = colors.error,
            errorContainerColor = colors.error.copy(alpha = 0.1f),
            errorTextColor = colors.error
        ),
        shape = MaterialTheme.shapes.small
    )
}