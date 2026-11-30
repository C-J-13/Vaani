package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppStrings
import com.example.i18n.StringsRegistry
import com.example.model.Patient
import com.example.model.PatientCategory
import com.example.model.PendingVisitDraft
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DeepInkText
import com.example.ui.theme.FollowupAmber
import com.example.ui.theme.FollowupAmberBg
import com.example.ui.theme.MutedInkText
import com.example.ui.theme.NeutralButtonBg
import com.example.ui.theme.NeutralButtonInk
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftMintContainer
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.WarningCrimson
import com.example.viewmodel.VoiceFlowState

@Composable
fun MicButton(
    isRecording: Boolean,
    isSpeaking: Boolean,
    elapsedSeconds: Int,
    volumeLevel: Float,
    tapToSpeakLabel: String,
    tapToStopLabel: String,
    listeningLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val pulseScale = if (isRecording && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "micPulse")
        val value by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "micRingScale"
        )
        value
    } else {
        1.0f
    }

    val buttonSize = if (compact) 76.dp else 136.dp
    val iconSize = if (compact) 36.dp else 62.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isRecording) {
                Box(
                    modifier = Modifier
                        .size(buttonSize + 24.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(DeepForestGreen.copy(alpha = 0.18f))
                )
            }
            Surface(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(CircleShape)
                    .clickable(enabled = !isSpeaking, onClick = onClick)
                    .testTag("mic_button"),
                shape = CircleShape,
                color = if (isRecording) Color(0xFF0E3E21) else DeepForestGreen,
                shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) tapToStopLabel else tapToSpeakLabel,
                        tint = PureWhiteSurface,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }

        if (!compact) {
            Spacer(Modifier.height(12.dp))
            if (isRecording) {
                val mm = (elapsedSeconds / 60).toString().padStart(2, '0')
                val ss = (elapsedSeconds % 60).toString().padStart(2, '0')
                Text(
                    text = "$listeningLabel  $mm:$ss",
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepForestGreen,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { volumeLevel.coerceIn(0.08f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = DeepForestGreen,
                    trackColor = SoftMintContainer
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tapToStopLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedInkText,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = tapToSpeakLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepInkText,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmCard(
    draft: PendingVisitDraft,
    strings: AppStrings,
    awaitingCorrection: Boolean,
    isRecording: Boolean,
    isSpeaking: Boolean,
    elapsedSeconds: Int,
    volumeLevel: Float,
    onYes: () -> Unit,
    onNo: () -> Unit,
    onMicClick: () -> Unit,
    onReplayClick: () -> Unit,
    onTypeCorrectionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Transcript card
        if (draft.transcript.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftStoneSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.transcriptLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInkText
                        )
                        SpeakerIconButton(
                            onClick = onReplayClick,
                            contentDescription = strings.replayAudioLabel
                        )
                    }
                    Text(
                        text = "\"${draft.transcript}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DeepInkText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Extracted icon-based summary card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(2.dp, DeepForestGreen),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Category Icon + Name + Age
                val cat = draft.category ?: PatientCategory.OTHER
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = SoftMintContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = strings.categoryLabel(cat),
                                tint = DeepForestGreen,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = draft.patientName ?: strings.newPatientOption,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DeepInkText,
                            fontWeight = FontWeight.Bold
                        )
                        val meta = buildList {
                            add(strings.categoryLabel(cat))
                            if (draft.age != null) add("${draft.age} ${strings.yearsShort}")
                            if (draft.pregnancyMonths != null) add("${draft.pregnancyMonths} ${strings.monthsLabel}")
                        }.joinToString(" • ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MutedInkText
                        )
                    }
                }

                // Readings row
                if (draft.readings.hasAny()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (draft.readings.bpSystolic != null && draft.readings.bpDiastolic != null) {
                            ReadingPill(
                                icon = Icons.Rounded.MonitorHeart,
                                label = "${strings.bpLabel}: ${draft.readings.bpSystolic}/${draft.readings.bpDiastolic}"
                            )
                        }
                        if (draft.readings.weightKg != null) {
                            ReadingPill(
                                icon = Icons.Rounded.Scale,
                                label = "${strings.weightLabel}: ${draft.readings.weightKg} kg"
                            )
                        }
                        if (draft.readings.temperatureC != null) {
                            ReadingPill(
                                icon = Icons.Rounded.Thermostat,
                                label = "${strings.tempLabel}: ${draft.readings.temperatureC} °C"
                            )
                        }
                    }
                }

                // Symptoms chips
                if (draft.symptoms.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        draft.symptoms.forEach { entry ->
                            val label = entry.key?.let { strings.symptomLabel(it) }
                                ?: "${strings.otherSymptomPrefix}: ${entry.otherText.orEmpty()}"
                            Surface(
                                color = FollowupAmberBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, FollowupAmber)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = symptomIcon(entry.key),
                                        contentDescription = null,
                                        tint = Color(0xFF78350F),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color(0xFF78350F),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Dates
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = DeepForestGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.visitDateLabel}: ${StringsRegistry.formatDateLocalized(draft.visitDate, strings)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepInkText
                    )
                }
                if (draft.followupDate != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = FollowupAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.followupLabel}: ${StringsRegistry.formatDateLocalized(draft.followupDate, strings)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF78350F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (awaitingCorrection) {
            Surface(
                color = SoftMintContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.sayCorrectValuePrompt,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepForestGreen,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    MicButton(
                        isRecording = isRecording,
                        isSpeaking = isSpeaking,
                        elapsedSeconds = elapsedSeconds,
                        volumeLevel = volumeLevel,
                        tapToSpeakLabel = strings.tapAndSpeak,
                        tapToStopLabel = strings.tapToStop,
                        listeningLabel = strings.listeningLabel,
                        onClick = onMicClick,
                        compact = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onTypeCorrectionClick,
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.typeInsteadLink, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        } else {
            Text(
                text = strings.isThisCorrectQuestion,
                style = MaterialTheme.typography.headlineSmall,
                color = DeepInkText,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onNo,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .testTag("confirm_no_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeutralButtonBg,
                        contentColor = NeutralButtonInk
                    )
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.noButton, style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onYes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .testTag("confirm_yes_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepForestGreen,
                        contentColor = PureWhiteSurface
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.yesButton, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ReadingPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        color = SoftMintContainer,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = DeepInkText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun VoiceFlowOverlayDialog(
    voiceState: VoiceFlowState,
    strings: AppStrings,
    isRecording: Boolean,
    isSpeaking: Boolean,
    elapsedSeconds: Int,
    volumeLevel: Float,
    showTypedFallback: Boolean,
    showMicRationale: Boolean,
    micDenied: Boolean,
    onAllowMicClick: () -> Unit,
    onDismissMicRationale: () -> Unit,
    onDismissDenied: () -> Unit,
    onOpenTypedFallback: () -> Unit,
    onCloseTypedFallback: () -> Unit,
    onSubmitTypedText: (String) -> Unit,
    onMicClick: () -> Unit,
    onRetryRecording: () -> Unit,
    onRetryNetwork: () -> Unit,
    onSelectPatient: (Patient?) -> Unit,
    onUncertaintyYes: () -> Unit,
    onUncertaintyNo: () -> Unit,
    onConfirmYes: () -> Unit,
    onConfirmNo: () -> Unit,
    onSpeakText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (showMicRationale) {
        Dialog(
            onDismissRequest = onDismissMicRationale,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CreamBackground
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = DeepForestGreen,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = strings.micPermissionTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepInkText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.micPermissionBody,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MutedInkText,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onAllowMicClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .testTag("allow_mic_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.allowMicButton, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onOpenTypedFallback,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.typeInsteadLink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    if (micDenied) {
        Dialog(
            onDismissRequest = onDismissDenied,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CreamBackground
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = null,
                        tint = WarningCrimson,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = strings.micDeniedTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepInkText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.micDeniedBody,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MutedInkText,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            onDismissDenied()
                            onOpenTypedFallback()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .testTag("denied_type_instead_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.typeInsteadLink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    if (showTypedFallback) {
        var typedText by remember { mutableStateOf("") }
        Dialog(
            onDismissRequest = onCloseTypedFallback,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CreamBackground
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.typeInsteadLink,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DeepInkText
                        )
                        OutlinedButton(onClick = onCloseTypedFallback) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.dismissLabel)
                        }
                    }
                    OutlinedTextField(
                        value = typedText,
                        onValueChange = { typedText = it },
                        placeholder = { Text(strings.typeHereHint, style = MaterialTheme.typography.bodyLarge) },
                        textStyle = MaterialTheme.typography.bodyLarge,
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("typed_fallback_input")
                    )
                    Button(
                        onClick = { onSubmitTypedText(typedText) },
                        enabled = typedText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .testTag("typed_fallback_send"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sendTextButton, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    if (voiceState is VoiceFlowState.Idle || voiceState is VoiceFlowState.Recording) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(24.dp),
            color = CreamBackground
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (voiceState !is VoiceFlowState.Processing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.dismissLabel)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                when (voiceState) {
                    is VoiceFlowState.Processing -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            CircularProgressIndicator(
                                color = DeepForestGreen,
                                strokeWidth = 6.dp,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = strings.processingAudio,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepInkText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    is VoiceFlowState.PoorAudioRetry -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MicOff,
                                contentDescription = null,
                                tint = FollowupAmber,
                                modifier = Modifier.size(60.dp)
                            )
                            Text(
                                text = voiceState.message,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepInkText,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRetryRecording,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .testTag("poor_audio_retry_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.retryButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    is VoiceFlowState.NetworkErrorRetry -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = WarningCrimson,
                                modifier = Modifier.size(60.dp)
                            )
                            Text(
                                text = voiceState.message,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepInkText,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRetryNetwork,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .testTag("network_retry_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.retryButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    is VoiceFlowState.AmbiguousPatient -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.whichPatientQuestion,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepInkText
                            )
                            voiceState.candidates.forEach { candidate ->
                                Button(
                                    onClick = { onSelectPatient(candidate) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 64.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PureWhiteSurface,
                                        contentColor = DeepInkText
                                    ),
                                    border = BorderStroke(2.dp, DeepForestGreen)
                                ) {
                                    Icon(categoryIcon(candidate.category), contentDescription = null)
                                    Spacer(Modifier.width(10.dp))
                                    val ageStr = candidate.ageDisplayOverride
                                        ?: candidate.age?.let { "$it ${strings.yearsShort}" }.orEmpty()
                                    Text(
                                        text = "${candidate.name} ($ageStr)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onSelectPatient(null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.newPatientOption, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    is VoiceFlowState.ConfirmUncertainty -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = voiceState.questionText,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DeepInkText,
                                    modifier = Modifier.weight(1f)
                                )
                                SpeakerIconButton(
                                    onClick = { onSpeakText(voiceState.questionText) },
                                    contentDescription = strings.replayAudioLabel
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onUncertaintyNo,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 64.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeutralButtonBg,
                                        contentColor = NeutralButtonInk
                                    )
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.noButton, style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = onUncertaintyYes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 64.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepForestGreen,
                                        contentColor = PureWhiteSurface
                                    )
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.yesButton, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            MicButton(
                                isRecording = isRecording,
                                isSpeaking = isSpeaking,
                                elapsedSeconds = elapsedSeconds,
                                volumeLevel = volumeLevel,
                                tapToSpeakLabel = strings.sayCorrectValuePrompt,
                                tapToStopLabel = strings.tapToStop,
                                listeningLabel = strings.listeningLabel,
                                onClick = onMicClick,
                                compact = true
                            )
                        }
                    }

                    is VoiceFlowState.ConfirmRecord -> {
                        ConfirmCard(
                            draft = voiceState.draft,
                            strings = strings,
                            awaitingCorrection = voiceState.awaitingCorrection,
                            isRecording = isRecording,
                            isSpeaking = isSpeaking,
                            elapsedSeconds = elapsedSeconds,
                            volumeLevel = volumeLevel,
                            onYes = onConfirmYes,
                            onNo = onConfirmNo,
                            onMicClick = onMicClick,
                            onReplayClick = {
                                val text = "${voiceState.draft.patientName ?: ""}. ${voiceState.draft.transcript}"
                                onSpeakText(text)
                            },
                            onTypeCorrectionClick = {
                                onOpenTypedFallback()
                            }
                        )
                    }

                    is VoiceFlowState.SavedSuccess -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                color = SoftMintContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = strings.savedSpoken,
                                        tint = DeepForestGreen,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${voiceState.patientName} — ${strings.savedSpoken}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepForestGreen,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            voiceState.firedWarnings.forEach { w ->
                                WarningCard(
                                    warning = w,
                                    strings = strings,
                                    onCardClick = onDismiss,
                                    onResolveClick = onDismiss,
                                    onSpeakClick = { onSpeakText(strings.warningText(w.warningType)) }
                                )
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .testTag("saved_done_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.yesButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
