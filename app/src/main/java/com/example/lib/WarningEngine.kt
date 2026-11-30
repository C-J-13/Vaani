package com.example.lib

import com.example.model.PatientCategory
import com.example.model.SymptomKey
import com.example.model.VisitRecord
import com.example.model.WarningType
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Deterministic, unit-testable warning rules engine.
 * AI extracts facts only; warning flags are evaluated exclusively by this pure Kotlin code.
 */
object WarningEngine {

    fun evaluateWarnings(
        record: VisitRecord,
        patientHistory: List<VisitRecord> = emptyList()
    ): List<WarningType> {
        val keys = record.symptoms.mapNotNull { it.key }.toSet()
        val warnings = mutableListOf<WarningType>()

        when (record.category) {
            PatientCategory.PREGNANCY -> {
                val highBp = (record.readings.bpSystolic != null && record.readings.bpSystolic >= 140) ||
                    (record.readings.bpDiastolic != null && record.readings.bpDiastolic >= 90)
                val hasSwelling = SymptomKey.SWELLING_FEET in keys || SymptomKey.SWELLING_FACE_HANDS in keys
                val hasAnyHeadache = SymptomKey.HEADACHE in keys || SymptomKey.HEADACHE_SEVERE in keys

                if (highBp && hasSwelling && hasAnyHeadache) {
                    warnings += WarningType.PREGNANCY_COMBINED_BP_SWELLING_HEADACHE
                } else {
                    if (highBp) {
                        warnings += WarningType.PREGNANCY_HIGH_BP
                    }
                    if (SymptomKey.SWELLING_FACE_HANDS in keys) {
                        warnings += WarningType.PREGNANCY_SWELLING_FACE_HANDS
                    }
                    if (SymptomKey.HEADACHE_SEVERE in keys) {
                        warnings += WarningType.PREGNANCY_SEVERE_HEADACHE
                    }
                }

                if (SymptomKey.BLURRED_VISION in keys) {
                    warnings += WarningType.PREGNANCY_BLURRED_VISION
                }
                if (SymptomKey.BLEEDING in keys) {
                    warnings += WarningType.PREGNANCY_BLEEDING
                }
                if (SymptomKey.REDUCED_BABY_MOVEMENT in keys) {
                    warnings += WarningType.PREGNANCY_REDUCED_MOVEMENT
                }
            }

            PatientCategory.NEWBORN -> {
                if (SymptomKey.FEVER in keys || SymptomKey.FEVER_OVER_3_DAYS in keys) {
                    warnings += WarningType.NEWBORN_FEVER
                }
                if (SymptomKey.NOT_FEEDING in keys) {
                    warnings += WarningType.NEWBORN_NOT_FEEDING
                }
                if (SymptomKey.FAST_BREATHING in keys) {
                    warnings += WarningType.NEWBORN_FAST_BREATHING
                }
                if (SymptomKey.YELLOW_SKIN in keys) {
                    warnings += WarningType.NEWBORN_YELLOW_SKIN
                }
            }

            PatientCategory.CHILD -> {
                if (SymptomKey.MISSED_VACCINATION in keys) {
                    warnings += WarningType.CHILD_MISSED_VACCINATION
                }
                val hasFeverNow = SymptomKey.FEVER in keys || SymptomKey.FEVER_OVER_3_DAYS in keys
                val historyFeverSpansOver3Days = hasFeverNow && patientHistory
                    .filter { it.id != record.id && it.patientId == record.patientId }
                    .any { past ->
                        val pastHadFever = past.symptoms.any {
                            it.key == SymptomKey.FEVER || it.key == SymptomKey.FEVER_OVER_3_DAYS
                        }
                        pastHadFever && abs(ChronoUnit.DAYS.between(past.visitDate, record.visitDate)) > 3
                    }
                if (SymptomKey.FEVER_OVER_3_DAYS in keys || historyFeverSpansOver3Days) {
                    warnings += WarningType.CHILD_FEVER_OVER_3_DAYS
                }
                if (SymptomKey.DIARRHOEA_SEVERE in keys) {
                    warnings += WarningType.CHILD_DIARRHOEA_SEVERE
                }
            }

            PatientCategory.TB, PatientCategory.BP_DIABETES -> {
                if (SymptomKey.MISSED_MEDICINE_DOSES in keys) {
                    warnings += WarningType.TB_CHRONIC_MISSED_DOSES
                }
                if (SymptomKey.COUGH_WITH_BLOOD in keys) {
                    warnings += WarningType.TB_CHRONIC_COUGH_BLOOD
                }
            }

            PatientCategory.OTHER -> Unit
        }

        return warnings.distinct()
    }
}
