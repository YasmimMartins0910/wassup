
package com.example.wassup.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.wassup.R

val ComfortaaFontFamily = FontFamily(
    Font(
        R.font.comfortaa_regular,
        FontWeight.Normal
    ),
    Font(
        R.font.comfortaa_medium,
        FontWeight.Medium
    ),
    Font(
        R.font.comfortaa_semibold,
        FontWeight.SemiBold
    ),
    Font(
        R.font.comfortaa_bold,
        FontWeight.Bold
    )
)

private val defaultTypography = Typography()

val Typography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(
        fontFamily = ComfortaaFontFamily
    ),
    displayMedium = defaultTypography.displayMedium.copy(
        fontFamily = ComfortaaFontFamily
    ),
    displaySmall = defaultTypography.displaySmall.copy(
        fontFamily = ComfortaaFontFamily
    ),
    headlineLarge = defaultTypography.headlineLarge.copy(
        fontFamily = ComfortaaFontFamily
    ),
    headlineMedium = defaultTypography.headlineMedium.copy(
        fontFamily = ComfortaaFontFamily
    ),
    headlineSmall = defaultTypography.headlineSmall.copy(
        fontFamily = ComfortaaFontFamily
    ),
    titleLarge = defaultTypography.titleLarge.copy(
        fontFamily = ComfortaaFontFamily
    ),
    titleMedium = defaultTypography.titleMedium.copy(
        fontFamily = ComfortaaFontFamily
    ),
    titleSmall = defaultTypography.titleSmall.copy(
        fontFamily = ComfortaaFontFamily
    ),
    bodyLarge = defaultTypography.bodyLarge.copy(
        fontFamily = ComfortaaFontFamily
    ),
    bodyMedium = defaultTypography.bodyMedium.copy(
        fontFamily = ComfortaaFontFamily
    ),
    bodySmall = defaultTypography.bodySmall.copy(
        fontFamily = ComfortaaFontFamily
    ),
    labelLarge = defaultTypography.labelLarge.copy(
        fontFamily = ComfortaaFontFamily
    ),
    labelMedium = defaultTypography.labelMedium.copy(
        fontFamily = ComfortaaFontFamily
    ),
    labelSmall = defaultTypography.labelSmall.copy(
        fontFamily = ComfortaaFontFamily
    )
)
