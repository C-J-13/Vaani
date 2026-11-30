package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val NotoSansLatin = FontFamily(Font(R.font.noto_sans, FontWeight.Normal))
val NotoSansDevanagari = FontFamily(Font(R.font.noto_sans_devanagari, FontWeight.Normal))
val NotoSansBengali = FontFamily(Font(R.font.noto_sans_bengali, FontWeight.Normal))
val NotoSansTamil = FontFamily(Font(R.font.noto_sans_tamil, FontWeight.Normal))
val NotoSansTelugu = FontFamily(Font(R.font.noto_sans_telugu, FontWeight.Normal))
val NotoSansKannada = FontFamily(Font(R.font.noto_sans_kannada, FontWeight.Normal))
val NotoSansMalayalam = FontFamily(Font(R.font.noto_sans_malayalam, FontWeight.Normal))
val NotoSansGujarati = FontFamily(Font(R.font.noto_sans_gujarati, FontWeight.Normal))
val NotoSansGurmukhi = FontFamily(Font(R.font.noto_sans_gurmukhi, FontWeight.Normal))
val NotoSansOriya = FontFamily(Font(R.font.noto_sans_oriya, FontWeight.Normal))
val NotoNastaliqUrdu = FontFamily(Font(R.font.noto_nastaliq_urdu, FontWeight.Normal))

fun fontFamilyForLanguage(langCode: String): FontFamily = when (langCode) {
    "hi-IN", "mr-IN", "ne-IN", "kok-IN", "mai-IN", "sa-IN", "sd-IN", "doi-IN", "brx-IN", "sat-IN" ->
        NotoSansDevanagari
    "bn-IN", "as-IN", "mni-IN" -> NotoSansBengali
    "ta-IN" -> NotoSansTamil
    "te-IN" -> NotoSansTelugu
    "kn-IN" -> NotoSansKannada
    "ml-IN" -> NotoSansMalayalam
    "gu-IN" -> NotoSansGujarati
    "pa-IN" -> NotoSansGurmukhi
    "or-IN" -> NotoSansOriya
    "ur-IN", "ks-IN" -> NotoNastaliqUrdu
    else -> NotoSansLatin
}

// Base font 20sp+ across the app for high legibility in field conditions
fun typographyForLanguage(langCode: String): Typography {
    val family = fontFamilyForLanguage(langCode)
    val isNastaliq = langCode == "ur-IN" || langCode == "ks-IN"
    val lineBoost = if (isNastaliq) 1.35f else 1.25f

    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = (30 * lineBoost).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = (26 * lineBoost).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = (24 * lineBoost).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = (22 * lineBoost).sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 21.sp,
            lineHeight = (21 * lineBoost).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 20.sp,
            lineHeight = (20 * lineBoost).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = (18 * lineBoost).sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = (20 * lineBoost).sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = (16 * lineBoost).sp
        )
    )
}
