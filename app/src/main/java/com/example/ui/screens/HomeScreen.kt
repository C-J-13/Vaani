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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.i18n.StringsRegistry
import com.example.lib.ScheduleHelper
import com.example.model.ActiveWarning
import com.example.model.VisitRecord
import com.example.ui.components.BannerChip
import com.example.ui.components.MicButton
import com.example.ui.components.SpeakerIconButton
import com.example.ui.components.WarningCard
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
import com.example.ui.theme.WarningCrimsonInk
import java.time.LocalDate

@Composable
fun HomeScreen(
    strings: AppStrings,
    visits: List<VisitRecord>,
    warnings: List<ActiveWarning>,
    showDemoBanner: Boolean,
    showTranslationBanner: Boolean,
    isRecording: Boolean,
    isSpeaking: Boolean,
    elapsedSeconds: Int,
    volumeLevel: Float,
    onDismissDemoBanner: () -> Unit,
    onDismissTranslationBanner: () -> Unit,
    onMicClick: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenTodayVisits: () -> Unit,
    onOpenLanguageSelect: () -> Unit,
    onOpenPatient: (String) -> Unit,
    onResolveWarning: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onOpenTypedFallback: () -> Unit
) {
    val today = LocalDate.now()
    val activeWarnings = warnings.filter { !it.resolved }
    val todayVisitsCount = visits.count { it.visitDate == today }
    val todayFollowupsCount = ScheduleHelper.pendingFollowupsForDate(today, visits).size

    Scaffold(
        containerColor = CreamBackground,
        bottomBar = {
            // Thumb-reachable bottom controls for one-handed operation
            Surface(
                color = CreamBackground,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickNavButton(
                            icon = Icons.Rounded.CalendarMonth,
                            label = strings.calendarButton,
                            tag = "quick_calendar_button",
                            onClick = onOpenCalendar,
                            modifier = Modifier.weight(1f)
                        )
                        QuickNavButton(
                            icon = Icons.Rounded.Today,
                            label = strings.todaysVisitsButton,
                            tag = "quick_today_button",
                            onClick = onOpenTodayVisits,
                            modifier = Modifier.weight(1f)
                        )
                        QuickNavButton(
                            icon = Icons.Rounded.Translate,
                            label = strings.languageButton,
                            tag = "quick_language_button",
                            onClick = onOpenLanguageSelect,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    TextButton(
                        onClick = onOpenTypedFallback,
                        modifier = Modifier.testTag("type_instead_link")
                    ) {
                        Text(
                            text = strings.typeInsteadLink,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInkText,
                            textDecoration = TextDecoration.Underline
                        )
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (showDemoBanner) {
                    item {
                        BannerChip(
                            text = strings.demoBanner,
                            dismissLabel = strings.dismissLabel,
                            onDismiss = onDismissDemoBanner,
                            containerColor = FollowupAmberBg,
                            contentColor = FollowupAmberInk
                        )
                    }
                }

                if (showTranslationBanner) {
                    item {
                        BannerChip(
                            text = strings.translationCheckBanner,
                            dismissLabel = strings.dismissLabel,
                            onDismiss = onDismissTranslationBanner,
                            containerColor = SoftMintContainer,
                            contentColor = DeepForestGreen
                        )
                    }
                }

                // 1. Greeting + Today's localized date
                item {
                    val dateStr = StringsRegistry.formatDateLocalized(today, strings)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.greetingNamaste,
                                style = MaterialTheme.typography.displaySmall,
                                color = DeepForestGreen,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MutedInkText
                            )
                        }
                        SpeakerIconButton(
                            onClick = { onSpeakText("${strings.greetingNamaste}. $dateStr") },
                            contentDescription = strings.replayAudioLabel
                        )
                    }
                }

                // 2. Red warning cards FIRST
                items(activeWarnings, key = { it.id }) { warning ->
                    WarningCard(
                        warning = warning,
                        strings = strings,
                        onCardClick = { onOpenPatient(warning.patientId) },
                        onResolveClick = { onResolveWarning(warning.id) },
                        onSpeakClick = { onSpeakText(strings.warningText(warning.warningType)) }
                    )
                }

                // 3. Huge circular Microphone Button in the centre
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.5.dp, DeepForestGreen.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp, horizontal = 16.dp),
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
                                onClick = onMicClick
                            )
                        }
                    }
                }

                // 4. Today's Summary as three big number tiles with icons
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryTile(
                            count = todayVisitsCount,
                            label = strings.visitsRecordedTile,
                            icon = Icons.Rounded.CheckCircle,
                            containerColor = SoftMintContainer,
                            accentColor = DeepForestGreen,
                            onClick = onOpenTodayVisits,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_visits")
                        )
                        SummaryTile(
                            count = todayFollowupsCount,
                            label = strings.followupsDueTile,
                            icon = Icons.Rounded.EventAvailable,
                            containerColor = FollowupAmberBg,
                            accentColor = FollowupAmber,
                            onClick = onOpenTodayVisits,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_followups")
                        )
                        SummaryTile(
                            count = activeWarnings.size,
                            label = strings.warningsTile,
                            icon = Icons.Rounded.Warning,
                            containerColor = if (activeWarnings.isNotEmpty()) WarningCrimsonBg else PureWhiteSurface,
                            accentColor = if (activeWarnings.isNotEmpty()) WarningCrimson else MutedInkText,
                            onClick = {
                                activeWarnings.firstOrNull()?.let { onOpenPatient(it.patientId) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_warnings")
                        )
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun SummaryTile(
    count: Int,
    label: String,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = count.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (accentColor == WarningCrimson) WarningCrimsonInk else DeepInkText
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = DeepInkText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickNavButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PureWhiteSurface,
            contentColor = DeepForestGreen
        ),
        border = BorderStroke(2.dp, DeepForestGreen),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DeepForestGreen,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DeepInkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
