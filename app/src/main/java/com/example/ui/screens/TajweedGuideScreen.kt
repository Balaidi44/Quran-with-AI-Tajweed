package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.RecordVoiceOver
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
import com.example.data.model.TajweedRule
import com.example.data.model.TajweedRuleType
import com.example.ui.QuranViewModel
import com.example.ui.components.TajweedColorBadge
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedGuideScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCategory by viewModel.selectedTajweedCategory.collectAsState()
    val allRules = viewModel.allTajweedRules

    val categories = listOf("All", "Madd Rules", "Nun Sakinah & Tanween", "Meem Sakinah", "Qalqalah & Echo", "Characteristics")

    val filteredRules = if (selectedCategory == "All") {
        allRules
    } else {
        allRules.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // Hero Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Emerald800,
                tonalElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Emerald900, Emerald700)))
                        .padding(18.dp)
                ) {
                    Column {
                        Text(
                            text = "أَحْكَامُ التَّجْوِيدِ",
                            fontFamily = FontFamily.Serif,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tajweed Rules & Articulation Guide",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Master precise Quranic pronunciation, mouth articulation points (Makharij), and melodic recitation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Emerald100
                        )
                    }
                }
            }
        }

        // Color Legend Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color Legend & Notation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald800
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        TajweedColorBadge("Madd (Elongation)", "المد", TajweedMadd)
                    }
                    item {
                        TajweedColorBadge("Ghunnah (Nasal)", "الغنة", TajweedGhunnah)
                    }
                    item {
                        TajweedColorBadge("Ikhfa (Hiding)", "الإخفاء", TajweedIkhfa)
                    }
                    item {
                        TajweedColorBadge("Idgham (Merging)", "الإدغام", TajweedIdgham)
                    }
                    item {
                        TajweedColorBadge("Iqlab (Conversion)", "الإقلاب", TajweedIqlab)
                    }
                    item {
                        TajweedColorBadge("Qalqalah (Echo)", "القلقلة", TajweedQalqalah)
                    }
                    item {
                        TajweedColorBadge("Tafkheem (Heavy)", "التفخيم", TajweedTafkheem)
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { viewModel.selectTajweedCategory(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald700,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Tajweed Rule Cards
        items(filteredRules) { rule ->
            val ruleColor = when (rule.ruleType) {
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

            TajweedRuleCard(
                rule = rule,
                ruleColor = ruleColor,
                onClick = { viewModel.selectTajweedRule(rule) }
            )
        }
    }
}

@Composable
fun TajweedRuleCard(
    rule: TajweedRule,
    ruleColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("tajweed_rule_${rule.ruleType.name}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, ruleColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(ruleColor)
                    )

                    Column {
                        Text(
                            text = rule.titleEnglish,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = rule.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = rule.titleArabic,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ruleColor
                )
            }

            // Description
            Text(
                text = rule.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Applicable Letters pill & Duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ruleColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Letters: ${rule.letters}",
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ruleColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Emerald50
                ) {
                    Text(
                        text = rule.durationCounts,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald900,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Quick Example Pill
            if (rule.examples.isNotEmpty()) {
                val firstExample = rule.examples.first()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Example: ${firstExample.transliteration}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = firstExample.surahRef,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = firstExample.arabicText,
                            fontFamily = FontFamily.Serif,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ruleColor
                        )
                    }
                }
            }

            // Tap to view full guide
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View Articulation & Details",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald700,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Emerald700,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
