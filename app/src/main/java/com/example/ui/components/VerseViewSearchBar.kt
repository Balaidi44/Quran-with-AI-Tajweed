package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.model.AyahEntity
import com.example.data.model.Surah
import com.example.ui.theme.*

enum class ReaderSearchScope {
    CURRENT_SURAH,
    ALL_SURAHS_AND_VERSES
}

/**
 * Top Search Bar component for the Verse View / Surah Reader.
 * Enables quick Surah switching, keyword searching within the current verse list,
 * full-Quran keyword search, and direct Ayah jumps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseViewSearchBar(
    currentSurah: Surah,
    allSurahs: List<Surah>,
    versesInCurrentSurah: List<Ayah>,
    globalMatchingAyahs: List<AyahEntity>,
    globalMatchingSurahs: List<Surah>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchScope: ReaderSearchScope,
    onSearchScopeChange: (ReaderSearchScope) -> Unit,
    onJumpToAyahInCurrentSurah: (Int) -> Unit,
    onSelectOtherSurah: (Surah, Int) -> Unit,
    onPlayAyah: (AyahEntity) -> Unit,
    currentMatchIndex: Int = 0,
    matchingAyahsInCurrentSurah: List<Ayah> = emptyList(),
    onNavigateMatch: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isSurahPickerOpen by remember { mutableStateOf(false) }
    var isExpandedResultsOpen by remember { mutableStateOf(false) }

    // Popular Quranic search keywords
    val suggestedKeywords = listOf(
        "Mercy" to "رحمة",
        "Light" to "نور",
        "Patience" to "صبر",
        "Paradise" to "جنة",
        "Peace" to "سلام",
        "Forgiveness" to "مغفرة"
    )

    // Check if query is a pure number for direct Ayah jump
    val numericQuery = searchQuery.trim().toIntOrNull()
    val isNumberWithinCurrentSurah = numericQuery != null && numericQuery in 1..currentSurah.versesCount

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("verse_view_search_bar_container"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, Emerald700.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Main Search Input Row with Surah Quick Switcher Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        onSearchQueryChange(it)
                        if (it.isNotBlank()) {
                            isExpandedResultsOpen = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("verse_search_text_input"),
                    placeholder = {
                        Text(
                            text = if (searchScope == ReaderSearchScope.CURRENT_SURAH) {
                                "Search keywords in Surah ${currentSurah.nameEnglish}..."
                            } else {
                                "Search all Surahs, Ayahs, or keywords..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Emerald700,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onSearchQueryChange("")
                                    isExpandedResultsOpen = false
                                },
                                modifier = Modifier.testTag("clear_verse_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear Search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Emerald700,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                )

                // Quick Surah Selector Button
                FilledTonalButton(
                    onClick = { isSurahPickerOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Emerald50,
                        contentColor = Emerald800
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("open_surah_picker_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Emerald700
                        )
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "Surah ${currentSurah.number}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald900,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Switch ▾",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald700,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Scope Selector Row & Direct Jump Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Scope Filter Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = searchScope == ReaderSearchScope.CURRENT_SURAH,
                        onClick = { onSearchScopeChange(ReaderSearchScope.CURRENT_SURAH) },
                        label = {
                            Text(
                                text = "In ${currentSurah.nameEnglish}",
                                fontSize = 11.sp,
                                fontWeight = if (searchScope == ReaderSearchScope.CURRENT_SURAH) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald700,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("scope_current_surah_chip")
                    )

                    FilterChip(
                        selected = searchScope == ReaderSearchScope.ALL_SURAHS_AND_VERSES,
                        onClick = { onSearchScopeChange(ReaderSearchScope.ALL_SURAHS_AND_VERSES) },
                        label = {
                            Text(
                                text = "All 114 Surahs",
                                fontSize = 11.sp,
                                fontWeight = if (searchScope == ReaderSearchScope.ALL_SURAHS_AND_VERSES) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald700,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("scope_all_surahs_chip")
                    )
                }

                // If pure number entered, direct jump button
                if (isNumberWithinCurrentSurah && numericQuery != null) {
                    FilledTonalButton(
                        onClick = {
                            onJumpToAyahInCurrentSurah(numericQuery)
                            focusManager.clearFocus()
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = GoldPrimary.copy(alpha = 0.2f),
                            contentColor = GoldDark
                        ),
                        modifier = Modifier.testTag("jump_to_ayah_${numericQuery}_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NearMe,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Jump to Ayah $numericQuery",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Keyword Suggestion Chips when search query is empty
            if (searchQuery.isEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            text = "Suggestions:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    items(suggestedKeywords) { (english, arabic) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable {
                                    onSearchQueryChange(english)
                                    isExpandedResultsOpen = true
                                }
                                .testTag("suggested_keyword_$english")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = arabic,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.sp,
                                    color = Emerald700,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = english,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // In-Surah Match Banner & Stepper Navigation
            if (searchQuery.isNotEmpty() && searchScope == ReaderSearchScope.CURRENT_SURAH) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (matchingAyahsInCurrentSurah.isNotEmpty()) Emerald50 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (matchingAyahsInCurrentSurah.isNotEmpty()) Emerald700.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (matchingAyahsInCurrentSurah.isNotEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = if (matchingAyahsInCurrentSurah.isNotEmpty()) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (matchingAyahsInCurrentSurah.isNotEmpty()) {
                                        "${matchingAyahsInCurrentSurah.size} Ayah${if (matchingAyahsInCurrentSurah.size > 1) "s" else ""} found in Surah ${currentSurah.nameEnglish}"
                                    } else {
                                        "No matches found in Surah ${currentSurah.nameEnglish}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (matchingAyahsInCurrentSurah.isNotEmpty()) Emerald900 else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Stepper Prev/Next navigation if matches exist
                            if (matchingAyahsInCurrentSurah.isNotEmpty() && onNavigateMatch != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = { onNavigateMatch(-1) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("prev_verse_match_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = "Previous Match",
                                            tint = Emerald700,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigateMatch(1) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("next_verse_match_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Next Match",
                                            tint = Emerald700,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Badges to jump directly to each matching Ayah
                        if (matchingAyahsInCurrentSurah.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    Text(
                                        text = "Jump to:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald800,
                                        fontSize = 11.sp
                                    )
                                }
                                items(matchingAyahsInCurrentSurah) { ayah ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Emerald700,
                                        modifier = Modifier
                                            .clickable {
                                                onJumpToAyahInCurrentSurah(ayah.ayahNumber)
                                                focusManager.clearFocus()
                                            }
                                            .testTag("jump_match_chip_${ayah.ayahNumber}")
                                    ) {
                                        Text(
                                            text = "Ayah ${ayah.ayahNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // Suggest switching to All Surahs
                            TextButton(
                                onClick = { onSearchScopeChange(ReaderSearchScope.ALL_SURAHS_AND_VERSES) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = "Search in all 114 Surahs instead →",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald700
                                )
                            }
                        }
                    }
                }
            }

            // Results dropdown list when searching Across All Surahs & Verses
            if (searchQuery.isNotEmpty() && searchScope == ReaderSearchScope.ALL_SURAHS_AND_VERSES) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Matching Surahs Header & Chips
                    if (globalMatchingSurahs.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Matching Surahs (${globalMatchingSurahs.size}):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald800
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(globalMatchingSurahs) { surahItem ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Emerald700,
                                        modifier = Modifier
                                            .clickable {
                                                onSelectOtherSurah(surahItem, 1)
                                                focusManager.clearFocus()
                                            }
                                            .testTag("search_matching_surah_${surahItem.number}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${surahItem.number}. ${surahItem.nameEnglish}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = surahItem.nameArabic,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 12.sp,
                                                color = GoldLight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Matching Verses Section
                    Text(
                        text = "Matching Verses (${globalMatchingAyahs.size}):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (globalMatchingAyahs.isEmpty() && globalMatchingSurahs.isEmpty()) {
                        Text(
                            text = "No matching verses found across the Quran for \"$searchQuery\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontStyle = FontStyle.Italic
                        )
                    } else {
                        // Display top 5 live results in dropdown card
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            globalMatchingAyahs.take(4).forEach { ayahEntity ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val targetSurah = allSurahs.firstOrNull { it.number == ayahEntity.surahNumber }
                                                ?: currentSurah
                                            onSelectOtherSurah(targetSurah, ayahEntity.ayahNumber)
                                            focusManager.clearFocus()
                                        }
                                        .testTag("search_verse_match_${ayahEntity.surahNumber}_${ayahEntity.ayahNumber}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Emerald700
                                                ) {
                                                    Text(
                                                        text = "${ayahEntity.surahNumber}:${ayahEntity.ayahNumber}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "Surah ${ayahEntity.surahNameEnglish}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Emerald900
                                                )
                                            }

                                            Text(
                                                text = ayahEntity.translation,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        IconButton(
                                            onClick = { onPlayAyah(ayahEntity) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayCircle,
                                                contentDescription = "Play",
                                                tint = Emerald700,
                                                modifier = Modifier.size(24.dp)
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

    // Modal Sheet for Quick Surah Picker
    if (isSurahPickerOpen) {
        QuickSurahPickerModalSheet(
            allSurahs = allSurahs,
            currentSurah = currentSurah,
            onDismiss = { isSurahPickerOpen = false },
            onSurahSelected = { selected ->
                isSurahPickerOpen = false
                onSelectOtherSurah(selected, 1)
            }
        )
    }
}

/**
 * Modal bottom sheet allowing instantaneous selection from all 114 Surahs directly within the reader.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSurahPickerModalSheet(
    allSurahs: List<Surah>,
    currentSurah: Surah,
    onDismiss: () -> Unit,
    onSurahSelected: (Surah) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filteredList = remember(filterQuery, allSurahs) {
        if (filterQuery.isBlank()) {
            allSurahs
        } else {
            val q = filterQuery.trim().lowercase()
            allSurahs.filter {
                it.number.toString() == q ||
                        it.nameEnglish.lowercase().contains(q) ||
                        it.nameTranslation.lowercase().contains(q) ||
                        it.nameArabic.contains(filterQuery)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("quick_surah_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jump to Surah (1 - 114)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Emerald900
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search filter field
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("surah_picker_search_input"),
                placeholder = { Text("Search by name or number (e.g. 18, Yasin, Kahf)...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Emerald700
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Surah list
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredList, key = { it.number }) { surah ->
                    val isSelected = surah.number == currentSurah.number
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSurahSelected(surah) }
                            .testTag("picker_surah_item_${surah.number}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Emerald50 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) Emerald700 else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AyahNumberBadge(
                                    ayahNumber = surah.number,
                                    isHighlighted = isSelected
                                )
                                Column {
                                    Text(
                                        text = surah.nameEnglish,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Emerald900 else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${surah.nameTranslation} • ${surah.versesCount} Ayahs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = surah.nameArabic,
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Emerald700
                            )
                        }
                    }
                }
            }
        }
    }
}
