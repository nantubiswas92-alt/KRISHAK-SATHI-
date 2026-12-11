package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans)
)

val NotoSansBengaliFontFamily = FontFamily(
    Font(R.font.noto_sans_bengali)
)

val NotoSansDevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari)
)

fun buildLivingEarthTypography(primaryFont: FontFamily = PlusJakartaSansFontFamily, isIndic: Boolean = false): Typography {
    // Generous line heights prevent Bengali & Devanagari vowel/ascender clipping across all devices
    val extraLineBoost = if (isIndic) 3 else 0
    return Typography(
        displayLarge = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = (40 + extraLineBoost).sp,
            letterSpacing = (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = (36 + extraLineBoost).sp,
            letterSpacing = (-0.25).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = (30 + extraLineBoost).sp,
            letterSpacing = (-0.2).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = (28 + extraLineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = (24 + extraLineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = (22 + extraLineBoost).sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = (20 + extraLineBoost).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = (22 + extraLineBoost).sp,
            letterSpacing = 0.15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = (20 + extraLineBoost).sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = (17 + extraLineBoost).sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = (20 + extraLineBoost).sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = (16 + extraLineBoost).sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = primaryFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = (15 + extraLineBoost).sp,
            letterSpacing = 0.35.sp
        )
    )
}

val Typography = buildLivingEarthTypography(PlusJakartaSansFontFamily, isIndic = false)
val BengaliTypography = buildLivingEarthTypography(NotoSansBengaliFontFamily, isIndic = true)
val HindiTypography = buildLivingEarthTypography(NotoSansDevanagariFontFamily, isIndic = true)

fun typographyForLanguage(language: AppLanguage): Typography = when (language) {
    AppLanguage.BENGALI -> BengaliTypography
    AppLanguage.HINDI -> HindiTypography
    AppLanguage.ENGLISH -> Typography
}
