package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crib
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NoFood
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PregnantWoman
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Sick
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.model.ActiveWarning
import com.example.model.PatientCategory
import com.example.model.SymptomKey
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DeepInkText
import com.example.ui.theme.FollowupAmber
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftMintContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WarningCrimsonBg
import com.example.ui.theme.WarningCrimsonInk

fun isReducedMotionEnabled(context: Context): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return scale == 0f
}

fun categoryIcon(category: PatientCategory): ImageVector = when (category) {
    PatientCategory.PREGNANCY -> Icons.Rounded.PregnantWoman
    PatientCategory.NEWBORN -> Icons.Rounded.Crib
    PatientCategory.CHILD -> Icons.Rounded.ChildCare
    PatientCategory.TB -> Icons.Rounded.Air
    PatientCategory.BP_DIABETES -> Icons.Rounded.MonitorHeart
    PatientCategory.OTHER -> Icons.Rounded.Person
}

fun symptomIcon(key: SymptomKey?): ImageVector = when (key) {
    SymptomKey.SWELLING_FEET, SymptomKey.SWELLING_FACE_HANDS -> Icons.Rounded.AccessibilityNew
    SymptomKey.HEADACHE_SEVERE, SymptomKey.HEADACHE -> Icons.Rounded.Psychology
    SymptomKey.BLURRED_VISION -> Icons.Rounded.VisibilityOff
    SymptomKey.BLEEDING, SymptomKey.COUGH_WITH_BLOOD -> Icons.Rounded.WaterDrop
    SymptomKey.REDUCED_BABY_MOVEMENT -> Icons.Rounded.Favorite
    SymptomKey.FEVER, SymptomKey.FEVER_OVER_3_DAYS -> Icons.Rounded.Thermostat
    SymptomKey.NOT_FEEDING -> Icons.Rounded.NoFood
    SymptomKey.FAST_BREATHING, SymptomKey.COUGH -> Icons.Rounded.Air
    SymptomKey.YELLOW_SKIN -> Icons.Rounded.Warning
    SymptomKey.MISSED_VACCINATION -> Icons.Rounded.Vaccines
    SymptomKey.DIARRHOEA_SEVERE, SymptomKey.VOMITING, SymptomKey.ABDOMINAL_PAIN -> Icons.Rounded.Sick
    SymptomKey.MISSED_MEDICINE_DOSES -> Icons.Rounded.Medication
    SymptomKey.WEAKNESS -> Icons.Rounded.BatteryAlert
    null -> Icons.Rounded.Healing
}

@Composable
fun SpeakerIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = DeepForestGreen
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun BannerChip(
    text: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dismiss_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = dismissLabel,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun WarningCard(
    warning: ActiveWarning,
    strings: AppStrings,
    onCardClick: () -> Unit,
    onResolveClick: () -> Unit,
    onSpeakClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = strings.warningText(warning.warningType)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("warning_card_${warning.id}")
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = WarningCrimsonBg),
        border = BorderStroke(2.5.dp, WarningCrimson)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = WarningCrimson,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = strings.warningsTile,
                            tint = PureWhiteSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = warning.patientName,
                        style = MaterialTheme.typography.titleLarge,
                        color = WarningCrimsonInk,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.categoryLabel(warning.category),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarningCrimsonInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                SpeakerIconButton(
                    onClick = onSpeakClick,
                    contentDescription = strings.replayAudioLabel,
                    tint = WarningCrimsonInk
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = WarningCrimsonInk,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onResolveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .testTag("resolve_warning_${warning.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarningCrimson,
                    contentColor = PureWhiteSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalHospital,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = strings.doneReferredButton,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun DayCell(
    dayNumber: Int,
    visitCount: Int,
    followupCount: Int,
    hasWarning: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isToday -> SoftMintContainer
        else -> PureWhiteSurface
    }
    val border = when {
        isToday -> BorderStroke(2.5.dp, DeepForestGreen)
        hasWarning -> BorderStroke(1.5.dp, WarningCrimson)
        else -> BorderStroke(1.dp, Color(0xFFD6D3C9))
    }

    val badgeCount = visitCount + followupCount

    Surface(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "Day $dayNumber, $badgeCount items"
            }
            .testTag("calendar_day_$dayNumber"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border
    ) {
        Box(modifier = Modifier.padding(4.dp)) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 19.sp,
                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (isToday) DeepForestGreen else DeepInkText,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 2.dp)
            )

            if (hasWarning) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(WarningCrimson)
                )
            }

            if (badgeCount > 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    color = if (followupCount > 0 && visitCount == 0) FollowupAmber else DeepForestGreen,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = PureWhiteSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
