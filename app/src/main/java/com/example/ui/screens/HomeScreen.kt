package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AyahEntity
import com.example.data.model.RevelationType
import com.example.data.model.Surah
import com.example.ui.QuranViewModel
import com.example.ui.SearchFilterScope
import com.example.ui.components.AyahNumberBadge
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchScope by viewModel.searchFilterScope.collectAsState()
    val selectedFilter by viewModel.selectedRevelationFilter.collectAsState()
    val searchResultsSurahs by viewModel.searchResultsSurahs.collectAsState()
    val searchResultsAyahs by viewModel.searchResultsAyahs.collectAsState()
    val lastRead by viewModel.lastRead.collectAsState()
    val readingGoal by viewModel.readingGoal.collectAsState()
    val playerState by viewModel.playerState.collectAsState()

    val isSearching = searchQuery.isNotBlank()

    // Quick suggestions for 1-tap discovery
    val quickSuggestions = listOf(
        "2:255" to "Ayat al-Kursi (2:255)",
        "18" to "Surah Al-Kahf (#18)",
        "36" to "Surah Ya-Sin (#36)",
        "55" to "Surah Ar-Rahman (#55)",
        "67" to "Surah Al-Mulk (#67)",
        "112" to "Surah Al-Ikhlas (#112)",
        "Mercy" to "Mercy / Ar-Rahman",
        "Light" to "Light / An-Nur"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 90.dp, top = 8.dp)
    ) {
        // Hero Banner: Spiritual Greetings & Quick Stats (only when not actively searching to give maximum focus to search)
        if (!isSearching) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp)),
                    color = Emerald800,
                    tonalElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Emerald900, Emerald700)
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Quran Recitation & Tajweed",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Daily Streak badge
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = GoldPrimary.copy(alpha = 0.25f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldLight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Streak",
                                            tint = GoldLight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${readingGoal?.streakDays ?: 1} Days",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldLight,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Daily Recitation Goal Progress Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Daily Recitation Target",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Emerald100
                                    )
                                    Text(
                                        text = "${readingGoal?.versesReadToday ?: 0} of ${readingGoal?.dailyTargetVerses ?: 10} Verses Recited",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                val progress = ((readingGoal?.versesReadToday ?: 0).toFloat() / (readingGoal?.dailyTargetVerses ?: 10).toFloat()).coerceIn(0f, 1f)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    CircularProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxSize(),
                                        color = GoldLight,
                                        trackColor = Emerald900,
                                        strokeWidth = 3.5.dp
                                    )
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // "Resume Last Read" Quick Card
            item {
                val last = lastRead
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.resumeLastRead() }
                        .testTag("resume_last_read_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Emerald50),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = Emerald700,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Last Read",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "•",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Verse ${last?.ayahNumber ?: 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    text = "Surah ${last?.surahName ?: "Al-Fatihah"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = last?.surahArabicName ?: "الفاتحة",
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Emerald700
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Resume",
                                tint = Emerald700
                            )
                        }
                    }
                }
            }
        }

        // Room Search Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_search_input"),
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            text = "Search Surah, name, or verse (e.g. 2:255, 18, Fatihah)...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Emerald700
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = Emerald700
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Emerald700,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Quick Search Suggestions when query is empty
                if (!isSearching) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Quick Discovery & Verses:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(quickSuggestions) { (queryKey, label) ->
                                SuggestionChip(
                                    onClick = { viewModel.setSearchQuery(queryKey) },
                                    label = { Text(label, fontSize = 12.sp) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = Emerald50.copy(alpha = 0.7f),
                                        labelColor = Emerald900
                                    ),
                                    border = SuggestionChipDefaults.suggestionChipBorder(
                                        enabled = true,
                                        borderColor = Emerald700.copy(alpha = 0.3f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search Scope Chips (All Results, Surahs, Verses) & Revelation Filter
        item {
            if (isSearching) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Search Result Count Header
                    val totalFound = searchResultsSurahs.size + searchResultsAyahs.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (totalFound > 0) "Found $totalFound results in Room DB" else "No matches found",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald800
                        )

                        TextButton(
                            onClick = { viewModel.setSearchQuery("") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Clear", color = Emerald700, fontSize = 13.sp)
                        }
                    }

                    // Scope tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = searchScope == SearchFilterScope.ALL,
                            onClick = { viewModel.setSearchFilterScope(SearchFilterScope.ALL) },
                            label = { Text("All ($totalFound)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Emerald700,
                                selectedLabelColor = Color.White
                            )
                        )

                        FilterChip(
                            selected = searchScope == SearchFilterScope.SURAHS,
                            onClick = { viewModel.setSearchFilterScope(SearchFilterScope.SURAHS) },
                            label = { Text("Surahs (${searchResultsSurahs.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Emerald700,
                                selectedLabelColor = Color.White
                            )
                        )

                        FilterChip(
                            selected = searchScope == SearchFilterScope.VERSES,
                            onClick = { viewModel.setSearchFilterScope(SearchFilterScope.VERSES) },
                            label = { Text("Verses (${searchResultsAyahs.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Emerald700,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            } else {
                // Revelation Filters (All, Meccan, Medinan) when browsing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { viewModel.setRevelationFilter(null) },
                        label = { Text("All 114 Surahs") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald700,
                            selectedLabelColor = Color.White
                        )
                    )

                    FilterChip(
                        selected = selectedFilter == RevelationType.MECCAN,
                        onClick = { viewModel.setRevelationFilter(RevelationType.MECCAN) },
                        label = { Text("Meccan (مكية)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald700,
                            selectedLabelColor = Color.White
                        )
                    )

                    FilterChip(
                        selected = selectedFilter == RevelationType.MEDINAN,
                        onClick = { viewModel.setRevelationFilter(RevelationType.MEDINAN) },
                        label = { Text("Medinan (مدنية)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald700,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // When searching, show matching Surahs section
        if (isSearching && (searchScope == SearchFilterScope.ALL || searchScope == SearchFilterScope.SURAHS)) {
            if (searchResultsSurahs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Emerald700,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Surahs (${searchResultsSurahs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald800
                        )
                    }
                }

                items(searchResultsSurahs, key = { "surah_${it.number}" }) { surah ->
                    SurahListItem(
                        surah = surah,
                        isPlaying = playerState.isPlaying && playerState.currentSurah?.number == surah.number,
                        onClick = { viewModel.selectSurah(surah) },
                        onQuickPlay = {
                            viewModel.selectSurah(surah)
                            viewModel.audioPlayer.playSurah(surah)
                        }
                    )
                }
            }
        }

        // When searching, show matching Verses section
        if (isSearching && (searchScope == SearchFilterScope.ALL || searchScope == SearchFilterScope.VERSES)) {
            if (searchResultsAyahs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Verses in Room Database (${searchResultsAyahs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald800
                        )
                    }
                }

                items(searchResultsAyahs, key = { "ayah_${it.id}" }) { ayah ->
                    val isPlayingThisAyah = playerState.isPlaying &&
                            playerState.currentSurah?.number == ayah.surahNumber &&
                            playerState.currentAyah?.ayahNumber == ayah.ayahNumber

                    AyahSearchResultItem(
                        ayah = ayah,
                        isPlaying = isPlayingThisAyah,
                        onOpenReader = {
                            viewModel.selectAyahFromSearch(ayah.surahNumber, ayah.ayahNumber)
                        },
                        onPlayAyah = {
                            viewModel.playSearchedAyah(ayah)
                        }
                    )
                }
            }
        }

        // Empty state when search yields no results
        if (isSearching && searchResultsSurahs.isEmpty() && searchResultsAyahs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = Emerald700,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No results found for \"$searchQuery\"",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try searching by Surah number (e.g. 18), verse reference (e.g. 2:255), Arabic script, or English words like \"Mercy\", \"Praise\", or \"Guidance\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        // Regular Surah List when not searching
        if (!isSearching) {
            items(searchResultsSurahs, key = { "surah_${it.number}" }) { surah ->
                SurahListItem(
                    surah = surah,
                    isPlaying = playerState.isPlaying && playerState.currentSurah?.number == surah.number,
                    onClick = { viewModel.selectSurah(surah) },
                    onQuickPlay = {
                        viewModel.selectSurah(surah)
                        viewModel.audioPlayer.playSurah(surah)
                    }
                )
            }
        }
    }
}

@Composable
fun AyahSearchResultItem(
    ayah: AyahEntity,
    isPlaying: Boolean,
    onOpenReader: () -> Unit,
    onPlayAyah: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenReader() }
            .testTag("ayah_search_result_${ayah.surahNumber}_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isPlaying) Emerald50 else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isPlaying) 4.dp else 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            if (isPlaying) 1.5.dp else 1.dp,
            if (isPlaying) Emerald700 else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Surah & Verse Header Row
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
                        shape = RoundedCornerShape(8.dp),
                        color = Emerald700
                    ) {
                        Text(
                            text = "${ayah.surahNumber}:${ayah.ayahNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = "Surah ${ayah.surahNameEnglish}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald900
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ayah.surahNameArabic,
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Emerald700
                    )

                    IconButton(
                        onClick = onPlayAyah,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Emerald700 else Emerald50)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play Verse Recitation",
                            tint = if (isPlaying) Color.White else Emerald700,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Arabic Text
            Text(
                text = ayah.textArabic,
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPlaying) Emerald900 else MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )

            // Transliteration
            if (ayah.transliteration.isNotBlank()) {
                Text(
                    text = ayah.transliteration,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = GoldDark
                )
            }

            // English Translation
            Text(
                text = ayah.translation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Footer: Jump to Reader link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenReader,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Open in Reader",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Emerald700
                    )
                    Spacer(modifier = Modifier.width(4.dp))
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
}

@Composable
fun SurahListItem(
    surah: Surah,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("surah_item_${surah.number}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isPlaying) Emerald50 else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isPlaying) 4.dp else 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            if (isPlaying) 1.5.dp else 1.dp,
            if (isPlaying) Emerald700 else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Surah Number and Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                AyahNumberBadge(
                    ayahNumber = surah.number,
                    isHighlighted = isPlaying
                )

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = surah.nameEnglish,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) Emerald900 else MaterialTheme.colorScheme.onSurface
                        )
                        if (isPlaying) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Emerald700
                            ) {
                                Text(
                                    text = "Reciting",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${surah.nameTranslation} • ${surah.versesCount} Ayahs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Arabic Name & Quick Play Audio Action
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = surah.nameArabic,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Emerald700
                )

                IconButton(
                    onClick = onQuickPlay,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) Emerald700 else Emerald50)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play Recitation",
                        tint = if (isPlaying) Color.White else Emerald700,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
