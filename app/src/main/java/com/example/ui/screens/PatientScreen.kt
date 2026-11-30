package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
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
import com.example.model.ActiveWarning
import com.example.model.Patient
import com.example.model.VisitRecord
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.WarningCard
import com.example.ui.components.categoryIcon
import com.example.ui.components.symptomIcon
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DeepInkText
import com.example.ui.theme.FollowupAmber
import com.example.ui.theme.FollowupAmberBg
import com.example.ui.theme.FollowupAmberInk
import com.example.ui.theme.MutedInkText
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftMintContainer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientScreen(
    patient: Patient?,
    strings: AppStrings,
    visits: List<VisitRecord>,
    warnings: List<ActiveWarning>,
    onBack: () -> Unit,
    onResolveWarning: (String) -> Unit,
    onEditVisit: (VisitRecord) -> Unit,
    onRecordForPatient: (Patient) -> Unit,
    onSpeakText: (String) -> Unit
) {
    if (patient == null) {
        Scaffold(containerColor = CreamBackground) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(strings.noVisitsMessage, style = MaterialTheme.typography.headlineSmall)
            }
        }
        return
    }

    val patientVisits = visits
        .filter { it.patientId == patient.id }
        .sortedWith(compareByDescending<VisitRecord> { it.visitDate }.thenByDescending { it.visitTime })
    val activeWarnings = warnings.filter { it.patientId == patient.id && !it.resolved }
    val nextFollowup = patientVisits.mapNotNull { it.followupDate }.maxOrNull()

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamBackground),
                title = {
                    Text(
                        text = patient.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(56.dp)
                            .testTag("patient_back_button")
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
            Surface(
                color = CreamBackground,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { onRecordForPatient(patient) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .heightIn(min = 64.dp)
                            .testTag("patient_record_visit_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(strings.recordForPatientButton, style = MaterialTheme.typography.labelLarge)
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                        border = BorderStroke(1.5.dp, DeepForestGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = SoftMintContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = categoryIcon(patient.category),
                                        contentDescription = strings.categoryLabel(patient.category),
                                        tint = DeepForestGreen,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = patient.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DeepInkText,
                                    fontWeight = FontWeight.Bold
                                )
                                val ageText = patient.ageDisplayOverride
                                    ?: patient.age?.let { "$it ${strings.yearsShort}" }.orEmpty()
                                val details = buildList {
                                    add(strings.categoryLabel(patient.category))
                                    if (ageText.isNotBlank()) add(ageText)
                                    if (patient.pregnancyMonths != null) {
                                        add("${patient.pregnancyMonths} ${strings.monthsLabel}")
                                    }
                                }.joinToString(" • ")
                                Text(
                                    text = details,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MutedInkText
                                )
                            }
                            SpeakerIconButton(
                                onClick = {
                                    onSpeakText("${patient.name}, ${strings.categoryLabel(patient.category)}")
                                },
                                contentDescription = strings.replayAudioLabel
                            )
                        }
                    }
                }

                // Active Warnings
                if (activeWarnings.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.activeWarningsSection,
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepInkText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(activeWarnings, key = { it.id }) { warning ->
                        WarningCard(
                            warning = warning,
                            strings = strings,
                            onCardClick = {},
                            onResolveClick = { onResolveWarning(warning.id) },
                            onSpeakClick = { onSpeakText(strings.warningText(warning.warningType)) }
                        )
                    }
                }

                // Next follow-up
                if (nextFollowup != null) {
                    item {
                        Surface(
                            color = FollowupAmberBg,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, FollowupAmber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = FollowupAmber,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = strings.followupLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FollowupAmberInk
                                    )
                                    Text(
                                        text = StringsRegistry.formatDateLocalized(nextFollowup, strings),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FollowupAmberInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Visits timeline
                item {
                    Text(
                        text = strings.visitHistorySection,
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepInkText,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(patientVisits, key = { it.id }) { visit ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                        border = BorderStroke(1.dp, DeepForestGreen.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = StringsRegistry.formatDateLocalized(visit.visitDate, strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Row {
                                    SpeakerIconButton(
                                        onClick = {
                                            val summary = buildString {
                                                append(StringsRegistry.formatDateLocalized(visit.visitDate, strings))
                                                if (visit.readings.bpSystolic != null && visit.readings.bpDiastolic != null) {
                                                    append(". ${strings.bpLabel} ${visit.readings.bpSystolic}/${visit.readings.bpDiastolic}")
                                                }
                                            }
                                            onSpeakText(summary)
                                        },
                                        contentDescription = strings.replayAudioLabel
                                    )
                                    IconButton(
                                        onClick = { onEditVisit(visit) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editLabel,
                                            tint = DeepForestGreen
                                        )
                                    }
                                }
                            }

                            val readingsText = buildList {
                                if (visit.readings.bpSystolic != null && visit.readings.bpDiastolic != null) {
                                    add("${strings.bpLabel}: ${visit.readings.bpSystolic}/${visit.readings.bpDiastolic}")
                                }
                                if (visit.readings.weightKg != null) {
                                    add("${strings.weightLabel}: ${visit.readings.weightKg} kg")
                                }
                                if (visit.readings.temperatureC != null) {
                                    add("${strings.tempLabel}: ${visit.readings.temperatureC} °C")
                                }
                            }.joinToString("  •  ")

                            if (readingsText.isNotBlank()) {
                                Text(
                                    text = readingsText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = DeepInkText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (visit.symptoms.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    visit.symptoms.forEach { entry ->
                                        val label = entry.key?.let { strings.symptomLabel(it) }
                                            ?: "${strings.otherSymptomPrefix}: ${entry.otherText.orEmpty()}"
                                        Surface(
                                            color = FollowupAmberBg,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = symptomIcon(entry.key),
                                                    contentDescription = null,
                                                    tint = FollowupAmberInk,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = FollowupAmberInk,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
