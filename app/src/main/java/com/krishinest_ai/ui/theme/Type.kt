package com.krishinest_ai.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.krishinest_ai.R

val Georama = FontFamily(
    Font(R.font.georama_regular, FontWeight.Normal),
    Font(R.font.georama_medium, FontWeight.Medium),
    Font(R.font.georama_semibold, FontWeight.SemiBold),
    Font(R.font.georama_bold, FontWeight.Bold),
    Font(R.font.georama_extrabold, FontWeight.ExtraBold),
)

private val DefaultTypography = Typography()

val AppTypography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = DefaultTypography.displayMedium.copy(fontFamily = Georama),
    displaySmall = DefaultTypography.displaySmall.copy(fontFamily = Georama),
    headlineLarge = DefaultTypography.headlineLarge.copy(fontFamily = Georama),
    headlineMedium = DefaultTypography.headlineMedium.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineSmall = DefaultTypography.headlineSmall.copy(fontFamily = Georama),
    titleLarge = DefaultTypography.titleLarge.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = DefaultTypography.titleMedium.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = DefaultTypography.titleSmall.copy(fontFamily = Georama),
    bodyLarge = DefaultTypography.bodyLarge.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = DefaultTypography.bodyMedium.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = Georama),
    labelLarge = DefaultTypography.labelLarge.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = DefaultTypography.labelMedium.copy(
        fontFamily = Georama,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
    ),
    labelSmall = DefaultTypography.labelSmall.copy(fontFamily = Georama),
)
