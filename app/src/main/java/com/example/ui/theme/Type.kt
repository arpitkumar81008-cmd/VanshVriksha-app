package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.TextScalePreference

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val HindFamily = FontFamily(
    Font(R.font.hind, FontWeight.Normal),
    Font(R.font.hind, FontWeight.Medium),
    Font(R.font.hind, FontWeight.SemiBold),
    Font(R.font.hind, FontWeight.Bold)
)

val TiroDevanagariFamily = FontFamily(
    Font(R.font.tiro_devanagari_hindi, FontWeight.Normal),
    Font(R.font.tiro_devanagari_hindi, FontWeight.Bold)
)

fun buildVanshTypography(
    lang: AppLanguage,
    scale: TextScalePreference
): Typography {
    val mult = when (scale) {
        TextScalePreference.DEFAULT -> 1.0f
        TextScalePreference.LARGE -> 1.1f
        TextScalePreference.XLARGE -> 1.2f
    }
    val isHi = lang == AppLanguage.HI
    val displayFont = if (isHi) TiroDevanagariFamily else PlusJakartaSansFamily
    val bodyFont = if (isHi) HindFamily else PlusJakartaSansFamily
    val lhFactor = if (isHi) 1.38f else 1.26f
    val trackTight = if (isHi) 0.sp else (-0.3).sp
    val trackNormal = 0.sp

    fun spScaled(base: Float) = (base * mult).sp
    fun lhScaled(base: Float) = (base * mult * lhFactor).sp

    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = spScaled(28f),
            lineHeight = lhScaled(28f),
            letterSpacing = trackTight
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = spScaled(24f),
            lineHeight = lhScaled(24f),
            letterSpacing = trackTight
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(20f),
            lineHeight = lhScaled(20f),
            letterSpacing = trackTight
        ),
        titleLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = spScaled(18f),
            lineHeight = lhScaled(18f),
            letterSpacing = trackTight
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(16f),
            lineHeight = lhScaled(16f),
            letterSpacing = trackNormal
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(14f),
            lineHeight = lhScaled(14f),
            letterSpacing = trackNormal
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(15f),
            lineHeight = lhScaled(15f),
            letterSpacing = trackNormal
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(14f),
            lineHeight = lhScaled(14f),
            letterSpacing = trackNormal
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(12f),
            lineHeight = lhScaled(12f),
            letterSpacing = trackNormal
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(14f),
            lineHeight = lhScaled(14f),
            letterSpacing = trackNormal
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(12f),
            lineHeight = lhScaled(12f),
            letterSpacing = if (isHi) 0.sp else 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = spScaled(10f),
            lineHeight = lhScaled(10f),
            letterSpacing = if (isHi) 0.sp else 0.3.sp
        )
    )
}
