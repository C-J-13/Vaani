package com.example.i18n

// Safety-critical text. Must be reviewed by native speakers and a health professional before real use.

import com.example.model.PatientCategory
import com.example.model.SymptomKey
import com.example.model.WarningType

data class AppStrings(
    val languageCode: String,
    val appTitle: String,
    val chooseLanguageTitle: String,
    val moreLanguagesButton: String,
    val lessLanguagesButton: String,
    val translatingLanguage: String,
    val translationCheckBanner: String,
    val demoBanner: String,
    val dismissLabel: String,
    val greetingNamaste: String,
    val tapAndSpeak: String,
    val tapToStop: String,
    val listeningLabel: String,
    val processingAudio: String,
    val visitsRecordedTile: String,
    val followupsDueTile: String,
    val warningsTile: String,
    val calendarButton: String,
    val todaysVisitsButton: String,
    val languageButton: String,
    val typeInsteadLink: String,
    val typeHereHint: String,
    val sendTextButton: String,
    val backLabel: String,
    val doneReferredButton: String,
    val pleaseReferHealthCentre: String,
    val isThisCorrectQuestion: String,
    val yesButton: String,
    val noButton: String,
    val retryButton: String,
    val nextButton: String,
    val stopButton: String,
    val readAloudButton: String,
    val editLabel: String,
    val replayAudioLabel: String,
    val savedSpoken: String,
    val poorAudioMessage: String,
    val offlineErrorMessage: String,
    val micPermissionTitle: String,
    val micPermissionBody: String,
    val allowMicButton: String,
    val micDeniedTitle: String,
    val micDeniedBody: String,
    val whichPatientQuestion: String,
    val newPatientOption: String,
    val heardItemTemplate: String, // e.g. "I heard {item}. Is that right?"
    val sayCorrectValuePrompt: String,
    val transcriptLabel: String,
    val nameLabel: String,
    val ageLabel: String,
    val monthsLabel: String,
    val bpLabel: String,
    val weightLabel: String,
    val tempLabel: String,
    val visitDateLabel: String,
    val followupLabel: String,
    val todayLabel: String,
    val tomorrowLabel: String,
    val recordedVisitsSection: String,
    val pendingFollowupsSection: String,
    val pastRecordsReadOnlyNote: String,
    val futureFollowupsOnlyNote: String,
    val activeWarningsSection: String,
    val visitHistorySection: String,
    val noVisitsMessage: String,
    val noFollowupsMessage: String,
    val allClearMessage: String,
    val recordForPatientButton: String,
    val yearsShort: String,
    val otherSymptomPrefix: String,
    // Categories
    val catPregnancy: String,
    val catNewborn: String,
    val catChild: String,
    val catTb: String,
    val catBpDiabetes: String,
    val catOther: String,
    // Symptoms
    val symSwellingFeet: String,
    val symSwellingFaceHands: String,
    val symHeadacheSevere: String,
    val symHeadache: String,
    val symBlurredVision: String,
    val symBleeding: String,
    val symReducedBabyMovement: String,
    val symFever: String,
    val symNotFeeding: String,
    val symFastBreathing: String,
    val symYellowSkin: String,
    val symMissedVaccination: String,
    val symFeverOver3Days: String,
    val symDiarrhoeaSevere: String,
    val symMissedMedicineDoses: String,
    val symCoughWithBlood: String,
    val symCough: String,
    val symVomiting: String,
    val symAbdominalPain: String,
    val symWeakness: String,
    // Warnings (exact safety templates)
    val warnPregnancyCombined: String,
    val warnPregnancyHighBp: String,
    val warnPregnancySwellingFaceHands: String,
    val warnPregnancySevereHeadache: String,
    val warnPregnancyBlurredVision: String,
    val warnPregnancyBleeding: String,
    val warnPregnancyReducedMovement: String,
    val warnNewbornFever: String,
    val warnNewbornNotFeeding: String,
    val warnNewbornFastBreathing: String,
    val warnNewbornYellowSkin: String,
    val warnChildMissedVaccination: String,
    val warnChildFeverOver3Days: String,
    val warnChildDiarrhoeaSevere: String,
    val warnTbChronicMissedDoses: String,
    val warnTbChronicCoughBlood: String,
    // Calendar months (12) and weekdays (7, Mon..Sun)
    val months: List<String>,
    val weekdaysShort: List<String>
) {
    fun categoryLabel(category: PatientCategory): String = when (category) {
        PatientCategory.PREGNANCY -> catPregnancy
        PatientCategory.NEWBORN -> catNewborn
        PatientCategory.CHILD -> catChild
        PatientCategory.TB -> catTb
        PatientCategory.BP_DIABETES -> catBpDiabetes
        PatientCategory.OTHER -> catOther
    }

    fun symptomLabel(key: SymptomKey): String = when (key) {
        SymptomKey.SWELLING_FEET -> symSwellingFeet
        SymptomKey.SWELLING_FACE_HANDS -> symSwellingFaceHands
        SymptomKey.HEADACHE_SEVERE -> symHeadacheSevere
        SymptomKey.HEADACHE -> symHeadache
        SymptomKey.BLURRED_VISION -> symBlurredVision
        SymptomKey.BLEEDING -> symBleeding
        SymptomKey.REDUCED_BABY_MOVEMENT -> symReducedBabyMovement
        SymptomKey.FEVER -> symFever
        SymptomKey.NOT_FEEDING -> symNotFeeding
        SymptomKey.FAST_BREATHING -> symFastBreathing
        SymptomKey.YELLOW_SKIN -> symYellowSkin
        SymptomKey.MISSED_VACCINATION -> symMissedVaccination
        SymptomKey.FEVER_OVER_3_DAYS -> symFeverOver3Days
        SymptomKey.DIARRHOEA_SEVERE -> symDiarrhoeaSevere
        SymptomKey.MISSED_MEDICINE_DOSES -> symMissedMedicineDoses
        SymptomKey.COUGH_WITH_BLOOD -> symCoughWithBlood
        SymptomKey.COUGH -> symCough
        SymptomKey.VOMITING -> symVomiting
        SymptomKey.ABDOMINAL_PAIN -> symAbdominalPain
        SymptomKey.WEAKNESS -> symWeakness
    }

    fun warningText(type: WarningType): String = when (type) {
        WarningType.PREGNANCY_COMBINED_BP_SWELLING_HEADACHE -> warnPregnancyCombined
        WarningType.PREGNANCY_HIGH_BP -> warnPregnancyHighBp
        WarningType.PREGNANCY_SWELLING_FACE_HANDS -> warnPregnancySwellingFaceHands
        WarningType.PREGNANCY_SEVERE_HEADACHE -> warnPregnancySevereHeadache
        WarningType.PREGNANCY_BLURRED_VISION -> warnPregnancyBlurredVision
        WarningType.PREGNANCY_BLEEDING -> warnPregnancyBleeding
        WarningType.PREGNANCY_REDUCED_MOVEMENT -> warnPregnancyReducedMovement
        WarningType.NEWBORN_FEVER -> warnNewbornFever
        WarningType.NEWBORN_NOT_FEEDING -> warnNewbornNotFeeding
        WarningType.NEWBORN_FAST_BREATHING -> warnNewbornFastBreathing
        WarningType.NEWBORN_YELLOW_SKIN -> warnNewbornYellowSkin
        WarningType.CHILD_MISSED_VACCINATION -> warnChildMissedVaccination
        WarningType.CHILD_FEVER_OVER_3_DAYS -> warnChildFeverOver3Days
        WarningType.CHILD_DIARRHOEA_SEVERE -> warnChildDiarrhoeaSevere
        WarningType.TB_CHRONIC_MISSED_DOSES -> warnTbChronicMissedDoses
        WarningType.TB_CHRONIC_COUGH_BLOOD -> warnTbChronicCoughBlood
    }
}
