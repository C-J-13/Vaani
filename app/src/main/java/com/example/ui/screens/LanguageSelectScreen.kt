package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.i18n.LanguageInfo
import com.example.i18n.MAIN_LANGUAGES
import com.example.i18n.MORE_LANGUAGES
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DeepInkText
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftMintContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WarningCrimsonBg
import com.example.ui.theme.fontFamilyForLanguage

@Composable
fun LanguageSelectScreen(
    selectedCode: String,
    strings: AppStrings,
    isTranslating: Boolean,
    translationError: String?,
    onSelectLanguage: (String) -> Unit
) {
    var showMore by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CreamBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = DeepForestGreen,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = strings.chooseLanguageTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = DeepInkText,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (translationError != null) {
                    Surface(
                        color = WarningCrimsonBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, WarningCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = translationError,
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarningCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(MAIN_LANGUAGES, key = { it.code }) { lang ->
                        LanguageButtonTile(
                            lang = lang,
                            isSelected = lang.code == selectedCode,
                            enabled = !isTranslating,
                            onClick = { onSelectLanguage(lang.code) }
                        )
                    }

                    item(span = { GridItemSpan(2) }) {
                        OutlinedButton(
                            onClick = { showMore = !showMore },
                            enabled = !isTranslating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .testTag("more_languages_button"),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(2.dp, DeepForestGreen)
                        ) {
                            Icon(
                                imageVector = if (showMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = DeepForestGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (showMore) strings.lessLanguagesButton else strings.moreLanguagesButton,
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepForestGreen
                            )
                        }
                    }

                    if (showMore) {
                        items(MORE_LANGUAGES, key = { it.code }) { lang ->
                            LanguageButtonTile(
                                lang = lang,
                                isSelected = lang.code == selectedCode,
                                enabled = !isTranslating,
                                onClick = { onSelectLanguage(lang.code) }
                            )
                        }
                    }
                }
            }

            if (isTranslating) {
                Surface(
                    color = DeepInkText.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = PureWhiteSurface,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = DeepForestGreen,
                                    modifier = Modifier.size(56.dp),
                                    strokeWidth = 5.dp
                                )
                                Text(
                                    text = strings.translatingLanguage,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DeepInkText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageButtonTile(
    lang: LanguageInfo,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val fontFamily = fontFamilyForLanguage(lang.code)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .testTag("lang_btn_${lang.code}"),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) SoftMintContainer else PureWhiteSurface,
            contentColor = DeepInkText
        ),
        border = BorderStroke(
            width = if (isSelected) 3.dp else 1.5.dp,
            color = if (isSelected) DeepForestGreen else DeepForestGreen.copy(alpha = 0.35f)
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = DeepForestGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = lang.nativeName,
                fontFamily = fontFamily,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = DeepInkText,
                textAlign = TextAlign.Center
            )
        }
    }
}
