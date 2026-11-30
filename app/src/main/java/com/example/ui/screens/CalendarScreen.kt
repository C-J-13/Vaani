package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.i18n.StringsRegistry
import com.example.lib.ScheduleHelper
import com.example.model.ActiveWarning
import com.example.model.VisitRecord
import com.example.ui.components.DayCell
import com.example.ui.components.MicButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DeepInkText
import com.example.ui.theme.MutedInkText
import com.example.ui.theme.PureWhiteSurface
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    strings: AppStrings,
    visits: List<VisitRecord>,
    warnings: List<ActiveWarning>,
    isRecording: Boolean,
    isSpeaking: Boolean,
    elapsedSeconds: Int,
    volumeLevel: Float,
    onBack: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onMicClick: () -> Unit
) {
    val today = LocalDate.now()
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }

    Scaffold(
        containerColor = CreamBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamBackground),
                title = {
                    Text(
                        text = strings.calendarButton,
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
                            .testTag("calendar_back_button")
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
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Month header with big 64dp Prev / Next arrows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { currentMonth = currentMonth.minusMonths(1) },
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("prev_month_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhiteSurface,
                            contentColor = DeepForestGreen
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = StringsRegistry.formatMonthYear(
                            currentMonth.year,
                            currentMonth.monthValue,
                            strings
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepInkText,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = { currentMonth = currentMonth.plusMonths(1) },
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("next_month_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhiteSurface,
                            contentColor = DeepForestGreen
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Weekday header (Mon..Sun)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    strings.weekdaysShort.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInkText,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Monthly grid
                val firstOfMonth = currentMonth.atDay(1)
                val leadingEmpty = firstOfMonth.dayOfWeek.value - 1 // Monday=1 -> 0
                val daysInMonth = currentMonth.lengthOfMonth()
                val totalSlots = leadingEmpty + daysInMonth
                val rows = (totalSlots + 6) / 7

                for (rowIdx in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val slot = rowIdx * 7 + colIdx
                            val dayNum = slot - leadingEmpty + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = currentMonth.atDay(dayNum)
                                val dayVisits = visits.count { it.visitDate == date }
                                val dayFollowups = if (!date.isBefore(today)) {
                                    ScheduleHelper.pendingFollowupsForDate(date, visits).size
                                } else {
                                    0
                                }
                                val dayWarning = warnings.any { it.date == date }
                                DayCell(
                                    dayNumber = dayNum,
                                    visitCount = dayVisits,
                                    followupCount = dayFollowups,
                                    hasWarning = dayWarning,
                                    isToday = date == today,
                                    onClick = { onSelectDate(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
