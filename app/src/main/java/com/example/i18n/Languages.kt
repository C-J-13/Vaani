package com.example.i18n

data class LanguageInfo(
    val code: String,
    val nativeName: String,
    val isRtl: Boolean = false,
    val isMoreLanguage: Boolean = false
)

val MAIN_LANGUAGES = listOf(
    LanguageInfo("hi-IN", "हिन्दी"),
    LanguageInfo("mr-IN", "मराठी"),
    LanguageInfo("bn-IN", "বাংলা"),
    LanguageInfo("ta-IN", "தமிழ்"),
    LanguageInfo("te-IN", "తెలుగు"),
    LanguageInfo("kn-IN", "ಕನ್ನಡ"),
    LanguageInfo("ml-IN", "മലയാളം"),
    LanguageInfo("gu-IN", "ગુજરાતી"),
    LanguageInfo("pa-IN", "ਪੰਜਾਬੀ"),
    LanguageInfo("or-IN", "ଓଡ଼ିଆ"),
    LanguageInfo("as-IN", "অসমীয়া"),
    LanguageInfo("ur-IN", "اردو", isRtl = true),
    LanguageInfo("en-IN", "English")
)

val MORE_LANGUAGES = listOf(
    LanguageInfo("ne-IN", "नेपाली", isMoreLanguage = true),
    LanguageInfo("kok-IN", "कोंकणी", isMoreLanguage = true),
    LanguageInfo("mai-IN", "मैथिली", isMoreLanguage = true),
    LanguageInfo("sa-IN", "संस्कृत", isMoreLanguage = true),
    LanguageInfo("sd-IN", "सिन्धी", isMoreLanguage = true),
    LanguageInfo("ks-IN", "कश्मीरी", isMoreLanguage = true),
    LanguageInfo("doi-IN", "डोगरी", isMoreLanguage = true),
    LanguageInfo("brx-IN", "बोड़ो", isMoreLanguage = true),
    LanguageInfo("sat-IN", "संताली", isMoreLanguage = true),
    LanguageInfo("mni-IN", "মণিপুরী", isMoreLanguage = true)
)

val ALL_LANGUAGES = MAIN_LANGUAGES + MORE_LANGUAGES

fun findLanguage(code: String): LanguageInfo =
    ALL_LANGUAGES.firstOrNull { it.code == code } ?: MAIN_LANGUAGES.last()

fun isRtlLanguage(code: String): Boolean = findLanguage(code).isRtl
