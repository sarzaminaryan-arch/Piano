package com.mohamadrezalak.pianolaxpartem.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.mohamadrezalak.pianolaxpartem.R

/** فونت فارسی وزیرمتن (مجوز OFL) که داخل خود اپ است و به اینترنت نیاز ندارد. */
val VazirFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val baseTypography = Typography()

val AppTypography = Typography(
    displayLarge = baseTypography.displayLarge.copy(fontFamily = VazirFontFamily),
    displayMedium = baseTypography.displayMedium.copy(fontFamily = VazirFontFamily),
    displaySmall = baseTypography.displaySmall.copy(fontFamily = VazirFontFamily),
    headlineLarge = baseTypography.headlineLarge.copy(fontFamily = VazirFontFamily),
    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = VazirFontFamily),
    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = VazirFontFamily),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = VazirFontFamily),
    titleMedium = baseTypography.titleMedium.copy(fontFamily = VazirFontFamily),
    titleSmall = baseTypography.titleSmall.copy(fontFamily = VazirFontFamily),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = VazirFontFamily),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = VazirFontFamily),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = VazirFontFamily),
    labelLarge = baseTypography.labelLarge.copy(fontFamily = VazirFontFamily),
    labelMedium = baseTypography.labelMedium.copy(fontFamily = VazirFontFamily),
    labelSmall = baseTypography.labelSmall.copy(fontFamily = VazirFontFamily),
)
