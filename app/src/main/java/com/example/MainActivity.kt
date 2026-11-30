package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lib.ScheduleHelper
import com.example.model.Patient
import com.example.ui.components.VoiceFlowOverlayDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSelectScreen
import com.example.ui.screens.PatientScreen
import com.example.ui.screens.TodayVisitsScreen
import com.example.ui.theme.AshaTheme
import com.example.viewmodel.AshaViewModel
import com.example.viewmodel.NavCommand
import java.time.LocalDate

object Routes {
    const val LANGUAGE_SELECT = "language_select"
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val TODAY_VISITS = "today_visits"
    const val DAY = "day/{isoDate}"
    const val PATIENT = "patient/{patientId}"

    fun day(date: LocalDate): String = "day/$date"
    fun patient(patientId: String): String = "patient/$patientId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: AshaViewModel = viewModel()
            val langCode by viewModel.selectedLanguageCode.collectAsStateWithLifecycle()
            val strings by viewModel.strings.collectAsStateWithLifecycle()
            val isTranslating by viewModel.isTranslatingLanguage.collectAsStateWithLifecycle()
            val translationError by viewModel.languageTranslationError.collectAsStateWithLifecycle()
            val showDemoBanner by viewModel.showDemoBanner.collectAsStateWithLifecycle()
            val showTranslationBanner by viewModel.showTranslationCheckBanner.collectAsStateWithLifecycle()
            val patients by viewModel.patients.collectAsStateWithLifecycle()
            val visits by viewModel.visits.collectAsStateWithLifecycle()
            val warnings by viewModel.warnings.collectAsStateWithLifecycle()
            val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
            val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
            val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
            val elapsedSeconds by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
            val volumeLevel by viewModel.volumeLevel.collectAsStateWithLifecycle()
            val isReadingQueue by viewModel.isReadingQueue.collectAsStateWithLifecycle()
            val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
            val showMicRationale by viewModel.showMicRationale.collectAsStateWithLifecycle()
            val micDenied by viewModel.micPermissionDenied.collectAsStateWithLifecycle()
            val showTypedFallback by viewModel.showTypedFallback.collectAsStateWithLifecycle()

            val context = LocalContext.current
            val navController = rememberNavController()

            var pendingPatientForMic: Patient? = null
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.startRecording(pendingPatientForMic)
                    pendingPatientForMic = null
                } else {
                    pendingPatientForMic = null
                    viewModel.onMicPermissionDenied()
                }
            }

            fun handleMicTap(forPatient: Patient? = null) {
                if (isRecording) {
                    viewModel.stopRecordingManually()
                    return
                }
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPerm) {
                    viewModel.startRecording(forPatient)
                } else {
                    pendingPatientForMic = forPatient
                    viewModel.requestMicRationale()
                }
            }

            LaunchedEffect(Unit) {
                viewModel.navCommands.collect { cmd ->
                    when (cmd) {
                        is NavCommand.ToHome -> navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                        is NavCommand.ToTodayVisits -> {
                            navController.navigate(Routes.TODAY_VISITS)
                            if (cmd.autoReadAloud) {
                                val items = ScheduleHelper.buildPrioritizedListForDate(
                                    LocalDate.now(), patients, visits, warnings, strings
                                )
                                viewModel.readScheduleAloud(items)
                            }
                        }
                        is NavCommand.ToDay -> {
                            navController.navigate(Routes.day(cmd.date))
                            if (cmd.autoReadAloud) {
                                val items = ScheduleHelper.buildPrioritizedListForDate(
                                    cmd.date, patients, visits, warnings, strings
                                )
                                viewModel.readScheduleAloud(items)
                            }
                        }
                        is NavCommand.ToPatient -> {
                            navController.navigate(Routes.patient(cmd.patientId))
                        }
                    }
                }
            }

            AshaTheme(languageCode = langCode) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.LANGUAGE_SELECT
                ) {
                    composable(Routes.LANGUAGE_SELECT) {
                        LanguageSelectScreen(
                            selectedCode = langCode,
                            strings = strings,
                            isTranslating = isTranslating,
                            translationError = translationError,
                            onSelectLanguage = { chosenCode ->
                                viewModel.selectLanguage(chosenCode) {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.LANGUAGE_SELECT) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(Routes.HOME) {
                        HomeScreen(
                            strings = strings,
                            visits = visits,
                            warnings = warnings,
                            showDemoBanner = showDemoBanner,
                            showTranslationBanner = showTranslationBanner,
                            isRecording = isRecording,
                            isSpeaking = isSpeaking,
                            elapsedSeconds = elapsedSeconds,
                            volumeLevel = volumeLevel,
                            onDismissDemoBanner = { viewModel.dismissDemoBanner() },
                            onDismissTranslationBanner = { viewModel.dismissTranslationBanner() },
                            onMicClick = { handleMicTap() },
                            onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                            onOpenTodayVisits = { navController.navigate(Routes.TODAY_VISITS) },
                            onOpenLanguageSelect = { navController.navigate(Routes.LANGUAGE_SELECT) },
                            onOpenPatient = { pid -> navController.navigate(Routes.patient(pid)) },
                            onResolveWarning = { wid -> viewModel.resolveWarning(wid) },
                            onSpeakText = { txt -> viewModel.speakText(txt) },
                            onOpenTypedFallback = { viewModel.openTypedFallback(true) }
                        )
                    }

                    composable(Routes.CALENDAR) {
                        CalendarScreen(
                            strings = strings,
                            visits = visits,
                            warnings = warnings,
                            isRecording = isRecording,
                            isSpeaking = isSpeaking,
                            elapsedSeconds = elapsedSeconds,
                            volumeLevel = volumeLevel,
                            onBack = { navController.popBackStack() },
                            onSelectDate = { date -> navController.navigate(Routes.day(date)) },
                            onMicClick = { handleMicTap() }
                        )
                    }

                    composable(Routes.TODAY_VISITS) {
                        TodayVisitsScreen(
                            strings = strings,
                            patients = patients,
                            visits = visits,
                            warnings = warnings,
                            isReadingQueue = isReadingQueue,
                            currentQueueIndex = currentQueueIndex,
                            onBack = { navController.popBackStack() },
                            onOpenPatient = { pid -> navController.navigate(Routes.patient(pid)) },
                            onReadAloud = { list -> viewModel.readScheduleAloud(list) },
                            onNextItem = { viewModel.nextSpokenItem() },
                            onStopReading = { viewModel.stopSpeaking() },
                            onSpeakText = { txt -> viewModel.speakText(txt) }
                        )
                    }

                    composable(
                        route = Routes.DAY,
                        arguments = listOf(navArgument("isoDate") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val iso = backStackEntry.arguments?.getString("isoDate")
                        val date = runCatching { LocalDate.parse(iso) }.getOrElse { LocalDate.now() }
                        DayScreen(
                            date = date,
                            strings = strings,
                            patients = patients,
                            visits = visits,
                            warnings = warnings,
                            isReadingQueue = isReadingQueue,
                            onBack = { navController.popBackStack() },
                            onOpenPatient = { pid -> navController.navigate(Routes.patient(pid)) },
                            onEditVisit = { visit -> viewModel.startEditingVisit(visit) },
                            onReadAloud = { list -> viewModel.readScheduleAloud(list) },
                            onNextItem = { viewModel.nextSpokenItem() },
                            onStopReading = { viewModel.stopSpeaking() },
                            onSpeakText = { txt -> viewModel.speakText(txt) }
                        )
                    }

                    composable(
                        route = Routes.PATIENT,
                        arguments = listOf(navArgument("patientId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val pid = backStackEntry.arguments?.getString("patientId").orEmpty()
                        val patient = patients.firstOrNull { it.id == pid }
                        PatientScreen(
                            patient = patient,
                            strings = strings,
                            visits = visits,
                            warnings = warnings,
                            onBack = { navController.popBackStack() },
                            onResolveWarning = { wid -> viewModel.resolveWarning(wid) },
                            onEditVisit = { visit -> viewModel.startEditingVisit(visit) },
                            onRecordForPatient = { p -> handleMicTap(p) },
                            onSpeakText = { txt -> viewModel.speakText(txt) }
                        )
                    }
                }

                VoiceFlowOverlayDialog(
                    voiceState = voiceState,
                    strings = strings,
                    isRecording = isRecording,
                    isSpeaking = isSpeaking,
                    elapsedSeconds = elapsedSeconds,
                    volumeLevel = volumeLevel,
                    showTypedFallback = showTypedFallback,
                    showMicRationale = showMicRationale,
                    micDenied = micDenied,
                    onAllowMicClick = {
                        viewModel.dismissMicRationale()
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onDismissMicRationale = { viewModel.dismissMicRationale() },
                    onDismissDenied = { viewModel.clearMicPermissionDenied() },
                    onOpenTypedFallback = {
                        viewModel.dismissMicRationale()
                        viewModel.openTypedFallback(true)
                    },
                    onCloseTypedFallback = { viewModel.openTypedFallback(false) },
                    onSubmitTypedText = { text -> viewModel.submitTypedInput(text) },
                    onMicClick = { handleMicTap() },
                    onRetryRecording = {
                        viewModel.dismissVoiceOverlay()
                        handleMicTap()
                    },
                    onRetryNetwork = { viewModel.retryLastFailedCall() },
                    onSelectPatient = { selected -> viewModel.resolveAmbiguousPatient(selected) },
                    onUncertaintyYes = { viewModel.confirmUncertaintyYes() },
                    onUncertaintyNo = { viewModel.confirmUncertaintyNo() },
                    onConfirmYes = { viewModel.confirmAndSavePendingRecord() },
                    onConfirmNo = { viewModel.requestCorrection() },
                    onSpeakText = { txt -> viewModel.speakText(txt) },
                    onDismiss = { viewModel.dismissVoiceOverlay() }
                )
            }
        }
    }
}
