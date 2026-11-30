package com.example.lib

import com.example.i18n.AppStrings

/**
 * Enforces hard safety boundaries:
 * Never display or speak a disease diagnosis, cause claim, medicine name, or dose.
 */
object SafetyFilter {
    private val prohibitedTerms = listOf(
        // Disease / diagnosis terms
        "preeclampsia", "pre-eclampsia", "eclampsia", "hypertension", "gestational diabetes",
        "malaria", "dengue", "typhoid", "pneumonia", "sepsis", "meningitis", "jaundice",
        "anemia", "anaemia", "cholera", "asthma", "bronchitis", "hepatitis", "covid",
        "corona", "cancer", "tumor", "tumour", "epilepsy", "appendicitis", "infection",
        "diagnosed", "diagnosis", "diagnose", "prognosis",
        // Medicine / dosing terms
        "paracetamol", "acetaminophen", "ibuprofen", "aspirin", "amoxicillin", "azithromycin",
        "antibiotic", "antibiotics", "metformin", "insulin", "nifedipine", "labetalol",
        "magnesium sulfate", "magnesium sulphate", "oxytocin", "rifampicin", "isoniazid",
        "pyrazinamide", "ethambutol", "tablet", "tablets", "capsule", "capsules",
        "syrup", "injection", "injections", "dosage", "prescribe", "prescription",
        "take 1", "take 2", "twice daily", "thrice daily", "bd ", "tds ", "od ",
        "mg ", "ml "
    )

    private val doseRegex = Regex("""\b\d+\s*(mg|mcg|ml|iu)\b""", RegexOption.IGNORE_CASE)

    fun containsProhibitedTerm(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase()
        if (doseRegex.containsMatchIn(lower)) return true
        return prohibitedTerms.any { term ->
            val escaped = Regex.escape(term.trim())
            Regex("""\b$escaped\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        }
    }

    fun sanitizeFreeText(text: String, fallback: String): String {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return fallback
        return if (containsProhibitedTerm(cleaned)) fallback else cleaned
    }

    fun sanitizeAppStrings(candidate: AppStrings, fallback: AppStrings): AppStrings {
        fun clean(value: String, fb: String): String =
            if (value.isBlank() || containsProhibitedTerm(value)) fb else value

        return candidate.copy(
            warnPregnancyCombined = clean(candidate.warnPregnancyCombined, fallback.warnPregnancyCombined),
            warnPregnancyHighBp = clean(candidate.warnPregnancyHighBp, fallback.warnPregnancyHighBp),
            warnPregnancySwellingFaceHands = clean(candidate.warnPregnancySwellingFaceHands, fallback.warnPregnancySwellingFaceHands),
            warnPregnancySevereHeadache = clean(candidate.warnPregnancySevereHeadache, fallback.warnPregnancySevereHeadache),
            warnPregnancyBlurredVision = clean(candidate.warnPregnancyBlurredVision, fallback.warnPregnancyBlurredVision),
            warnPregnancyBleeding = clean(candidate.warnPregnancyBleeding, fallback.warnPregnancyBleeding),
            warnPregnancyReducedMovement = clean(candidate.warnPregnancyReducedMovement, fallback.warnPregnancyReducedMovement),
            warnNewbornFever = clean(candidate.warnNewbornFever, fallback.warnNewbornFever),
            warnNewbornNotFeeding = clean(candidate.warnNewbornNotFeeding, fallback.warnNewbornNotFeeding),
            warnNewbornFastBreathing = clean(candidate.warnNewbornFastBreathing, fallback.warnNewbornFastBreathing),
            warnNewbornYellowSkin = clean(candidate.warnNewbornYellowSkin, fallback.warnNewbornYellowSkin),
            warnChildMissedVaccination = clean(candidate.warnChildMissedVaccination, fallback.warnChildMissedVaccination),
            warnChildFeverOver3Days = clean(candidate.warnChildFeverOver3Days, fallback.warnChildFeverOver3Days),
            warnChildDiarrhoeaSevere = clean(candidate.warnChildDiarrhoeaSevere, fallback.warnChildDiarrhoeaSevere),
            warnTbChronicMissedDoses = clean(candidate.warnTbChronicMissedDoses, fallback.warnTbChronicMissedDoses),
            warnTbChronicCoughBlood = clean(candidate.warnTbChronicCoughBlood, fallback.warnTbChronicCoughBlood)
        )
    }
}
