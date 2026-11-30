package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.i18n.StringsRegistry
import com.example.lib.PrioritizedScheduleItem
import com.example.lib.ScheduleHelper
import com.example.model.ActiveWarning
import com.example.model.Patient
import com.example.model.VisitRecord
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DeepInkText
import com.example.ui.theme.FollowupAmber
import com.example.ui.theme.FollowupAmberBg
import com.example.ui.theme.FollowupAmberInk
import com.example.ui.theme.MutedInkText
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftMintContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WarningCrimsonBg
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(
    date: LocalDate,
    strings: AppStrings,
    patients: List<Patient>,
    visits: List<VisitRecord>,
    warnings: List<ActiveWarning>,
    isReadingQueue: Boolean,
    onBack: () -> Unit,
    onOpenPatient: (String) -> Unit,
    onEditVisit: (VisitRecord) -> Unit,
    onReadAloud: (List<PrioritizedScheduleItem>) -> Unit,
    onNextItem: () -> Unit,
    onStopReading: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    val today = LocalDate.now()
    val isPast = date.isBefore(today)
    val isFuture = date.isAfter(today)
    val patientMap = patients.associateBy { it.id }
    val dayVisits = visits.filter { it.visitDate == date }.sortedBy { it.visitTime }
    val dayFollowups = ScheduleHelper.pendingFollowupsForDate(date, visits)
    val prioritizedList = ScheduleHelper.buildPrioritizedListForDate(date, patients, visits, warnings, strings)

    val titleDate = when (date) {
        today -> "${strings.todayLabel} • ${StringsRegistry.formatDateLocalized(date, strings)}"
        today.plusDays(1) -> "${strings.tomorrowLabel} • ${StringsRegistry.formatDateLocalized(date, strings)}"
        else -> StringsRegistry.formatDateLocalized(date, strings)
    }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamBackground),
                title = {
                    Text(
                        text = titleDate,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(56.dp)
                            .testTag("day_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = DeepInkText,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (prioritizedList.isNotEmpty()) {
                Surface(
                    color = CreamBackground,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isReadingQueue) {
                            Button(
                                onClick = onNextItem,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .testTag("day_next_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.nextButton, style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onStopReading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .testTag("day_stop_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningCrimson)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.stopButton, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = { onReadAloud(prioritizedList) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .testTag("day_read_aloud_button"),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(strings.readAloudButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isPast) {
                    item {
                        Text(
                            text = strings.pastRecordsReadOnlyNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInkText
                        )
                    }
                } else if (isFuture) {
                    item {
                        Text(
                            text = strings.futureFollowupsOnlyNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FollowupAmberInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Recorded visits (Past & Today only)
                if (!isFuture) {
                    item {
                        Text(
                            text = strings.recordedVisitsSection,
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepInkText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (dayVisits.isEmpty()) {
                        item {
                            Text(
                                text = strings.noVisitsMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedInkText
                            )
                        }
                    } else {
                        items(dayVisits, key = { it.id }) { visit ->
                            val patient = patientMap[visit.patientId]
                            val hasFlag = warnings.any { it.visitId == visit.id }
                            DayVisitCard(
                                patientName = patient?.name ?: strings.newPatientOption,
                                visit = visit,
                                strings = strings,
                                hasFlag = hasFlag,
                                showEditPencil = isPast || date == today,
                                onClick = { patient?.let { onOpenPatient(it.id) } },
                                onEditClick = { onEditVisit(visit) },
                                onSpeakClick = {
                                    val name = patient?.name ?: ""
                                    onSpeakText("$name, ${strings.categoryLabel(visit.category)}")
                                }
                            )
                        }
                    }
                }

                // Pending / Scheduled Follow-ups (Today & Future only)
                if (!isPast) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.pendingFollowupsSection,
                            style = MaterialTheme.typography.titleLarge,
                            color = FollowupAmberInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (dayFollowups.isEmpty()) {
                        item {
                            Text(
                                text = strings.noFollowupsMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedInkText
                            )
                        }
                    } else {
                        items(dayFollowups, key = { "fu_${it.id}" }) { sourceVisit ->
                            val patient = patientMap[sourceVisit.patientId]
                            val hasActiveWarning = warnings.any {
                                it.patientId == sourceVisit.patientId && !it.resolved
                            }
                            FollowupRowCard(
                                patientName = patient?.name ?: strings.newPatientOption,
                                categoryLabel = strings.categoryLabel(patient?.category ?: sourceVisit.category),
                                category = patient?.category ?: sourceVisit.category,
                                hasWarning = hasActiveWarning,
                                strings = strings,
                                onClick = { patient?.let { onOpenPatient(it.id) } },
                                onSpeakClick = {
                                    val name = patient?.name ?: ""
                                    onSpeakText("$name, ${strings.pendingFollowupsSection}")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayVisitCard(
    patientName: String,
    visit: VisitRecord,
    strings: AppStrings,
    hasFlag: Boolean,
    showEditPencil: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onSpeakClick: () -> Unit
) {
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (hasFlag) WarningCrimsonBg else PureWhiteSurface
        ),
        border = BorderStroke(
            width = if (hasFlag) 2.dp else 1.dp,
            color = if (hasFlag) WarningCrimson else DeepForestGreen.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (hasFlag) WarningCrimson else SoftMintContainer,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = categoryIcon(visit.category),
                        contentDescription = strings.categoryLabel(visit.category),
                        tint = if (hasFlag) PureWhiteSurface else DeepForestGreen,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = patientName,
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepInkText,
                        fontWeight = FontWeight.Bold
                    )
                    if (hasFlag) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = strings.warningsTile,
                            tint = WarningCrimson,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = "${strings.categoryLabel(visit.category)} • ${visit.visitTime.format(timeFmt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedInkText
                )
            }
            SpeakerIconButton(
                onClick = onSpeakClick,
                contentDescription = strings.replayAudioLabel
            )
            if (showEditPencil) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("edit_visit_${visit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editLabel,
                        tint = DeepForestGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowupRowCard(
    patientName: String,
    categoryLabel: String,
    category: com.example.model.PatientCategory,
    hasWarning: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    onSpeakClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (hasWarning) WarningCrimsonBg else FollowupAmberBg
        ),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (hasWarning) WarningCrimson else FollowupAmber
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (hasWarning) Icons.Rounded.Warning else Icons.Rounded.EventAvailable,
                contentDescription = null,
                tint = if (hasWarning) WarningCrimson else FollowupAmber,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = patientName,
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepInkText,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = MutedInkText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInkText
                    )
                }
            }
            SpeakerIconButton(
                onClick = onSpeakClick,
                contentDescription = strings.replayAudioLabel
            )
        }
    }
}
