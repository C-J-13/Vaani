package com.example.model

import java.time.LocalDate
import java.time.LocalTime

enum class PatientCategory(val apiKey: String) {
    PREGNANCY("pregnancy"),
    NEWBORN("newborn"),
    CHILD("child"),
    TB("tb"),
    BP_DIABETES("bp_diabetes"),
    OTHER("other");

    companion object {
        fun fromApi(value: String?): PatientCategory? =
            entries.firstOrNull { it.apiKey.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class SymptomKey(val apiKey: String) {
    SWELLING_FEET("swelling_feet"),
    SWELLING_FACE_HANDS("swelling_face_hands"),
    HEADACHE_SEVERE("headache_severe"),
    HEADACHE("headache"),
    BLURRED_VISION("blurred_vision"),
    BLEEDING("bleeding"),
    REDUCED_BABY_MOVEMENT("reduced_baby_movement"),
    FEVER("fever"),
    NOT_FEEDING("not_feeding"),
    FAST_BREATHING("fast_breathing"),
    YELLOW_SKIN("yellow_skin"),
    MISSED_VACCINATION("missed_vaccination"),
    FEVER_OVER_3_DAYS("fever_over_3_days"),
    DIARRHOEA_SEVERE("diarrhoea_severe"),
    MISSED_MEDICINE_DOSES("missed_medicine_doses"),
    COUGH_WITH_BLOOD("cough_with_blood"),
    COUGH("cough"),
    VOMITING("vomiting"),
    ABDOMINAL_PAIN("abdominal_pain"),
    WEAKNESS("weakness");

    companion object {
        fun fromApi(value: String): SymptomKey? =
            entries.firstOrNull { it.apiKey.equals(value.trim(), ignoreCase = true) }
    }
}

data class SymptomEntry(
    val key: SymptomKey? = null,
    val otherText: String? = null
) {
    companion object {
        fun fromApiList(raw: List<String>): List<SymptomEntry> {
            return raw.mapNotNull { item ->
                val trimmed = item.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val known = SymptomKey.fromApi(trimmed)
                if (known != null) {
                    SymptomEntry(key = known)
                } else if (trimmed.startsWith("other_text:", ignoreCase = true)) {
                    val text = trimmed.substringAfter(":").trim()
                    if (text.isNotEmpty()) SymptomEntry(otherText = text) else null
                } else {
                    SymptomEntry(otherText = trimmed)
                }
            }.distinct()
        }
    }
}

data class Readings(
    val bpSystolic: Int? = null,
    val bpDiastolic: Int? = null,
    val weightKg: Double? = null,
    val temperatureC: Double? = null
) {
    fun hasAny(): Boolean =
        bpSystolic != null || bpDiastolic != null || weightKg != null || temperatureC != null
}

data class Patient(
    val id: String,
    val name: String,
    val age: Int?,
    val ageDisplayOverride: String? = null, // e.g. "12 days" for newborns
    val category: PatientCategory,
    val pregnancyMonths: Int? = null
)

data class VisitRecord(
    val id: String,
    val patientId: String,
    val visitDate: LocalDate,
    val visitTime: LocalTime,
    val category: PatientCategory,
    val pregnancyMonths: Int? = null,
    val symptoms: List<SymptomEntry> = emptyList(),
    val readings: Readings = Readings(),
    val followupDate: LocalDate? = null,
    val transcript: String = ""
)

enum class WarningType {
    PREGNANCY_COMBINED_BP_SWELLING_HEADACHE,
    PREGNANCY_HIGH_BP,
    PREGNANCY_SWELLING_FACE_HANDS,
    PREGNANCY_SEVERE_HEADACHE,
    PREGNANCY_BLURRED_VISION,
    PREGNANCY_BLEEDING,
    PREGNANCY_REDUCED_MOVEMENT,
    NEWBORN_FEVER,
    NEWBORN_NOT_FEEDING,
    NEWBORN_FAST_BREATHING,
    NEWBORN_YELLOW_SKIN,
    CHILD_MISSED_VACCINATION,
    CHILD_FEVER_OVER_3_DAYS,
    CHILD_DIARRHOEA_SEVERE,
    TB_CHRONIC_MISSED_DOSES,
    TB_CHRONIC_COUGH_BLOOD
}

data class ActiveWarning(
    val id: String,
    val visitId: String,
    val patientId: String,
    val patientName: String,
    val category: PatientCategory,
    val warningType: WarningType,
    val date: LocalDate,
    val resolved: Boolean = false
)

enum class VoiceIntent {
    RECORD_VISIT,
    CORRECTION,
    CONFIRM_YES,
    CONFIRM_NO,
    QUERY_SCHEDULE,
    QUERY_PATIENT,
    NEXT_ITEM,
    STOP_READING,
    UNCLEAR;

    companion object {
        fun fromApi(value: String?): VoiceIntent = when (value?.trim()?.lowercase()) {
            "record_visit" -> RECORD_VISIT
            "correction" -> CORRECTION
            "confirm_yes" -> CONFIRM_YES
            "confirm_no" -> CONFIRM_NO
            "query_schedule" -> QUERY_SCHEDULE
            "query_patient" -> QUERY_PATIENT
            "next" -> NEXT_ITEM
            "stop" -> STOP_READING
            else -> UNCLEAR
        }
    }
}

enum class AudioQuality {
    GOOD, POOR, EMPTY;

    companion object {
        fun fromApi(value: String?): AudioQuality = when (value?.trim()?.lowercase()) {
            "good" -> GOOD
            "poor" -> POOR
            else -> EMPTY
        }
    }
}

data class VoiceQuery(
    val type: String, // "date" | "patient"
    val date: LocalDate? = null,
    val patientName: String? = null
)

data class VoiceExtractionResult(
    val transcript: String,
    val detectedLanguages: List<String>,
    val intent: VoiceIntent,
    val patientName: String?,
    val age: Int?,
    val category: PatientCategory?,
    val pregnancyMonths: Int?,
    val symptoms: List<SymptomEntry>,
    val readings: Readings,
    val visitDate: LocalDate,
    val followupDate: LocalDate?,
    val query: VoiceQuery?,
    val uncertainFields: List<String>,
    val audioQuality: AudioQuality
)

data class PendingVisitDraft(
    val editingVisitId: String? = null,
    val matchedPatientId: String? = null,
    val patientName: String?,
    val age: Int?,
    val category: PatientCategory?,
    val pregnancyMonths: Int?,
    val symptoms: List<SymptomEntry>,
    val readings: Readings,
    val visitDate: LocalDate,
    val followupDate: LocalDate?,
    val transcript: String,
    val uncertainFields: List<String> = emptyList()
)
