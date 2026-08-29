package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.model.TajweedRule
import com.example.data.model.TajweedRuleType
import com.example.data.model.TajweedSegment
import com.example.ui.theme.*

/**
 * Helper function to map TajweedRuleType to its canonical theme color.
 */
fun getTajweedColor(ruleType: TajweedRuleType, defaultColor: Color = Color(0xFF1B2624)): Color {
    return when (ruleType) {
        TajweedRuleType.MADD -> TajweedMadd
        TajweedRuleType.GHUNNAH -> TajweedGhunnah
        TajweedRuleType.IKHFA -> TajweedIkhfa
        TajweedRuleType.IDGHAM -> TajweedIdgham
        TajweedRuleType.IQLAB -> TajweedIqlab
        TajweedRuleType.QALQALAH -> TajweedQalqalah
        TajweedRuleType.TAFKHEEM -> TajweedTafkheem
        TajweedRuleType.SILENT -> TajweedSilent
        TajweedRuleType.NONE -> defaultColor
    }
}

/**
 * Comprehensive interactive Tajweed verse component.
 * Displays verse Arabic text with interactive segmented Tajweed rules,
 * quick visual rule badges, and animated contextual tooltips / overlays on top of the text.
 */
@Composable
fun InteractiveTajweedVerseView(
    textArabic: String,
    tajweedSegments: List<TajweedSegment>,
    fontSize: Float,
    showTajweedColors: Boolean,
    allTajweedRules: List<TajweedRule> = emptyList(),
    modifier: Modifier = Modifier,
    onOpenFullRuleGuide: ((TajweedRule) -> Unit)? = null,
    onAskAiGuidance: ((TajweedSegment) -> Unit)? = null,
    showRuleBadgesBar: Boolean = true
) {
    var selectedSegmentIndex by remember { mutableStateOf<Int?>(null) }
    var highlightedRuleType by remember { mutableStateOf<TajweedRuleType?>(null) }

    val defaultTextColor = MaterialTheme.colorScheme.onSurface
    val activeSegment = selectedSegmentIndex?.let { idx ->
        if (idx in tajweedSegments.indices) tajweedSegments[idx] else null
    }

    // Find full TajweedRule definition if available
    val activeRule = remember(activeSegment, allTajweedRules) {
        activeSegment?.let { seg ->
            allTajweedRules.firstOrNull { it.ruleType == seg.ruleType }
        }
    }

    // Extract unique Tajweed rules in this verse for the badge filter bar
    val uniqueRulesInVerse = remember(tajweedSegments) {
        tajweedSegments
            .filter { it.ruleType != TajweedRuleType.NONE }
            .map { it.ruleType }
            .distinct()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_tajweed_verse_view")
    ) {
        // Optional quick Tajweed badges bar for rules in this verse
        if (showTajweedColors && showRuleBadgesBar && uniqueRulesInVerse.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tajweed:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )

                uniqueRulesInVerse.forEach { ruleType ->
                    val color = getTajweedColor(ruleType, defaultTextColor)
                    val isHighlighted = highlightedRuleType == ruleType || activeSegment?.ruleType == ruleType
                    val ruleDef = allTajweedRules.firstOrNull { it.ruleType == ruleType }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isHighlighted) color.copy(alpha = 0.22f) else color.copy(alpha = 0.08f),
                        border = BorderStroke(
                            width = if (isHighlighted) 1.5.dp else 1.dp,
                            color = if (isHighlighted) color else color.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (highlightedRuleType == ruleType && selectedSegmentIndex != null) {
                                    highlightedRuleType = null
                                    selectedSegmentIndex = null
                                } else {
                                    highlightedRuleType = ruleType
                                    val firstMatch = tajweedSegments.indexOfFirst { it.ruleType == ruleType }
                                    if (firstMatch != -1) {
                                        selectedSegmentIndex = firstMatch
                                    }
                                }
                            }
                            .testTag("tajweed_rule_chip_${ruleType.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = ruleDef?.titleArabic ?: ruleType.arabicName,
                                fontFamily = FontFamily.Serif,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                            Text(
                                text = ruleType.displayName.substringBefore(" ("),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (isHighlighted) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Relative Box container for Arabic Text and Floating Visual Overlay Tooltip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            // Arabic Text with interactive segments
            TajweedClickableArabicText(
                textArabic = textArabic,
                tajweedSegments = tajweedSegments,
                fontSize = fontSize,
                showTajweedColors = showTajweedColors,
                selectedSegmentIndex = selectedSegmentIndex,
                highlightedRuleType = highlightedRuleType,
                defaultColor = defaultTextColor,
                onSegmentSelected = { idx ->
                    if (selectedSegmentIndex == idx) {
                        selectedSegmentIndex = null
                        highlightedRuleType = null
                    } else {
                        selectedSegmentIndex = idx
                        val seg = tajweedSegments.getOrNull(idx)
                        highlightedRuleType = seg?.ruleType
                    }
                }
            )

            // Animated Visual Tooltip Overlay on top of the text
            androidx.compose.animation.AnimatedVisibility(
                visible = activeSegment != null && activeSegment.ruleType != TajweedRuleType.NONE && showTajweedColors,
                enter = fadeIn(animationSpec = tween(200)) + expandVertically(expandFrom = Alignment.Top, animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                if (activeSegment != null) {
                    TajweedRuleOverlayTooltipCard(
                        segment = activeSegment,
                        ruleDef = activeRule,
                        onDismiss = {
                            selectedSegmentIndex = null
                            highlightedRuleType = null
                        },
                        onOpenFullGuide = {
                            if (activeRule != null && onOpenFullRuleGuide != null) {
                                onOpenFullRuleGuide(activeRule)
                            }
                        },
                        onAskAiGuidance = if (onAskAiGuidance != null) {
                            {
                                onAskAiGuidance(activeSegment)
                            }
                        } else null
                    )
                }
            }
        }
    }
}

/**
 * Renders the Arabic text as clickable styled spans with interactive highlight indicator.
 */
@Composable
private fun TajweedClickableArabicText(
    textArabic: String,
    tajweedSegments: List<TajweedSegment>,
    fontSize: Float,
    showTajweedColors: Boolean,
    selectedSegmentIndex: Int?,
    highlightedRuleType: TajweedRuleType?,
    defaultColor: Color,
    onSegmentSelected: (Int) -> Unit
) {
    val annotatedString = remember(textArabic, tajweedSegments, showTajweedColors, selectedSegmentIndex, highlightedRuleType, fontSize, defaultColor) {
        buildAnnotatedString {
            if (!showTajweedColors || tajweedSegments.isEmpty()) {
                withStyle(
                    SpanStyle(
                        color = defaultColor,
                        fontSize = fontSize.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Serif
                    )
                ) {
                    append(textArabic)
                }
            } else {
                tajweedSegments.forEachIndexed { index, segment ->
                    val isRuleActive = segment.ruleType != TajweedRuleType.NONE
                    val isSelected = selectedSegmentIndex == index
                    val isTypeHighlighted = highlightedRuleType != null && segment.ruleType == highlightedRuleType

                    val baseColor = getTajweedColor(segment.ruleType, defaultColor)
                    val ruleColor = if (isTypeHighlighted || isSelected) {
                        baseColor
                    } else if (highlightedRuleType != null && segment.ruleType != highlightedRuleType) {
                        baseColor.copy(alpha = 0.4f)
                    } else {
                        baseColor
                    }

                    val backgroundColor = when {
                        isSelected -> baseColor.copy(alpha = 0.22f)
                        isTypeHighlighted -> baseColor.copy(alpha = 0.12f)
                        else -> Color.Transparent
                    }

                    val fontWeight = when {
                        isSelected -> FontWeight.ExtraBold
                        isRuleActive -> FontWeight.Bold
                        else -> FontWeight.SemiBold
                    }

                    pushStringAnnotation(tag = "SEGMENT_INDEX", annotation = index.toString())
                    withStyle(
                        SpanStyle(
                            color = ruleColor,
                            fontSize = fontSize.sp,
                            fontWeight = fontWeight,
                            fontFamily = FontFamily.Serif,
                            background = backgroundColor
                        )
                    ) {
                        append(segment.text)
                    }
                    pop()
                }
            }
        }
    }

    val textStyle = TextStyle(
        textAlign = TextAlign.Right,
        textDirection = TextDirection.Rtl,
        lineHeight = (fontSize * 1.75).sp
    )

    if (showTajweedColors && tajweedSegments.isNotEmpty()) {
        androidx.compose.foundation.text.ClickableText(
            text = annotatedString,
            style = textStyle,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tajweed_arabic_text_clickable"),
            onClick = { offset ->
                annotatedString.getStringAnnotations(tag = "SEGMENT_INDEX", start = offset, end = offset)
                    .firstOrNull()?.let { annotation ->
                        val index = annotation.item.toIntOrNull() ?: return@let
                        if (index in tajweedSegments.indices) {
                            val segment = tajweedSegments[index]
                            if (segment.ruleType != TajweedRuleType.NONE) {
                                onSegmentSelected(index)
                            }
                        }
                    }
            }
        )
    } else {
        Text(
            text = annotatedString,
            style = textStyle,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Visual Tooltip / Overlay Card positioned over the Arabic text displaying interactive Tajweed rule guidance.
 */
@Composable
fun TajweedRuleOverlayTooltipCard(
    segment: TajweedSegment,
    ruleDef: TajweedRule?,
    onDismiss: () -> Unit,
    onOpenFullGuide: () -> Unit,
    onAskAiGuidance: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ruleColor = getTajweedColor(segment.ruleType)
    val ruleNameArabic = ruleDef?.titleArabic ?: segment.ruleType.arabicName
    val ruleNameEnglish = ruleDef?.titleEnglish ?: segment.ruleType.displayName
    val durationText = ruleDef?.durationCounts ?: when (segment.ruleType) {
        TajweedRuleType.MADD -> "4 to 6 Harakāt"
        TajweedRuleType.GHUNNAH -> "2 Harakāt"
        TajweedRuleType.IKHFA -> "2 Harakāt"
        TajweedRuleType.IDGHAM -> "2 Harakāt (with Ghunnah)"
        TajweedRuleType.IQLAB -> "2 Harakāt"
        TajweedRuleType.QALQALAH -> "Echo / Bounce on letter"
        TajweedRuleType.TAFKHEEM -> "Heavy / Elevated letter"
        TajweedRuleType.SILENT -> "Silent / Connect to next"
        TajweedRuleType.NONE -> "Normal"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(16.dp))
            .testTag("tajweed_rule_tooltip_overlay"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        border = BorderStroke(1.5.dp, ruleColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Rule Arabic Calligraphy + Rule English Title + Dismiss Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(ruleColor)
                    )

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ruleNameArabic,
                                fontFamily = FontFamily.Serif,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = ruleColor
                            )
                            Text(
                                text = "•",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = ruleNameEnglish.substringBefore(" ("),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (ruleDef != null) {
                            Text(
                                text = ruleDef.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("close_tajweed_tooltip")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss Tajweed Overlay",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Highlighted Segment Calligraphy Preview & Duration Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ruleColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, ruleColor.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Duration badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ruleColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = durationText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Segment Arabic Calligraphy
                    Text(
                        text = segment.text.trim(),
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ruleColor
                    )
                }
            }

            // Note / Explanation
            val explanationText = when {
                segment.note.isNotEmpty() -> segment.note
                ruleDef != null -> ruleDef.description
                else -> segment.ruleType.displayName
            }

            Text(
                text = explanationText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 18.sp
            )

            // Makhraj / Pronunciation Hint if available
            if (ruleDef != null && ruleDef.makhrajTip.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Emerald50,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = Emerald800,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ruleDef.makhrajTip,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = Emerald900,
                            maxLines = 2
                        )
                    }
                }
            }

            // Action Row: Ask AI Coach & Full Rule Deep-dive button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onAskAiGuidance != null) {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onAskAiGuidance()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = GoldLight.copy(alpha = 0.25f),
                            contentColor = GoldDark
                        ),
                        modifier = Modifier.testTag("tajweed_ask_ai_overlay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "AI Phonetics ✦",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldDark
                        )
                    }
                }

                if (ruleDef != null) {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onOpenFullGuide()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ruleColor.copy(alpha = 0.15f),
                            contentColor = ruleColor
                        ),
                        modifier = Modifier.testTag("tajweed_view_full_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Rule Guide",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
