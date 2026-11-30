package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.i18n.AppStrings
import com.example.i18n.MORE_LANGUAGES
import com.example.i18n.StringsRegistry
import com.example.i18n.findLanguage
import com.example.lib.AudioRecorderManager
import com.example.lib.DemoData
import com.example.lib.GeminiService
import com.example.lib.PrioritizedScheduleItem
import com.example.lib.SafetyFilter
import com.example.lib.ScheduleHelper
import com.example.lib.SpeechController
import com.example.lib.WarningEngine
import com.example.model.ActiveWarning
import com.example.model.AudioQuality
import com.example.model.Patient
import com.example.model.PatientCategory
import com.example.model.PendingVisitDraft
import com.example.model.Readings
import com.example.model.VisitRecord
import com.example.model.VoiceExtractionResult
import com.example.model.VoiceIntent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

private const val TAG = "AshaViewModel"

sealed interface VoiceFlowState {
    data object Idle : VoiceFlowState
    data object Recording : VoiceFlowState
    data object Processing : VoiceFlowState
    data class PoorAudioRetry(val message: String) : VoiceFlowState
    data class NetworkErrorRetry(val message: String) : VoiceFlowState
    data class AmbiguousPatient(
        val candidates: List<Patient>,
        val draft: PendingVisitDraft
    ) : VoiceFlowState
    data class ConfirmUncertainty(
        val draft: PendingVisitDraft,
        val fieldKey: String,
        val questionText: String
    ) : VoiceFlowState
    data class ConfirmRecord(
        val draft: PendingVisitDraft,
        val awaitingCorrection: Boolean = false
    ) : VoiceFlowState
    data class SavedSuccess(
        val patientName: String,
        val firedWarnings: List<ActiveWarning>
    ) : VoiceFlowState
}

sealed interface NavCommand {
    data object ToHome : NavCommand
    data class ToDay(val date: LocalDate, val autoReadAloud: Boolean = false) : NavCommand
    data class ToPatient(val patientId: String) : NavCommand
    data class ToTodayVisits(val autoReadAloud: Boolean = false) : NavCommand
}

class AshaViewModel(application: Application) : AndroidViewModel(application) {

    private val geminiService = GeminiService()
    private val recorder = AudioRecorderManager(application.applicationContext, viewModelScope)
    private val speech = SpeechController(application.applicationContext, geminiService, viewModelScope)

    private val initialDemo = DemoData.create(LocalDate.now())

    private val _selectedLanguageCode = MutableStateFlow("en-IN")
    val selectedLanguageCode: StateFlow<String> = _selectedLanguageCode.asStateFlow()

    private val _strings = MutableStateFlow(StringsRegistry.getStrings("en-IN"))
    val strings: StateFlow<AppStrings> = _strings.asStateFlow()

    private val _isTranslatingLanguage = MutableStateFlow(false)
    val isTranslatingLanguage: StateFlow<Boolean> = _isTranslatingLanguage.asStateFlow()

    private val _languageTranslationError = MutableStateFlow<String?>(null)
    val languageTranslationError: StateFlow<String?> = _languageTranslationError.asStateFlow()

    private val _showTranslationCheckBanner = MutableStateFlow(false)
    val showTranslationCheckBanner: StateFlow<Boolean> = _showTranslationCheckBanner.asStateFlow()

    private val _showDemoBanner = MutableStateFlow(true)
    val showDemoBanner: StateFlow<Boolean> = _showDemoBanner.asStateFlow()

    private val _patients = MutableStateFlow(initialDemo.patients)
    val patients: StateFlow<List<Patient>> = _patients.asStateFlow()

    private val _visits = MutableStateFlow(initialDemo.visits)
    val visits: StateFlow<List<VisitRecord>> = _visits.asStateFlow()

    private val _warnings = MutableStateFlow(initialDemo.warnings)
    val warnings: StateFlow<List<ActiveWarning>> = _warnings.asStateFlow()

    private val _voiceState = MutableStateFlow<VoiceFlowState>(VoiceFlowState.Idle)
    val voiceState: StateFlow<VoiceFlowState> = _voiceState.asStateFlow()

    private val _showMicRationale = MutableStateFlow(false)
    val showMicRationale: StateFlow<Boolean> = _showMicRationale.asStateFlow()

    private val _micPermissionDenied = MutableStateFlow(false)
    val micPermissionDenied: StateFlow<Boolean> = _micPermissionDenied.asStateFlow()

    private val _showTypedFallback = MutableStateFlow(false)
    val showTypedFallback: StateFlow<Boolean> = _showTypedFallback.asStateFlow()

    private val _navCommands = MutableSharedFlow<NavCommand>(extraBufferCapacity = 4)
    val navCommands: SharedFlow<NavCommand> = _navCommands.asSharedFlow()

    val isRecording: StateFlow<Boolean> = recorder.isRecording
    val volumeLevel: StateFlow<Float> = recorder.volumeLevel
    val elapsedSeconds: StateFlow<Int> = recorder.elapsedSeconds
    val isSpeaking: StateFlow<Boolean> = speech.isSpeaking
    val isReadingQueue: StateFlow<Boolean> = speech.isReadingQueue
    val currentQueueIndex: StateFlow<Int> = speech.currentQueueIndex

    // Preserved in memory for Retry on API/network failure
    private var lastAudioBytes: ByteArray? = null
    private var lastTextInput: String? = null
    private var presetPatientForRecording: Patient? = null

    fun selectLanguage(langCode: String, onReady: () -> Unit) {
        val info = findLanguage(langCode)
        _languageTranslationError.value = null

        if (!info.isMoreLanguage || StringsRegistry.hasCachedTranslation(langCode)) {
            _selectedLanguageCode.value = langCode
            _strings.value = StringsRegistry.getStrings(langCode)
            _showTranslationCheckBanner.value = MORE_LANGUAGES.any { it.code == langCode }
            onReady()
            return
        }

        viewModelScope.launch {
            _isTranslatingLanguage.value = true
            try {
                val translated = geminiService.translateAppStrings(langCode, info.nativeName)
                StringsRegistry.cacheTranslation(langCode, translated)
                _selectedLanguageCode.value = langCode
                _strings.value = translated
                _showTranslationCheckBanner.value = true
                onReady()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Language translation failed", e)
                _languageTranslationError.value = _strings.value.offlineErrorMessage
            } finally {
                _isTranslatingLanguage.value = false
            }
        }
    }

    fun dismissDemoBanner() {
        _showDemoBanner.value = false
    }

    fun dismissTranslationBanner() {
        _showTranslationCheckBanner.value = false
    }

    fun resolveWarning(warningId: String) {
        _warnings.value = _warnings.value.map { w ->
            if (w.id == warningId) w.copy(resolved = true) else w
        }
    }

    fun speakText(text: String) {
        if (_isSpeakingSafeToInterrupt()) {
            speech.speak(text, _selectedLanguageCode.value)
        }
    }

    private fun _isSpeakingSafeToInterrupt(): Boolean = !recorder.isRecording.value

    fun readScheduleAloud(items: List<PrioritizedScheduleItem>) {
        if (items.isEmpty()) return
        val lines = items.map { it.spokenLine() }
        speech.speakQueue(lines, _selectedLanguageCode.value)
    }

    fun nextSpokenItem() {
        speech.nextInQueue()
    }

    fun stopSpeaking() {
        speech.stop()
    }

    fun openTypedFallback(show: Boolean) {
        _showTypedFallback.value = show
    }

    fun requestMicRationale() {
        _showMicRationale.value = true
    }

    fun dismissMicRationale() {
        _showMicRationale.value = false
    }

    fun onMicPermissionDenied() {
        _showMicRationale.value = false
        _micPermissionDenied.value = true
    }

    fun clearMicPermissionDenied() {
        _micPermissionDenied.value = false
    }

    fun startRecording(forPatient: Patient? = null) {
        if (speech.isSpeaking.value) {
            speech.stop()
        }
        presetPatientForRecording = forPatient
        _micPermissionDenied.value = false
        _showMicRationale.value = false
        lastTextInput = null

        val started = recorder.startRecording { autoBytes ->
            handleRecordedBytes(autoBytes)
        }
        if (started) {
            _voiceState.value = VoiceFlowState.Recording
        } else {
            _voiceState.value = VoiceFlowState.PoorAudioRetry(_strings.value.poorAudioMessage)
            speech.speak(_strings.value.poorAudioMessage, _selectedLanguageCode.value)
        }
    }

    fun stopRecordingManually() {
        val bytes = recorder.stopRecording()
        handleRecordedBytes(bytes)
    }

    private fun handleRecordedBytes(bytes: ByteArray?) {
        if (bytes == null || bytes.size < 800) {
            val msg = _strings.value.poorAudioMessage
            _voiceState.value = VoiceFlowState.PoorAudioRetry(msg)
            speech.speak(msg, _selectedLanguageCode.value)
            return
        }
        lastAudioBytes = bytes
        lastTextInput = null
        runExtractionPipeline(audioBytes = bytes, textInput = null)
    }

    fun submitTypedInput(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        lastTextInput = trimmed
        lastAudioBytes = null
        _showTypedFallback.value = false
        runExtractionPipeline(audioBytes = null, textInput = trimmed)
    }

    fun retryLastFailedCall() {
        val audio = lastAudioBytes
        val text = lastTextInput
        if (audio != null || text != null) {
            runExtractionPipeline(audioBytes = audio, textInput = text)
        } else {
            _voiceState.value = VoiceFlowState.Idle
        }
    }

    private fun currentPendingDraft(): PendingVisitDraft? = when (val st = _voiceState.value) {
        is VoiceFlowState.ConfirmRecord -> st.draft
        is VoiceFlowState.ConfirmUncertainty -> st.draft
        is VoiceFlowState.AmbiguousPatient -> st.draft
        else -> null
    }

    private fun buildPendingContextSummary(): String? {
        val draft = currentPendingDraft() ?: return null
        return "Editing/confirming pending visit for patient=${draft.patientName ?: "unknown"}, " +
            "bp=${draft.readings.bpSystolic}/${draft.readings.bpDiastolic}, " +
            "category=${draft.category?.apiKey}, followup=${draft.followupDate}"
    }

    private fun runExtractionPipeline(audioBytes: ByteArray?, textInput: String?) {
        val previousState = _voiceState.value
        val pendingDraft = currentPendingDraft()
        val pendingContext = buildPendingContextSummary()

        viewModelScope.launch {
            _voiceState.value = VoiceFlowState.Processing
            try {
                val result = if (audioBytes != null) {
                    geminiService.extractVisitFromAudio(
                        audioBytes = audioBytes,
                        uiLanguageCode = _selectedLanguageCode.value,
                        pendingContext = pendingContext,
                        today = LocalDate.now()
                    )
                } else {
                    geminiService.extractVisitFromText(
                        textInput = textInput.orEmpty(),
                        uiLanguageCode = _selectedLanguageCode.value,
                        pendingContext = pendingContext,
                        today = LocalDate.now()
                    )
                }
                handleExtractionResult(result, previousState, pendingDraft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini extraction failed", e)
                val msg = _strings.value.offlineErrorMessage
                _voiceState.value = VoiceFlowState.NetworkErrorRetry(msg)
            }
        }
    }

    private fun handleExtractionResult(
        result: VoiceExtractionResult,
        previousState: VoiceFlowState,
        pendingDraft: PendingVisitDraft?
    ) {
        val s = _strings.value

        if (result.audioQuality == AudioQuality.EMPTY || result.audioQuality == AudioQuality.POOR) {
            _voiceState.value = VoiceFlowState.PoorAudioRetry(s.poorAudioMessage)
            speech.speak(s.poorAudioMessage, _selectedLanguageCode.value)
            return
        }

        // Queue voice controls ("next" / "stop")
        if (result.intent == VoiceIntent.NEXT_ITEM) {
            speech.nextInQueue()
            _voiceState.value = previousState
            return
        }
        if (result.intent == VoiceIntent.STOP_READING) {
            speech.stop()
            _voiceState.value = previousState
            return
        }

        // Schedule / Patient queries
        if (result.intent == VoiceIntent.QUERY_SCHEDULE) {
            val targetDate = result.query?.date ?: LocalDate.now()
            _voiceState.value = VoiceFlowState.Idle
            if (targetDate == LocalDate.now()) {
                _navCommands.tryEmit(NavCommand.ToTodayVisits(autoReadAloud = true))
            } else {
                _navCommands.tryEmit(NavCommand.ToDay(targetDate, autoReadAloud = true))
            }
            return
        }

        if (result.intent == VoiceIntent.QUERY_PATIENT) {
            val qName = result.query?.patientName ?: result.patientName
            val matches = ScheduleHelper.matchPatients(qName, result.age, _patients.value)
            if (matches.size == 1) {
                _voiceState.value = VoiceFlowState.Idle
                _navCommands.tryEmit(NavCommand.ToPatient(matches.first().id))
                return
            } else if (matches.size > 1) {
                val dummyDraft = PendingVisitDraft(
                    patientName = qName,
                    age = result.age,
                    category = null,
                    pregnancyMonths = null,
                    symptoms = emptyList(),
                    readings = Readings(),
                    visitDate = LocalDate.now(),
                    followupDate = null,
                    transcript = result.transcript
                )
                _voiceState.value = VoiceFlowState.AmbiguousPatient(matches, dummyDraft)
                return
            } else {
                _voiceState.value = VoiceFlowState.PoorAudioRetry(s.noVisitsMessage)
                speech.speak(s.noVisitsMessage, _selectedLanguageCode.value)
                return
            }
        }

        // Voice confirmation inside pending state
        if (pendingDraft != null && result.intent == VoiceIntent.CONFIRM_YES) {
            when (previousState) {
                is VoiceFlowState.ConfirmUncertainty -> confirmUncertaintyYes()
                is VoiceFlowState.ConfirmRecord -> confirmAndSavePendingRecord()
                else -> Unit
            }
            return
        }

        if (pendingDraft != null && result.intent == VoiceIntent.CONFIRM_NO) {
            _voiceState.value = VoiceFlowState.ConfirmRecord(pendingDraft, awaitingCorrection = true)
            speech.speak(s.sayCorrectValuePrompt, _selectedLanguageCode.value)
            return
        }

        // Correction merging into pending draft
        if (pendingDraft != null && (result.intent == VoiceIntent.CORRECTION || previousState is VoiceFlowState.ConfirmRecord || previousState is VoiceFlowState.ConfirmUncertainty)) {
            val merged = mergeDraftCorrection(pendingDraft, result)
            val changedSummary = buildChangedItemSpokenSummary(pendingDraft, merged, s)
            _voiceState.value = VoiceFlowState.ConfirmRecord(merged, awaitingCorrection = false)
            speech.speak("$changedSummary ${s.isThisCorrectQuestion}", _selectedLanguageCode.value)
            return
        }

        if (result.intent == VoiceIntent.UNCLEAR && result.patientName == null && result.symptoms.isEmpty() && !result.readings.hasAny()) {
            _voiceState.value = VoiceFlowState.PoorAudioRetry(s.poorAudioMessage)
            speech.speak(s.poorAudioMessage, _selectedLanguageCode.value)
            return
        }

        // New visit extraction
        val preset = presetPatientForRecording
        presetPatientForRecording = null

        val matched = if (preset != null) {
            listOf(preset)
        } else {
            ScheduleHelper.matchPatients(result.patientName, result.age, _patients.value)
        }

        val draft = PendingVisitDraft(
            matchedPatientId = if (matched.size == 1) matched.first().id else null,
            patientName = result.patientName ?: preset?.name,
            age = result.age ?: preset?.age,
            category = result.category ?: preset?.category ?: PatientCategory.OTHER,
            pregnancyMonths = result.pregnancyMonths ?: preset?.pregnancyMonths,
            symptoms = result.symptoms,
            readings = result.readings,
            visitDate = result.visitDate,
            followupDate = result.followupDate,
            transcript = result.transcript,
            uncertainFields = result.uncertainFields
        )

        if (matched.size > 1) {
            _voiceState.value = VoiceFlowState.AmbiguousPatient(matched, draft)
            speech.speak(s.whichPatientQuestion, _selectedLanguageCode.value)
            return
        }

        presentDraftForVerification(draft)
    }

    private fun presentDraftForVerification(draft: PendingVisitDraft) {
        val s = _strings.value
        val firstUncertain = draft.uncertainFields.firstOrNull()
        if (firstUncertain != null) {
            val itemText = describeFieldForUncertainty(draft, firstUncertain, s)
            val question = s.heardItemTemplate.replace("{item}", itemText)
            _voiceState.value = VoiceFlowState.ConfirmUncertainty(draft, firstUncertain, question)
            speech.speak(question, _selectedLanguageCode.value)
        } else {
            _voiceState.value = VoiceFlowState.ConfirmRecord(draft)
            val shortReadback = buildShortConfirmationReadback(draft, s)
            speech.speak("$shortReadback ${s.isThisCorrectQuestion}", _selectedLanguageCode.value)
        }
    }

    fun resolveAmbiguousPatient(selectedPatient: Patient?) {
        val state = _voiceState.value as? VoiceFlowState.AmbiguousPatient ?: return
        // If this came from a patient query without symptoms/readings, navigate to patient screen
        if (state.draft.symptoms.isEmpty() && !state.draft.readings.hasAny() && state.draft.category == null && selectedPatient != null) {
            _voiceState.value = VoiceFlowState.Idle
            _navCommands.tryEmit(NavCommand.ToPatient(selectedPatient.id))
            return
        }

        val updated = if (selectedPatient != null) {
            state.draft.copy(
                matchedPatientId = selectedPatient.id,
                patientName = selectedPatient.name,
                age = state.draft.age ?: selectedPatient.age,
                category = state.draft.category ?: selectedPatient.category,
                pregnancyMonths = state.draft.pregnancyMonths ?: selectedPatient.pregnancyMonths
            )
        } else {
            state.draft.copy(matchedPatientId = null)
        }
        presentDraftForVerification(updated)
    }

    fun confirmUncertaintyYes() {
        val state = _voiceState.value as? VoiceFlowState.ConfirmUncertainty ?: return
        val remaining = state.draft.uncertainFields.drop(1)
        val updatedDraft = state.draft.copy(uncertainFields = remaining)
        presentDraftForVerification(updatedDraft)
    }

    fun confirmUncertaintyNo() {
        val state = _voiceState.value as? VoiceFlowState.ConfirmUncertainty ?: return
        val s = _strings.value
        _voiceState.value = VoiceFlowState.ConfirmRecord(state.draft, awaitingCorrection = true)
        speech.speak(s.sayCorrectValuePrompt, _selectedLanguageCode.value)
    }

    fun requestCorrection() {
        val state = _voiceState.value as? VoiceFlowState.ConfirmRecord ?: return
        val s = _strings.value
        _voiceState.value = state.copy(awaitingCorrection = true)
        speech.speak(s.sayCorrectValuePrompt, _selectedLanguageCode.value)
    }

    fun startEditingVisit(visit: VisitRecord) {
        val patient = _patients.value.firstOrNull { it.id == visit.patientId }
        val draft = PendingVisitDraft(
            editingVisitId = visit.id,
            matchedPatientId = visit.patientId,
            patientName = patient?.name,
            age = patient?.age,
            category = visit.category,
            pregnancyMonths = visit.pregnancyMonths,
            symptoms = visit.symptoms,
            readings = visit.readings,
            visitDate = visit.visitDate,
            followupDate = visit.followupDate,
            transcript = visit.transcript
        )
        _voiceState.value = VoiceFlowState.ConfirmRecord(draft)
    }

    fun confirmAndSavePendingRecord() {
        val state = _voiceState.value as? VoiceFlowState.ConfirmRecord ?: return
        val draft = state.draft
        val s = _strings.value

        // Create new unknown patient ONLY after explicit confirmation
        val existingPatient = draft.matchedPatientId?.let { id ->
            _patients.value.firstOrNull { it.id == id }
        }
        val patientId = existingPatient?.id ?: "p_${UUID.randomUUID().toString().take(8)}"
        val resolvedName = draft.patientName?.takeIf { it.isNotBlank() } ?: s.newPatientOption
        val resolvedCategory = draft.category ?: existingPatient?.category ?: PatientCategory.OTHER

        if (existingPatient == null) {
            val newPatient = Patient(
                id = patientId,
                name = resolvedName,
                age = draft.age,
                category = resolvedCategory,
                pregnancyMonths = draft.pregnancyMonths
            )
            _patients.value = listOf(newPatient) + _patients.value
        }

        val visitId = draft.editingVisitId ?: "v_${UUID.randomUUID().toString().take(8)}"
        val savedVisit = VisitRecord(
            id = visitId,
            patientId = patientId,
            visitDate = draft.visitDate,
            visitTime = LocalTime.now(),
            category = resolvedCategory,
            pregnancyMonths = draft.pregnancyMonths,
            symptoms = draft.symptoms,
            readings = draft.readings,
            followupDate = draft.followupDate,
            transcript = draft.transcript
        )

        val updatedVisits = if (draft.editingVisitId != null) {
            _visits.value.map { if (it.id == visitId) savedVisit else it }
        } else {
            listOf(savedVisit) + _visits.value
        }
        _visits.value = updatedVisits

        // Deterministic Warning Engine evaluation
        val history = updatedVisits.filter { it.patientId == patientId && it.id != visitId }
        val warningTypes = WarningEngine.evaluateWarnings(savedVisit, history)

        val newWarnings = warningTypes.map { wType ->
            ActiveWarning(
                id = "w_${UUID.randomUUID().toString().take(8)}",
                visitId = visitId,
                patientId = patientId,
                patientName = resolvedName,
                category = resolvedCategory,
                warningType = wType,
                date = savedVisit.visitDate,
                resolved = false
            )
        }

        if (newWarnings.isNotEmpty()) {
            // Remove older unresolved warnings for same visit if editing
            val filtered = _warnings.value.filterNot { it.visitId == visitId }
            _warnings.value = newWarnings + filtered
        }

        _voiceState.value = VoiceFlowState.SavedSuccess(resolvedName, newWarnings)

        // Speak "Saved." and then speak warning aloud if any fired
        if (newWarnings.isNotEmpty()) {
            val warningSpoken = s.warningText(newWarnings.first().warningType)
            speech.speak("${s.savedSpoken} $warningSpoken", _selectedLanguageCode.value)
        } else {
            speech.speak(s.savedSpoken, _selectedLanguageCode.value)
        }
    }

    fun dismissVoiceOverlay() {
        recorder.cleanup()
        speech.stop()
        presetPatientForRecording = null
        _voiceState.value = VoiceFlowState.Idle
    }

    private fun mergeDraftCorrection(
        original: PendingVisitDraft,
        correction: VoiceExtractionResult
    ): PendingVisitDraft {
        val mergedReadings = Readings(
            bpSystolic = correction.readings.bpSystolic ?: original.readings.bpSystolic,
            bpDiastolic = correction.readings.bpDiastolic ?: original.readings.bpDiastolic,
            weightKg = correction.readings.weightKg ?: original.readings.weightKg,
            temperatureC = correction.readings.temperatureC ?: original.readings.temperatureC
        )
        return original.copy(
            patientName = correction.patientName ?: original.patientName,
            age = correction.age ?: original.age,
            category = correction.category ?: original.category,
            pregnancyMonths = correction.pregnancyMonths ?: original.pregnancyMonths,
            symptoms = if (correction.symptoms.isNotEmpty()) correction.symptoms else original.symptoms,
            readings = mergedReadings,
            followupDate = correction.followupDate ?: original.followupDate,
            transcript = if (correction.transcript.isNotBlank()) correction.transcript else original.transcript,
            uncertainFields = emptyList()
        )
    }

    private fun buildChangedItemSpokenSummary(
        before: PendingVisitDraft,
        after: PendingVisitDraft,
        s: AppStrings
    ): String {
        val parts = mutableListOf<String>()
        if (after.readings.bpSystolic != before.readings.bpSystolic ||
            after.readings.bpDiastolic != before.readings.bpDiastolic
        ) {
            val sys = after.readings.bpSystolic
            val dia = after.readings.bpDiastolic
            if (sys != null && dia != null) parts += "${s.bpLabel} $sys/$dia."
        }
        if (after.patientName != before.patientName && !after.patientName.isNullOrBlank()) {
            parts += "${after.patientName}."
        }
        if (after.age != before.age && after.age != null) {
            parts += "${s.ageLabel} ${after.age}."
        }
        if (after.readings.weightKg != before.readings.weightKg && after.readings.weightKg != null) {
            parts += "${s.weightLabel} ${after.readings.weightKg}."
        }
        if (after.readings.temperatureC != before.readings.temperatureC && after.readings.temperatureC != null) {
            parts += "${s.tempLabel} ${after.readings.temperatureC}."
        }
        if (after.symptoms != before.symptoms && after.symptoms.isNotEmpty()) {
            val firstSym = after.symptoms.first()
            val label = firstSym.key?.let { s.symptomLabel(it) } ?: firstSym.otherText.orEmpty()
            if (label.isNotBlank()) parts += "$label."
        }
        if (after.followupDate != before.followupDate && after.followupDate != null) {
            parts += "${s.followupLabel} ${StringsRegistry.formatDateLocalized(after.followupDate, s)}."
        }
        return if (parts.isNotEmpty()) parts.joinToString(" ") else buildShortConfirmationReadback(after, s)
    }

    private fun buildShortConfirmationReadback(draft: PendingVisitDraft, s: AppStrings): String {
        val parts = mutableListOf<String>()
        val name = draft.patientName ?: s.newPatientOption
        val cat = draft.category?.let { s.categoryLabel(it) }.orEmpty()
        parts += if (cat.isNotBlank()) "$name, $cat." else "$name."

        if (draft.readings.bpSystolic != null && draft.readings.bpDiastolic != null) {
            parts += "${s.bpLabel} ${draft.readings.bpSystolic}/${draft.readings.bpDiastolic}."
        }
        val firstSym = draft.symptoms.firstOrNull()?.let { entry ->
            entry.key?.let { s.symptomLabel(it) } ?: entry.otherText
        }
        if (!firstSym.isNullOrBlank()) {
            parts += "$firstSym."
        }
        return SafetyFilter.sanitizeFreeText(parts.take(3).joinToString(" "), "$name.")
    }

    private fun describeFieldForUncertainty(
        draft: PendingVisitDraft,
        fieldKey: String,
        s: AppStrings
    ): String {
        val key = fieldKey.lowercase()
        return when {
            "bp" in key && draft.readings.bpSystolic != null && draft.readings.bpDiastolic != null ->
                "${s.bpLabel} ${draft.readings.bpSystolic}/${draft.readings.bpDiastolic}"
            "name" in key && !draft.patientName.isNullOrBlank() ->
                draft.patientName
            "age" in key && draft.age != null ->
                "${s.ageLabel} ${draft.age}"
            "weight" in key && draft.readings.weightKg != null ->
                "${s.weightLabel} ${draft.readings.weightKg}"
            "temp" in key && draft.readings.temperatureC != null ->
                "${s.tempLabel} ${draft.readings.temperatureC}"
            "followup" in key && draft.followupDate != null ->
                "${s.followupLabel} ${StringsRegistry.formatDateLocalized(draft.followupDate, s)}"
            else -> draft.patientName ?: s.recordedVisitsSection
        }
    }

    override fun onCleared() {
        super.onCleared()
        recorder.cleanup()
        speech.shutdown()
    }
}
