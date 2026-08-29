package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TajweedAiGuidance
import com.example.data.model.TajweedAiUiState
import com.example.data.model.TajweedRuleType
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedAiGuidanceSheet(
    state: TajweedAiUiState,
    onDismiss: () -> Unit,
    onAskFollowUp: (String, TajweedRuleType?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is TajweedAiUiState.Idle) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = modifier.testTag("tajweed_ai_guidance_sheet")
    ) {
        when (state) {
            is TajweedAiUiState.Loading -> {
                TajweedAiLoadingContent(
                    ruleName = state.ruleName,
                    contextWord = state.contextWord,
                    onDismiss = onDismiss
                )
            }
            is TajweedAiUiState.Success -> {
                TajweedAiSuccessContent(
                    guidance = state.guidance,
                    onDismiss = onDismiss,
                    onAskFollowUp = { question ->
                        onAskFollowUp(question, state.guidance.ruleType)
                    }
                )
            }
            is TajweedAiUiState.Error -> {
                if (state.fallbackGuidance != null) {
                    TajweedAiSuccessContent(
                        guidance = state.fallbackGuidance,
                        onDismiss = onDismiss,
                        onAskFollowUp = { question ->
                            onAskFollowUp(question, state.fallbackGuidance.ruleType)
                        },
                        warningMessage = state.message
                    )
                } else {
                    TajweedAiErrorContent(
                        message = state.message,
                        onDismiss = onDismiss
                    )
                }
            }
            TajweedAiUiState.Idle -> {}
        }
    }
}

@Composable
private fun TajweedAiLoadingContent(
    ruleName: String,
    contextWord: String?,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = GoldPrimary
                )
                Text(
                    text = "Gemini Tajweed AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Emerald900
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        CircularProgressIndicator(
            color = Emerald700,
            strokeWidth = 3.dp,
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Analyzing Phonetics & Articulation...",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Emerald800
        )

        Text(
            text = "Generating real-time Quranic Tajweed guidance for $ruleName" +
                    if (!contextWord.isNullOrBlank()) " on '$contextWord'" else "",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TajweedAiSuccessContent(
    guidance: TajweedAiGuidance,
    onDismiss: () -> Unit,
    onAskFollowUp: (String, TajweedRuleType?) -> Unit,
    warningMessage: String? = null
) {
    var followUpQuery by remember { mutableStateOf("") }
    val ruleColor = when (guidance.ruleType) {
        TajweedRuleType.MADD -> TajweedMadd
        TajweedRuleType.GHUNNAH -> TajweedGhunnah
        TajweedRuleType.IKHFA -> TajweedIkhfa
        TajweedRuleType.IDGHAM -> TajweedIdgham
        TajweedRuleType.IQLAB -> TajweedIqlab
        TajweedRuleType.QALQALAH -> TajweedQalqalah
        TajweedRuleType.TAFKHEEM -> TajweedTafkheem
        TajweedRuleType.SILENT -> TajweedSilent
        TajweedRuleType.NONE -> Emerald700
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldLight.copy(alpha = 0.25f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (guidance.isAiGenerated) "Gemini AI Tajweed Coach" else "Tajweed Phonetics Engine",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldDark
                            )
                        }
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }
        }

        // Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Emerald900,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Emerald900, Emerald800)))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = guidance.ruleName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (!guidance.arabicContext.isNullOrBlank()) {
                                    Text(
                                        text = "Analyzed Context: ${guidance.arabicContext}",
                                        fontFamily = FontFamily.Serif,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight
                                    )
                                }
                            }

                            Text(
                                text = guidance.arabicName,
                                fontFamily = FontFamily.Serif,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldLight
                            )
                        }

                        if (guidance.timingAndDuration.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Duration: ${guidance.timingAndDuration}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Warning or note banner if any
        if (warningMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Note: Serving verified offline Tajweed knowledge base ($warningMessage)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // 1. Real-time Explanation
        item {
            TajweedAiSectionCard(
                title = "Rule Explanation",
                icon = Icons.Rounded.MenuBook,
                iconColor = Emerald800
            ) {
                Text(
                    text = guidance.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp
                )
            }
        }

        // 2. Phonetic & Mouth/Tongue Placement (Makhraj)
        item {
            TajweedAiSectionCard(
                title = "Phonetic & Articulation Placement (المخرج والصفة)",
                icon = Icons.Rounded.RecordVoiceOver,
                iconColor = ruleColor
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (guidance.makhrajPoint.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ruleColor.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Articulation Point (Makhraj):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ruleColor
                                )
                                Text(
                                    text = guidance.makhrajPoint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Text(
                        text = guidance.phoneticGuidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // 3. Common Mistakes
        if (guidance.commonMistakes.isNotEmpty()) {
            item {
                TajweedAiSectionCard(
                    title = "Common Mistakes to Avoid",
                    icon = Icons.Rounded.WarningAmber,
                    iconColor = Color(0xFFC05621)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        guidance.commonMistakes.forEach { mistake ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC05621)
                                )
                                Text(
                                    text = mistake,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Practice Drill
        if (guidance.practiceDrill.isNotBlank()) {
            item {
                TajweedAiSectionCard(
                    title = "Practice Drill & Mnemonic",
                    icon = Icons.Rounded.FitnessCenter,
                    iconColor = Emerald700
                ) {
                    Text(
                        text = guidance.practiceDrill,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Emerald900,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 5. Follow-Up Question with Gemini
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ask Gemini AI Tajweed Coach",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald800
                    )
                    OutlinedTextField(
                        value = followUpQuery,
                        onValueChange = { followUpQuery = it },
                        placeholder = { Text("e.g., How do I pronounce the Ghunnah before letter Qaf?") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (followUpQuery.isNotBlank()) {
                                        onAskFollowUp(followUpQuery, guidance.ruleType)
                                        followUpQuery = ""
                                    }
                                },
                                enabled = followUpQuery.isNotBlank()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "Send",
                                    tint = if (followUpQuery.isNotBlank()) Emerald700 else Color.Gray
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Emerald700,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        singleLine = false,
                        maxLines = 3
                    )
                }
            }
        }
    }
}

@Composable
private fun TajweedAiErrorContent(
    message: String,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = "Could Not Fetch AI Guidance",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = Emerald700)
        ) {
            Text("Close")
        }
    }
}

@Composable
private fun TajweedAiSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald800
                )
            }
            content()
        }
    }
}
