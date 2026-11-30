package com.example.i18n

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Safety-critical text. Must be reviewed by native speakers and a health professional before real use.

object StringsRegistry {
    private val staticMap: Map<String, AppStrings> = mapOf(
        "en-IN" to stringsEnIn,
        "hi-IN" to stringsHiIn,
        "mr-IN" to stringsMrIn,
        "bn-IN" to stringsBnIn,
        "ta-IN" to stringsTaIn,
        "te-IN" to stringsTeIn,
        "kn-IN" to stringsKnIn,
        "ml-IN" to stringsMlIn,
        "gu-IN" to stringsGuIn,
        "pa-IN" to stringsPaIn,
        "or-IN" to stringsOrIn,
        "as-IN" to stringsAsIn,
        "ur-IN" to stringsUrIn
    )

    private val dynamicCache = mutableMapOf<String, AppStrings>()

    fun getStrings(langCode: String): AppStrings {
        return staticMap[langCode] ?: dynamicCache[langCode] ?: stringsEnIn
    }

    fun hasCachedTranslation(langCode: String): Boolean =
        staticMap.containsKey(langCode) || dynamicCache.containsKey(langCode)

    fun cacheTranslation(langCode: String, translated: AppStrings) {
        dynamicCache[langCode] = translated
    }

    fun formatDateLocalized(date: LocalDate, strings: AppStrings): String {
        val monthName = strings.months.getOrElse(date.monthValue - 1) {
            date.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
        }
        val dayName = strings.weekdaysShort.getOrElse(date.dayOfWeek.value - 1) { "" }
        return "$dayName, ${date.dayOfMonth} $monthName ${date.year}"
    }

    fun formatMonthYear(year: Int, month: Int, strings: AppStrings): String {
        val monthName = strings.months.getOrElse(month - 1) { "" }
        return "$monthName $year"
    }
}
