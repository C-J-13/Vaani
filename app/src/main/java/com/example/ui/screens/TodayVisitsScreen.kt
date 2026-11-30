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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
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
import com.example.ui.theme.MutedInkText
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftMintContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WarningCrimsonBg
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayVisitsScreen(
    strings: AppStrings,
    patients: List<Patient>,
    visits: List<VisitRecord>,
    warnings: List<ActiveWarning>,
    isReadingQueue: Boolean,
    currentQueueIndex: Int,
    onBack: () -> Unit,
    onOpenPatient: (String) -> Unit,
    onReadAloud: (List<PrioritizedScheduleItem>) -> Unit,
    onNextItem: () -> Unit,
    onStopReading: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    val today = LocalDate.now()
    val items = ScheduleHelper.buildPrioritizedListForDate(today, patients, visits, warnings, strings)
    val patientMap = patients.associateBy { it.id }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamBackground),
                title = {
                    Text(
                        text = strings.todaysVisitsButton,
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
                            .testTag("today_back_button")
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
            if (items.isNotEmpty()) {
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
                                    .testTag("today_next_button"),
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
                                    .testTag("today_stop_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningCrimson)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.stopButton, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = { onReadAloud(items) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .testTag("today_read_aloud_button"),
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
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noVisitsMessage,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MutedInkText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(items) { idx, item ->
                        val isCurrentlyReading = isReadingQueue && idx == currentQueueIndex
                        val patient = patientMap[item.patientId]
                        val bg = when {
                            item.hasWarning -> WarningCrimsonBg
                            item.isFollowup -> FollowupAmberBg
                            else -> PureWhiteSurface
                        }
                        val borderCol = when {
                            isCurrentlyReading -> DeepForestGreen
                            item.hasWarning -> WarningCrimson
                            item.isFollowup -> FollowupAmber
                            else -> DeepForestGreen.copy(alpha = 0.25f)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPatient(item.patientId) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = bg),
                            border = BorderStroke(if (isCurrentlyReading || item.hasWarning) 2.5.dp else 1.dp, borderCol)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = when {
                                        item.hasWarning -> WarningCrimson
                                        item.isFollowup -> FollowupAmber
                                        else -> SoftMintContainer
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val icon = when {
                                            patient != null -> categoryIcon(patient.category)
                                            item.hasWarning -> Icons.Rounded.Warning
                                            item.isFollowup -> Icons.Rounded.EventAvailable
                                            else -> Icons.Rounded.CheckCircle
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = item.categoryName,
                                            tint = if (item.hasWarning || item.isFollowup) PureWhiteSurface else DeepForestGreen,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.patientName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = DeepInkText,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${item.categoryName} • ${item.reason}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MutedInkText
                                    )
                                }
                                SpeakerIconButton(
                                    onClick = { onSpeakText(item.spokenLine()) },
                                    contentDescription = strings.replayAudioLabel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
