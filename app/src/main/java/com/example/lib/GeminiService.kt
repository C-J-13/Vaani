package com.example.lib

import android.util.Log
import com.example.i18n.AppStrings
import com.example.i18n.stringsEnIn
import com.example.model.AudioQuality
import com.example.model.PatientCategory
import com.example.model.Readings
import com.example.model.SymptomEntry
import com.example.model.VoiceExtractionResult
import com.example.model.VoiceIntent
import com.example.model.VoiceQuery
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private const val TAG = "GeminiService"
private const val MODEL_FLASH = "gemini-3.8-flash"
private const val MODEL_TTS = "gemini-3.1-flash-tts-preview"

class GeminiService {

    private val extractionSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Verbatim transcript in original scripts, code-mixed as spoken"),
            "detected_languages" to Schema.array(Schema.string(), description = "Detected language codes or names"),
            "intent" to Schema.enumeration(
                values = listOf(
                    "record_visit",
                    "correction",
                    "confirm_yes",
                    "confirm_no",
                    "query_schedule",
                    "query_patient",
                    "next",
                    "stop",
                    "unclear"
                ),
                description = "Primary user intent"
            ),
            "patient_name" to Schema.string(description = "Transliterated patient name", nullable = true),
            "age" to Schema.integer(description = "Patient age in years if stated", nullable = true),
            "category" to Schema.enumeration(
                values = listOf("pregnancy", "newborn", "child", "tb", "bp_diabetes", "other"),
                description = "Patient care category"
            ),
            "pregnancy_months" to Schema.integer(description = "Months of pregnancy if stated", nullable = true),
            "symptoms" to Schema.array(
                Schema.string(),
                description = "Normalized symptom keys from the allowed enum or other_text:<short phrase>"
            ),
            "readings" to Schema.obj(
                properties = mapOf(
                    "bp_systolic" to Schema.integer(nullable = true),
                    "bp_diastolic" to Schema.integer(nullable = true),
                    "weight_kg" to Schema.double(nullable = true),
                    "temperature_c" to Schema.double(nullable = true)
                ),
                optionalProperties = listOf("bp_systolic", "bp_diastolic", "weight_kg", "temperature_c")
            ),
            "visit_date" to Schema.string(description = "ISO yyyy-MM-dd date, defaulting to today"),
            "followup_date" to Schema.string(description = "ISO yyyy-MM-dd date if a follow-up is mentioned", nullable = true),
            "query" to Schema.obj(
                properties = mapOf(
                    "type" to Schema.enumeration(listOf("date", "patient")),
                    "date" to Schema.string(nullable = true),
                    "patient_name" to Schema.string(nullable = true)
                ),
                optionalProperties = listOf("date", "patient_name"),
                nullable = true
            ),
            "uncertain_fields" to Schema.array(
                Schema.string(),
                description = "Field names the model was unsure about, e.g. patient_name, bp"
            ),
            "audio_quality" to Schema.enumeration(
                values = listOf("good", "poor", "empty"),
                description = "Quality of speech input"
            )
        ),
        optionalProperties = listOf(
            "patient_name",
            "age",
            "category",
            "pregnancy_months",
            "followup_date",
            "query"
        )
    )

    private val extractionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = extractionSchema
                temperature = 0.1f
            }
        )
    }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "strings_json" to Schema.string(
                description = "JSON object string with exact same keys as the English template translated into simple everyday spoken words"
            )
        )
    )

    private val translationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                temperature = 0.2f
            }
        )
    }

    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_TTS,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            }
        )
    }

    private fun buildExtractionPrompt(
        uiLanguageCode: String,
        pendingContext: String?,
        today: LocalDate,
        isTextInput: Boolean
    ): String {
        val contextBlock = if (!pendingContext.isNullOrBlank()) {
            "\nCurrent pending screen state: $pendingContext\n" +
                "If the speaker says yes/haan/ho/correct, use intent=\"confirm_yes\".\n" +
                "If she says no/nahi/wrong without giving new values, use intent=\"confirm_no\".\n" +
                "If she corrects a specific value (e.g. \"no, BP was 140 over 90\"), use intent=\"correction\" and populate ONLY the corrected fields.\n" +
                "If she says \"next\" or \"stop\", use intent=\"next\" or intent=\"stop\".\n"
        } else {
            ""
        }

        val inputKind = if (isTextInput) {
            "Typed text input (treat quality as \"good\" unless blank/gibberish)."
        } else {
            "Spoken audio from an ASHA community health worker in India."
        }

        return """
            You are extracting structured visit facts from: $inputKind
            Today's date is ${today} (ISO yyyy-MM-dd). UI language code: $uiLanguageCode.
            $contextBlock
            CRITICAL RULES:
            1. The speaker often mixes Indian languages and English in one sentence (e.g., Hindi/Marathi/Tamil/Bengali + English). Understand numbers spoken in any language ("ek sau pachaas" = 150, "one fifty" = 150, "nabbe" = 90).
            2. BP "150 over 90" or "150 by 90" or "150/90" means bp_systolic=150, bp_diastolic=90.
            3. Resolve relative dates ("aaj"/"today", "kal"/"tomorrow", "parso", "next Tuesday", "last Tuesday", "in 3 days") into exact ISO yyyy-MM-dd using today=$today.
            4. Transliterate patient names faithfully (e.g. "Sunita Pawar").
            5. NEVER infer or output a diagnosis, disease name, cause, or medicine/dose. Output ONLY the observed facts she stated.
            6. If audio is silent, noise-only, or unintelligible, set audio_quality="empty" or "poor", intent="unclear", and do NOT guess fields.
            7. Set uncertain_fields honestly (e.g. ["patient_name"], ["bp"], ["followup_date"]) whenever something sounded unclear instead of guessing.
            8. Allowed symptoms list ONLY:
               swelling_feet, swelling_face_hands, headache_severe, headache, blurred_vision, bleeding,
               reduced_baby_movement, fever, not_feeding, fast_breathing, yellow_skin, missed_vaccination,
               fever_over_3_days, diarrhoea_severe, missed_medicine_doses, cough_with_blood, cough,
               vomiting, abdominal_pain, weakness, or other_text:<short safe symptom phrase without any diagnosis or medicine>.
            9. If she asks about a date's visits (e.g. "tomorrow's visits", "show last Tuesday", "kal ki list"), set intent="query_schedule" and query={type:"date", date:"yyyy-MM-dd"}.
            10. If she asks about a patient's visits (e.g. "Sunita's visits"), set intent="query_patient" and query={type:"patient", patient_name:"..."}.
        """.trimIndent()
    }

    suspend fun extractVisitFromAudio(
        audioBytes: ByteArray,
        uiLanguageCode: String,
        pendingContext: String? = null,
        today: LocalDate = LocalDate.now()
    ): VoiceExtractionResult {
        val prompt = buildExtractionPrompt(uiLanguageCode, pendingContext, today, isTextInput = false)
        return try {
            val response = withTimeout(60_000L) {
                extractionModel.generateContent(
                    content {
                        inlineData(audioBytes, "audio/mp4")
                        text(prompt)
                    }
                )
            }
            val raw = response.text ?: throw IllegalStateException("Empty response from Gemini")
            parseExtractionJson(raw, today)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio extraction failed", e)
            throw e
        }
    }

    suspend fun extractVisitFromText(
        textInput: String,
        uiLanguageCode: String,
        pendingContext: String? = null,
        today: LocalDate = LocalDate.now()
    ): VoiceExtractionResult {
        val prompt = buildExtractionPrompt(uiLanguageCode, pendingContext, today, isTextInput = true) +
            "\nUser text: \"$textInput\""
        return try {
            val response = withTimeout(60_000L) {
                extractionModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("Empty response from Gemini")
            parseExtractionJson(raw, today)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Text extraction failed", e)
            throw e
        }
    }

    private fun parseExtractionJson(jsonText: String, today: LocalDate): VoiceExtractionResult {
        val obj = JSONObject(jsonText)
        val transcript = obj.optString("transcript", "").trim()
        val langs = obj.optJSONArray("detected_languages")?.toStringList().orEmpty()
        val intent = VoiceIntent.fromApi(obj.optString("intent", "unclear"))
        val patientName = obj.optNullableString("patient_name")
        val age = obj.optNullableInt("age")
        val category = PatientCategory.fromApi(obj.optNullableString("category"))
        val pregnancyMonths = obj.optNullableInt("pregnancy_months")

        val rawSymptoms = obj.optJSONArray("symptoms")?.toStringList().orEmpty()
        val sanitizedSymptoms = SymptomEntry.fromApiList(rawSymptoms).map { entry ->
            if (entry.otherText != null) {
                entry.copy(otherText = SafetyFilter.sanitizeFreeText(entry.otherText, "Other sign"))
            } else {
                entry
            }
        }

        val readingsObj = obj.optJSONObject("readings")
        val readings = Readings(
            bpSystolic = readingsObj?.optNullableInt("bp_systolic"),
            bpDiastolic = readingsObj?.optNullableInt("bp_diastolic"),
            weightKg = readingsObj?.optNullableDouble("weight_kg"),
            temperatureC = readingsObj?.optNullableDouble("temperature_c")
        )

        val visitDate = obj.optNullableString("visit_date")?.let { parseIsoDateOrNull(it) } ?: today
        val followupDate = obj.optNullableString("followup_date")?.let { parseIsoDateOrNull(it) }

        val queryObj = obj.optJSONObject("query")
        val query = if (queryObj != null) {
            val qType = queryObj.optString("type", "")
            if (qType == "date" || qType == "patient") {
                VoiceQuery(
                    type = qType,
                    date = queryObj.optNullableString("date")?.let { parseIsoDateOrNull(it) },
                    patientName = queryObj.optNullableString("patient_name")
                )
            } else {
                null
            }
        } else {
            null
        }

        val uncertainFields = obj.optJSONArray("uncertain_fields")?.toStringList().orEmpty()
        val audioQuality = AudioQuality.fromApi(obj.optString("audio_quality", "good"))

        return VoiceExtractionResult(
            transcript = transcript,
            detectedLanguages = langs,
            intent = intent,
            patientName = patientName,
            age = age,
            category = category,
            pregnancyMonths = pregnancyMonths,
            symptoms = sanitizedSymptoms,
            readings = readings,
            visitDate = visitDate,
            followupDate = followupDate,
            query = query,
            uncertainFields = uncertainFields,
            audioQuality = audioQuality
        )
    }

    suspend fun translateAppStrings(
        targetLanguageCode: String,
        targetLanguageNativeName: String
    ): AppStrings {
        val base = stringsEnIn
        val sourceMap = mapOf(
            "chooseLanguageTitle" to base.chooseLanguageTitle,
            "moreLanguagesButton" to base.moreLanguagesButton,
            "lessLanguagesButton" to base.lessLanguagesButton,
            "translationCheckBanner" to base.translationCheckBanner,
            "demoBanner" to base.demoBanner,
            "dismissLabel" to base.dismissLabel,
            "greetingNamaste" to base.greetingNamaste,
            "tapAndSpeak" to base.tapAndSpeak,
            "tapToStop" to base.tapToStop,
            "listeningLabel" to base.listeningLabel,
            "processingAudio" to base.processingAudio,
            "visitsRecordedTile" to base.visitsRecordedTile,
            "followupsDueTile" to base.followupsDueTile,
            "warningsTile" to base.warningsTile,
            "calendarButton" to base.calendarButton,
            "todaysVisitsButton" to base.todaysVisitsButton,
            "languageButton" to base.languageButton,
            "typeInsteadLink" to base.typeInsteadLink,
            "typeHereHint" to base.typeHereHint,
            "sendTextButton" to base.sendTextButton,
            "backLabel" to base.backLabel,
            "doneReferredButton" to base.doneReferredButton,
            "pleaseReferHealthCentre" to base.pleaseReferHealthCentre,
            "isThisCorrectQuestion" to base.isThisCorrectQuestion,
            "yesButton" to base.yesButton,
            "noButton" to base.noButton,
            "retryButton" to base.retryButton,
            "nextButton" to base.nextButton,
            "stopButton" to base.stopButton,
            "readAloudButton" to base.readAloudButton,
            "editLabel" to base.editLabel,
            "replayAudioLabel" to base.replayAudioLabel,
            "savedSpoken" to base.savedSpoken,
            "poorAudioMessage" to base.poorAudioMessage,
            "offlineErrorMessage" to base.offlineErrorMessage,
            "micPermissionTitle" to base.micPermissionTitle,
            "micPermissionBody" to base.micPermissionBody,
            "allowMicButton" to base.allowMicButton,
            "micDeniedTitle" to base.micDeniedTitle,
            "micDeniedBody" to base.micDeniedBody,
            "whichPatientQuestion" to base.whichPatientQuestion,
            "newPatientOption" to base.newPatientOption,
            "heardItemTemplate" to base.heardItemTemplate,
            "sayCorrectValuePrompt" to base.sayCorrectValuePrompt,
            "transcriptLabel" to base.transcriptLabel,
            "nameLabel" to base.nameLabel,
            "ageLabel" to base.ageLabel,
            "monthsLabel" to base.monthsLabel,
            "bpLabel" to base.bpLabel,
            "weightLabel" to base.weightLabel,
            "tempLabel" to base.tempLabel,
            "visitDateLabel" to base.visitDateLabel,
            "followupLabel" to base.followupLabel,
            "todayLabel" to base.todayLabel,
            "tomorrowLabel" to base.tomorrowLabel,
            "recordedVisitsSection" to base.recordedVisitsSection,
            "pendingFollowupsSection" to base.pendingFollowupsSection,
            "pastRecordsReadOnlyNote" to base.pastRecordsReadOnlyNote,
            "futureFollowupsOnlyNote" to base.futureFollowupsOnlyNote,
            "activeWarningsSection" to base.activeWarningsSection,
            "visitHistorySection" to base.visitHistorySection,
            "noVisitsMessage" to base.noVisitsMessage,
            "noFollowupsMessage" to base.noFollowupsMessage,
            "allClearMessage" to base.allClearMessage,
            "recordForPatientButton" to base.recordForPatientButton,
            "yearsShort" to base.yearsShort,
            "otherSymptomPrefix" to base.otherSymptomPrefix,
            "catPregnancy" to base.catPregnancy,
            "catNewborn" to base.catNewborn,
            "catChild" to base.catChild,
            "catTb" to base.catTb,
            "catBpDiabetes" to base.catBpDiabetes,
            "catOther" to base.catOther,
            "symSwellingFeet" to base.symSwellingFeet,
            "symSwellingFaceHands" to base.symSwellingFaceHands,
            "symHeadacheSevere" to base.symHeadacheSevere,
            "symHeadache" to base.symHeadache,
            "symBlurredVision" to base.symBlurredVision,
            "symBleeding" to base.symBleeding,
            "symReducedBabyMovement" to base.symReducedBabyMovement,
            "symFever" to base.symFever,
            "symNotFeeding" to base.symNotFeeding,
            "symFastBreathing" to base.symFastBreathing,
            "symYellowSkin" to base.symYellowSkin,
            "symMissedVaccination" to base.symMissedVaccination,
            "symFeverOver3Days" to base.symFeverOver3Days,
            "symDiarrhoeaSevere" to base.symDiarrhoeaSevere,
            "symMissedMedicineDoses" to base.symMissedMedicineDoses,
            "symCoughWithBlood" to base.symCoughWithBlood,
            "symCough" to base.symCough,
            "symVomiting" to base.symVomiting,
            "symAbdominalPain" to base.symAbdominalPain,
            "symWeakness" to base.symWeakness,
            "warnPregnancyCombined" to base.warnPregnancyCombined,
            "warnPregnancyHighBp" to base.warnPregnancyHighBp,
            "warnPregnancySwellingFaceHands" to base.warnPregnancySwellingFaceHands,
            "warnPregnancySevereHeadache" to base.warnPregnancySevereHeadache,
            "warnPregnancyBlurredVision" to base.warnPregnancyBlurredVision,
            "warnPregnancyBleeding" to base.warnPregnancyBleeding,
            "warnPregnancyReducedMovement" to base.warnPregnancyReducedMovement,
            "warnNewbornFever" to base.warnNewbornFever,
            "warnNewbornNotFeeding" to base.warnNewbornNotFeeding,
            "warnNewbornFastBreathing" to base.warnNewbornFastBreathing,
            "warnNewbornYellowSkin" to base.warnNewbornYellowSkin,
            "warnChildMissedVaccination" to base.warnChildMissedVaccination,
            "warnChildFeverOver3Days" to base.warnChildFeverOver3Days,
            "warnChildDiarrhoeaSevere" to base.warnChildDiarrhoeaSevere,
            "warnTbChronicMissedDoses" to base.warnTbChronicMissedDoses,
            "warnTbChronicCoughBlood" to base.warnTbChronicCoughBlood,
            "monthsCsv" to base.months.joinToString("|"),
            "weekdaysCsv" to base.weekdaysShort.joinToString("|")
        )
        val sourceJson = JSONObject(sourceMap).toString()
        val prompt = """
            Translate the JSON values below into simple, everyday spoken $targetLanguageNativeName ($targetLanguageCode) in its native script.
            Rules:
            - Keep all JSON keys exact and unchanged.
            - Keep {item} placeholder intact in heardItemTemplate.
            - Keep "|" separators intact in monthsCsv (12 items) and weekdaysCsv (7 items).
            - Use simple everyday spoken words used by community health workers, NOT formal textbook words.
            - NEVER add any disease names, diagnoses, or medicine names.
            Return JSON inside strings_json.
            Source JSON:
            $sourceJson
        """.trimIndent()

        val response = withTimeout(60_000L) {
            translationModel.generateContent(prompt)
        }
        val wrapper = JSONObject(response.text ?: throw IllegalStateException("Empty translation response"))
        val t = JSONObject(wrapper.getString("strings_json"))

        fun s(key: String, fallback: String): String =
            t.optString(key, "").takeIf { it.isNotBlank() } ?: fallback

        val parsedMonths = s("monthsCsv", base.months.joinToString("|"))
            .split("|").map { it.trim() }.takeIf { it.size == 12 } ?: base.months
        val parsedWeekdays = s("weekdaysCsv", base.weekdaysShort.joinToString("|"))
            .split("|").map { it.trim() }.takeIf { it.size == 7 } ?: base.weekdaysShort

        val rawTranslated = base.copy(
            languageCode = targetLanguageCode,
            chooseLanguageTitle = s("chooseLanguageTitle", base.chooseLanguageTitle),
            moreLanguagesButton = s("moreLanguagesButton", base.moreLanguagesButton),
            lessLanguagesButton = s("lessLanguagesButton", base.lessLanguagesButton),
            translationCheckBanner = s("translationCheckBanner", base.translationCheckBanner),
            demoBanner = s("demoBanner", base.demoBanner),
            dismissLabel = s("dismissLabel", base.dismissLabel),
            greetingNamaste = s("greetingNamaste", base.greetingNamaste),
            tapAndSpeak = s("tapAndSpeak", base.tapAndSpeak),
            tapToStop = s("tapToStop", base.tapToStop),
            listeningLabel = s("listeningLabel", base.listeningLabel),
            processingAudio = s("processingAudio", base.processingAudio),
            visitsRecordedTile = s("visitsRecordedTile", base.visitsRecordedTile),
            followupsDueTile = s("followupsDueTile", base.followupsDueTile),
            warningsTile = s("warningsTile", base.warningsTile),
            calendarButton = s("calendarButton", base.calendarButton),
            todaysVisitsButton = s("todaysVisitsButton", base.todaysVisitsButton),
            languageButton = s("languageButton", base.languageButton),
            typeInsteadLink = s("typeInsteadLink", base.typeInsteadLink),
            typeHereHint = s("typeHereHint", base.typeHereHint),
            sendTextButton = s("sendTextButton", base.sendTextButton),
            backLabel = s("backLabel", base.backLabel),
            doneReferredButton = s("doneReferredButton", base.doneReferredButton),
            pleaseReferHealthCentre = s("pleaseReferHealthCentre", base.pleaseReferHealthCentre),
            isThisCorrectQuestion = s("isThisCorrectQuestion", base.isThisCorrectQuestion),
            yesButton = s("yesButton", base.yesButton),
            noButton = s("noButton", base.noButton),
            retryButton = s("retryButton", base.retryButton),
            nextButton = s("nextButton", base.nextButton),
            stopButton = s("stopButton", base.stopButton),
            readAloudButton = s("readAloudButton", base.readAloudButton),
            editLabel = s("editLabel", base.editLabel),
            replayAudioLabel = s("replayAudioLabel", base.replayAudioLabel),
            savedSpoken = s("savedSpoken", base.savedSpoken),
            poorAudioMessage = s("poorAudioMessage", base.poorAudioMessage),
            offlineErrorMessage = s("offlineErrorMessage", base.offlineErrorMessage),
            micPermissionTitle = s("micPermissionTitle", base.micPermissionTitle),
            micPermissionBody = s("micPermissionBody", base.micPermissionBody),
            allowMicButton = s("allowMicButton", base.allowMicButton),
            micDeniedTitle = s("micDeniedTitle", base.micDeniedTitle),
            micDeniedBody = s("micDeniedBody", base.micDeniedBody),
            whichPatientQuestion = s("whichPatientQuestion", base.whichPatientQuestion),
            newPatientOption = s("newPatientOption", base.newPatientOption),
            heardItemTemplate = s("heardItemTemplate", base.heardItemTemplate),
            sayCorrectValuePrompt = s("sayCorrectValuePrompt", base.sayCorrectValuePrompt),
            transcriptLabel = s("transcriptLabel", base.transcriptLabel),
            nameLabel = s("nameLabel", base.nameLabel),
            ageLabel = s("ageLabel", base.ageLabel),
            monthsLabel = s("monthsLabel", base.monthsLabel),
            bpLabel = s("bpLabel", base.bpLabel),
            weightLabel = s("weightLabel", base.weightLabel),
            tempLabel = s("tempLabel", base.tempLabel),
            visitDateLabel = s("visitDateLabel", base.visitDateLabel),
            followupLabel = s("followupLabel", base.followupLabel),
            todayLabel = s("todayLabel", base.todayLabel),
            tomorrowLabel = s("tomorrowLabel", base.tomorrowLabel),
            recordedVisitsSection = s("recordedVisitsSection", base.recordedVisitsSection),
            pendingFollowupsSection = s("pendingFollowupsSection", base.pendingFollowupsSection),
            pastRecordsReadOnlyNote = s("pastRecordsReadOnlyNote", base.pastRecordsReadOnlyNote),
            futureFollowupsOnlyNote = s("futureFollowupsOnlyNote", base.futureFollowupsOnlyNote),
            activeWarningsSection = s("activeWarningsSection", base.activeWarningsSection),
            visitHistorySection = s("visitHistorySection", base.visitHistorySection),
            noVisitsMessage = s("noVisitsMessage", base.noVisitsMessage),
            noFollowupsMessage = s("noFollowupsMessage", base.noFollowupsMessage),
            allClearMessage = s("allClearMessage", base.allClearMessage),
            recordForPatientButton = s("recordForPatientButton", base.recordForPatientButton),
            yearsShort = s("yearsShort", base.yearsShort),
            otherSymptomPrefix = s("otherSymptomPrefix", base.otherSymptomPrefix),
            catPregnancy = s("catPregnancy", base.catPregnancy),
            catNewborn = s("catNewborn", base.catNewborn),
            catChild = s("catChild", base.catChild),
            catTb = s("catTb", base.catTb),
            catBpDiabetes = s("catBpDiabetes", base.catBpDiabetes),
            catOther = s("catOther", base.catOther),
            symSwellingFeet = s("symSwellingFeet", base.symSwellingFeet),
            symSwellingFaceHands = s("symSwellingFaceHands", base.symSwellingFaceHands),
            symHeadacheSevere = s("symHeadacheSevere", base.symHeadacheSevere),
            symHeadache = s("symHeadache", base.symHeadache),
            symBlurredVision = s("symBlurredVision", base.symBlurredVision),
            symBleeding = s("symBleeding", base.symBleeding),
            symReducedBabyMovement = s("symReducedBabyMovement", base.symReducedBabyMovement),
            symFever = s("symFever", base.symFever),
            symNotFeeding = s("symNotFeeding", base.symNotFeeding),
            symFastBreathing = s("symFastBreathing", base.symFastBreathing),
            symYellowSkin = s("symYellowSkin", base.symYellowSkin),
            symMissedVaccination = s("symMissedVaccination", base.symMissedVaccination),
            symFeverOver3Days = s("symFeverOver3Days", base.symFeverOver3Days),
            symDiarrhoeaSevere = s("symDiarrhoeaSevere", base.symDiarrhoeaSevere),
            symMissedMedicineDoses = s("symMissedMedicineDoses", base.symMissedMedicineDoses),
            symCoughWithBlood = s("symCoughWithBlood", base.symCoughWithBlood),
            symCough = s("symCough", base.symCough),
            symVomiting = s("symVomiting", base.symVomiting),
            symAbdominalPain = s("symAbdominalPain", base.symAbdominalPain),
            symWeakness = s("symWeakness", base.symWeakness),
            warnPregnancyCombined = s("warnPregnancyCombined", base.warnPregnancyCombined),
            warnPregnancyHighBp = s("warnPregnancyHighBp", base.warnPregnancyHighBp),
            warnPregnancySwellingFaceHands = s("warnPregnancySwellingFaceHands", base.warnPregnancySwellingFaceHands),
            warnPregnancySevereHeadache = s("warnPregnancySevereHeadache", base.warnPregnancySevereHeadache),
            warnPregnancyBlurredVision = s("warnPregnancyBlurredVision", base.warnPregnancyBlurredVision),
            warnPregnancyBleeding = s("warnPregnancyBleeding", base.warnPregnancyBleeding),
            warnPregnancyReducedMovement = s("warnPregnancyReducedMovement", base.warnPregnancyReducedMovement),
            warnNewbornFever = s("warnNewbornFever", base.warnNewbornFever),
            warnNewbornNotFeeding = s("warnNewbornNotFeeding", base.warnNewbornNotFeeding),
            warnNewbornFastBreathing = s("warnNewbornFastBreathing", base.warnNewbornFastBreathing),
            warnNewbornYellowSkin = s("warnNewbornYellowSkin", base.warnNewbornYellowSkin),
            warnChildMissedVaccination = s("warnChildMissedVaccination", base.warnChildMissedVaccination),
            warnChildFeverOver3Days = s("warnChildFeverOver3Days", base.warnChildFeverOver3Days),
            warnChildDiarrhoeaSevere = s("warnChildDiarrhoeaSevere", base.warnChildDiarrhoeaSevere),
            warnTbChronicMissedDoses = s("warnTbChronicMissedDoses", base.warnTbChronicMissedDoses),
            warnTbChronicCoughBlood = s("warnTbChronicCoughBlood", base.warnTbChronicCoughBlood),
            months = parsedMonths,
            weekdaysShort = parsedWeekdays
        )
        return SafetyFilter.sanitizeAppStrings(rawTranslated, base)
    }

    /**
     * Gemini TTS fallback when device TextToSpeech lacks a voice for the chosen language.
     */
    suspend fun generateTtsAudio(text: String, languageCode: String): Pair<ByteArray, String>? {
        return try {
            val response = withTimeout(30_000L) {
                ttsModel.generateContent(
                    "Read aloud clearly and gently in language $languageCode: $text"
                )
            }
            val audioPart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull()
            if (audioPart != null) {
                audioPart.inlineData to audioPart.mimeType
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS fallback failed", e)
            null
        }
    }
}

private fun JSONArray.toStringList(): List<String> =
    (0 until length()).mapNotNull { idx ->
        optString(idx, "").takeIf { it.isNotBlank() && it != "null" }
    }

private fun JSONObject.optNullableString(key: String): String? {
    if (isNull(key)) return null
    val v = optString(key, "")
    return if (v.isBlank() || v == "null") null else v.trim()
}

private fun JSONObject.optNullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else runCatching { getInt(key) }.getOrNull()

private fun JSONObject.optNullableDouble(key: String): Double? =
    if (!has(key) || isNull(key)) null else runCatching { getDouble(key) }.getOrNull()

private fun parseIsoDateOrNull(raw: String): LocalDate? =
    runCatching { LocalDate.parse(raw.trim().take(10)) }.getOrNull()
