package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TajweedRuleType
import com.example.data.model.TajweedSegment
import com.example.ui.theme.*

@Composable
fun TajweedAnnotatedText(
    textArabic: String,
    tajweedSegments: List<TajweedSegment>,
    fontSize: Float,
    showTajweedColors: Boolean,
    modifier: Modifier = Modifier,
    onSegmentClick: ((TajweedSegment) -> Unit)? = null
) {
    val defaultColor = MaterialTheme.colorScheme.onSurface

    val annotatedString = buildAnnotatedString {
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
                val ruleColor = when (segment.ruleType) {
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

                val fontWeight = if (segment.ruleType != TajweedRuleType.NONE) FontWeight.Bold else FontWeight.SemiBold

                pushStringAnnotation(tag = "SEGMENT_INDEX", annotation = index.toString())
                withStyle(
                    SpanStyle(
                        color = ruleColor,
                        fontSize = fontSize.sp,
                        fontWeight = fontWeight,
                        fontFamily = FontFamily.Serif
                    )
                ) {
                    append(segment.text)
                }
                pop()
            }
        }
    }

    val style = TextStyle(
        textAlign = TextAlign.Right,
        textDirection = TextDirection.Rtl,
        lineHeight = (fontSize * 1.75).sp
    )

    if (onSegmentClick != null && showTajweedColors && tajweedSegments.isNotEmpty()) {
        ClickableText(
            text = annotatedString,
            style = style,
            modifier = modifier.fillMaxWidth(),
            onClick = { offset ->
                annotatedString.getStringAnnotations(tag = "SEGMENT_INDEX", start = offset, end = offset)
                    .firstOrNull()?.let { annotation ->
                        val index = annotation.item.toIntOrNull() ?: return@let
                        if (index in tajweedSegments.indices) {
                            val segment = tajweedSegments[index]
                            if (segment.ruleType != TajweedRuleType.NONE) {
                                onSegmentClick(segment)
                            }
                        }
                    }
            }
        )
    } else {
        Text(
            text = annotatedString,
            style = style,
            modifier = modifier.fillMaxWidth()
        )
    }
}
