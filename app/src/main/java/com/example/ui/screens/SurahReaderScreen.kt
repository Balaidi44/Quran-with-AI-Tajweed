package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.model.AyahEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.MemorizationEntity
import com.example.data.model.Surah
import com.example.data.model.TajweedRule
import com.example.data.model.TajweedSegment
import com.example.ui.QuranViewModel
import com.example.ui.components.AyahNumberBadge
import com.example.ui.components.BismillahHeader
import com.example.ui.components.InteractiveTajweedVerseView
import com.example.ui.components.ReaderSearchScope
import com.example.ui.components.TajweedAnnotatedText
import com.example.ui.components.VerseViewSearchBar
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SurahReaderScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surah by viewModel.selectedSurah.collectAsState()
    val verses by viewModel.currentVerses.collectAsState()
    val readerSettings by viewModel.readerSettings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val bookmarks by viewModel.allBookmarks.collectAsState()
    val favoriteVerses by viewModel.favoriteVerses.collectAsState()
    val lastReadLocations by viewModel.lastReadLocations.collectAsState()
    val memorizationList by viewModel.memorizationList.collectAsState()
    val targetScrollAyah by viewModel.targetScrollAyahNumber.collectAsState()
    val globalMatchingAyahs by viewModel.searchResultsAyahs.collectAsState()
    val globalMatchingSurahs by viewModel.searchResultsSurahs.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showControlsBar by remember { mutableStateOf(false) }
    var readerSearchQuery by remember { mutableStateOf("") }
    var readerSearchScope by remember { mutableStateOf(ReaderSearchScope.CURRENT_SURAH) }
    var highlightedMatchAyah by remember { mutableStateOf<Int?>(null) }
    var currentMatchIndex by remember { mutableIntStateOf(0) }

    // Sync global search query when scope is ALL
    LaunchedEffect(readerSearchQuery, readerSearchScope) {
        if (readerSearchScope == ReaderSearchScope.ALL_SURAHS_AND_VERSES) {
            viewModel.setSearchQuery(readerSearchQuery)
        }
    }

    // Matching ayahs in current surah
    val matchingAyahsInCurrentSurah = remember(readerSearchQuery, verses) {
        if (readerSearchQuery.isBlank()) {
            emptyList()
        } else {
            val q = readerSearchQuery.trim().lowercase()
            verses.filter { ayah ->
                ayah.ayahNumber.toString() == q ||
                        ayah.translation.lowercase().contains(q) ||
                        ayah.transliteration.lowercase().contains(q) ||
                        ayah.textArabic.contains(readerSearchQuery.trim())
            }
        }
    }

    fun scrollToAyah(ayahNumber: Int) {
        val indexInList = verses.indexOfFirst { it.ayahNumber == ayahNumber }
        if (indexInList >= 0) {
            coroutineScope.launch {
                val controlsOffset = if (showControlsBar) 1 else 0
                val bismillahOffset = if (surah.number != 9) 1 else 0
                val headerOffset = 2 + controlsOffset + bismillahOffset // SearchBar (1) + Banner (1) + optional controls + optional bismillah
                listState.animateScrollToItem(indexInList + headerOffset)
                highlightedMatchAyah = ayahNumber
            }
        }
    }

    // Auto-scroll to selected/searched Ayah on initial open
    LaunchedEffect(targetScrollAyah, verses) {
        val target = targetScrollAyah
        if (target != null && target > 1 && verses.isNotEmpty()) {
            val indexInList = verses.indexOfFirst { it.ayahNumber == target }
            if (indexInList >= 0) {
                val headerOffset = if (surah.number != 9) 3 else 2
                listState.animateScrollToItem(indexInList + headerOffset)
                highlightedMatchAyah = target
            }
            viewModel.clearTargetScrollAyah()
        }
    }

    // Auto-scroll to currently playing verse if active
    LaunchedEffect(playerState.currentVerseIndex) {
        if (playerState.isPlaying && playerState.currentSurah?.number == surah.number && readerSettings.autoScrollToPlayingAyah) {
            val headerOffset = if (surah.number != 9) 3 else 2
            val targetIndex = (playerState.currentVerseIndex + headerOffset).coerceAtMost(verses.size + headerOffset - 1)
            listState.animateScrollToItem(targetIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // 1. Search Bar at the very top of Verse View
        item {
            VerseViewSearchBar(
                currentSurah = surah,
                allSurahs = viewModel.allSurahs,
                versesInCurrentSurah = verses,
                globalMatchingAyahs = globalMatchingAyahs,
                globalMatchingSurahs = globalMatchingSurahs,
                searchQuery = readerSearchQuery,
                onSearchQueryChange = {
                    readerSearchQuery = it
                    currentMatchIndex = 0
                },
                searchScope = readerSearchScope,
                onSearchScopeChange = { scope ->
                    readerSearchScope = scope
                    if (scope == ReaderSearchScope.ALL_SURAHS_AND_VERSES) {
                        viewModel.setSearchQuery(readerSearchQuery)
                    }
                },
                onJumpToAyahInCurrentSurah = { ayahNum ->
                    scrollToAyah(ayahNum)
                },
                onSelectOtherSurah = { newSurah, targetAyah ->
                    viewModel.selectSurah(newSurah, targetAyah)
                    readerSearchQuery = ""
                    highlightedMatchAyah = targetAyah
                },
                onPlayAyah = { ayahEntity ->
                    viewModel.playSearchedAyah(ayahEntity)
                },
                currentMatchIndex = currentMatchIndex,
                matchingAyahsInCurrentSurah = matchingAyahsInCurrentSurah,
                onNavigateMatch = { direction ->
                    if (matchingAyahsInCurrentSurah.isNotEmpty()) {
                        val nextIndex = (currentMatchIndex + direction).mod(matchingAyahsInCurrentSurah.size)
                        currentMatchIndex = nextIndex
                        scrollToAyah(matchingAyahsInCurrentSurah[nextIndex].ayahNumber)
                    }
                }
            )
        }

        // 2. Surah Header Banner
        item {
            SurahBannerCard(
                surah = surah,
                isPlayingSurah = playerState.isPlaying && playerState.currentSurah?.number == surah.number,
                onPlaySurah = { viewModel.playCurrentSurah() },
                onToggleControls = { showControlsBar = !showControlsBar }
            )
        }

        // 3. Expandable Reader Controls Bar
        item {
            AnimatedVisibility(visible = showControlsBar) {
                ReaderControlsCard(
                    arabicFontSize = readerSettings.arabicFontSize,
                    showTajweedColors = readerSettings.showTajweedColors,
                    showTranslation = readerSettings.showTranslation,
                    showTransliteration = readerSettings.showTransliteration,
                    onFontSizeChange = { viewModel.updateFontSize(it) },
                    onToggleTajweed = { viewModel.toggleTajweedColors() },
                    onToggleTranslation = { viewModel.toggleTranslation() },
                    onToggleTransliteration = { viewModel.toggleTransliteration() }
                )
            }
        }

        // 4. Bismillah Header (For all Surahs except At-Tawbah 9)
        if (surah.number != 9) {
            item {
                BismillahHeader(
                    showSurahName = false
                )
            }
        }

        // 5. Verses List
        items(verses, key = { "${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
            val isCurrentPlaying = playerState.isPlaying &&
                    playerState.currentSurah?.number == ayah.surahNumber &&
                    playerState.currentAyah?.ayahNumber == ayah.ayahNumber

            val isBookmarked = bookmarks.any { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }
            val isFavorite = favoriteVerses.any { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }
            val isLastReadLocation = lastReadLocations.firstOrNull()?.let {
                it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
            } ?: false
            val memoEntity = memorizationList.firstOrNull { it.ayahKey == "${ayah.surahNumber}_${ayah.ayahNumber}" }

            val isSearchMatched = matchingAyahsInCurrentSurah.any { it.ayahNumber == ayah.ayahNumber }
            val isFocusedMatch = highlightedMatchAyah == ayah.ayahNumber

            AyahCard(
                ayah = ayah,
                surah = surah,
                isPlaying = isCurrentPlaying,
                isBookmarked = isBookmarked,
                isFavorite = isFavorite,
                isLastRead = isLastReadLocation,
                isSearchMatch = isSearchMatched,
                isFocusedMatch = isFocusedMatch,
                highlightSearchKeyword = if (readerSearchScope == ReaderSearchScope.CURRENT_SURAH) readerSearchQuery else "",
                memorizationStatus = memoEntity?.status,
                fontSize = readerSettings.arabicFontSize,
                showTajweedColors = readerSettings.showTajweedColors,
                showTranslation = readerSettings.showTranslation,
                showTransliteration = readerSettings.showTransliteration,
                allTajweedRules = viewModel.allTajweedRules,
                onOpenFullRuleGuide = { rule -> viewModel.selectTajweedRule(rule) },
                onPlayClick = { viewModel.playAyahRecitation(ayah) },
                onFavoriteClick = {
                    viewModel.toggleFavoriteVerse(ayah)
                    Toast.makeText(
                        context,
                        if (isFavorite) "Removed from Favorite Verses" else "Marked as Favorite Verse ⭐",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onBookmarkClick = { viewModel.toggleBookmark(ayah) },
                onSetLastReadClick = {
                    viewModel.saveLocationAsLastRead(surah, ayah)
                    Toast.makeText(context, "Saved as Last Read Location: ${surah.nameEnglish} Ayah ${ayah.ayahNumber} 📍", Toast.LENGTH_SHORT).show()
                },
                onNoteClick = { viewModel.openBookmarkNoteDialog(ayah) },
                onMemorizeToggle = { viewModel.toggleMemorization(ayah.surahNumber, ayah.ayahNumber, memoEntity?.status) },
                onTajweedSegmentClick = { segment ->
                    val rule = viewModel.allTajweedRules.firstOrNull { it.ruleType == segment.ruleType }
                    if (rule != null) {
                        viewModel.selectTajweedRule(rule)
                    }
                },
                onAskAiGuidance = { segment ->
                    viewModel.fetchAiGuidanceForSegment(
                        segment = segment,
                        fullAyahArabic = ayah.textArabic,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber
                    )
                },
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(
                        "Ayah ${surah.nameEnglish} ${ayah.ayahNumber}",
                        "${ayah.textArabic}\n\n${ayah.translation}\n(Surah ${surah.nameEnglish} ${ayah.ayahNumber})"
                    )
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "Verse copied to clipboard", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
fun SurahBannerCard(
    surah: Surah,
    isPlayingSurah: Boolean,
    onPlaySurah: () -> Unit,
    onToggleControls: () -> Unit
) {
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
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Arabic Surah Title
                Text(
                    text = "سُورَةُ ${surah.nameArabic}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldLight
                )

                Spacer(modifier = Modifier.height(4.dp))

                // English Surah Title & Meaning
                Text(
                    text = "Surah ${surah.nameEnglish}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = surah.nameTranslation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Emerald100
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Meta Info Row (Revelation, Ayahs, Juz)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald900.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "${surah.revelationType.name.lowercase().replaceFirstChar { it.uppercase() }} Revelation",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald100
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald900.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "${surah.versesCount} Ayahs",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald100
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald900.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "Juz ${surah.juzNumber}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald100
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Buttons: Play Surah & Reader Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPlaySurah,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPlayingSurah) GoldLight else GoldPrimary,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.testTag("play_surah_button")
                    ) {
                        Icon(
                            imageVector = if (isPlayingSurah) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlayingSurah) "Pause Recitation" else "Recite Full Surah",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onToggleControls,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Emerald900.copy(alpha = 0.6f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Reader Display Controls"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReaderControlsCard(
    arabicFontSize: Float,
    showTajweedColors: Boolean,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    onFontSizeChange: (Float) -> Unit,
    onToggleTajweed: () -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleTransliteration: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Reader Settings & Tajweed Controls",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Emerald800
            )

            // Font Size Stepper / Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Arabic Font Size: ${arabicFontSize.toInt()}sp",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onFontSizeChange((arabicFontSize - 2f).coerceAtLeast(20f)) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Smaller Font")
                    }
                    IconButton(
                        onClick = { onFontSizeChange((arabicFontSize + 2f).coerceAtMost(42f)) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Larger Font")
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant)

            // Toggles Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tajweed Color Guidance",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = showTajweedColors,
                    onCheckedChange = { onToggleTajweed() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = GoldLight,
                        checkedTrackColor = Emerald700
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "English Translation",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = showTranslation,
                    onCheckedChange = { onToggleTranslation() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = GoldLight,
                        checkedTrackColor = Emerald700
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Phonetic Transliteration",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = showTransliteration,
                    onCheckedChange = { onToggleTransliteration() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = GoldLight,
                        checkedTrackColor = Emerald700
                    )
                )
            }
        }
    }
}

@Composable
fun AyahCard(
    ayah: Ayah,
    surah: Surah,
    isPlaying: Boolean,
    isBookmarked: Boolean,
    isFavorite: Boolean = false,
    isLastRead: Boolean = false,
    isSearchMatch: Boolean = false,
    isFocusedMatch: Boolean = false,
    highlightSearchKeyword: String = "",
    memorizationStatus: String?,
    fontSize: Float,
    showTajweedColors: Boolean,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    allTajweedRules: List<TajweedRule> = emptyList(),
    onOpenFullRuleGuide: ((TajweedRule) -> Unit)? = null,
    onPlayClick: () -> Unit,
    onFavoriteClick: () -> Unit = {},
    onBookmarkClick: () -> Unit,
    onSetLastReadClick: () -> Unit = {},
    onNoteClick: () -> Unit,
    onMemorizeToggle: () -> Unit,
    onTajweedSegmentClick: (TajweedSegment) -> Unit = {},
    onAskAiGuidance: ((TajweedSegment) -> Unit)? = null,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isPlaying) Emerald50 else if (isFocusedMatch) GoldLight.copy(alpha = 0.15f) else if (isSearchMatch) Emerald50.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isPlaying || isFocusedMatch) 6.dp else 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            if (isPlaying) 2.dp else if (isFocusedMatch) 2.5.dp else if (isSearchMatch) 1.5.dp else if (isLastRead) 2.dp else 1.dp,
            if (isPlaying) Emerald700 else if (isFocusedMatch) GoldDark else if (isSearchMatch) Emerald700.copy(alpha = 0.6f) else if (isLastRead) IslamicBronze else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ayah Top Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AyahNumberBadge(
                        ayahNumber = ayah.ayahNumber,
                        isHighlighted = isPlaying || isFocusedMatch
                    )

                    if (isSearchMatch) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFocusedMatch) GoldDark else Emerald700
                        ) {
                            Text(
                                text = if (isFocusedMatch) "Current Match ✦" else "Search Match",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isLastRead) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = IslamicBronze
                        ) {
                            Text(
                                text = "Last Read",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (memorizationStatus != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when (memorizationStatus) {
                                "MEMORIZED" -> Emerald700
                                "LEARNING" -> GoldPrimary
                                else -> IslamicBronze
                            }
                        ) {
                            Text(
                                text = memorizationStatus.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Quick Action Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Favorite Mark Toggle (Star)
                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier.size(36.dp).testTag("favorite_verse_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Mark as Favorite Verse",
                            tint = if (isFavorite) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Play Ayah
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                            contentDescription = "Play Verse Audio",
                            tint = if (isPlaying) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Bookmark
                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark Verse",
                            tint = if (isBookmarked) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Set as Last Read Location
                    IconButton(
                        onClick = onSetLastReadClick,
                        modifier = Modifier.size(36.dp).testTag("set_last_read_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = if (isLastRead) Icons.Filled.Place else Icons.Outlined.Place,
                            contentDescription = "Save as Last Read Location",
                            tint = if (isLastRead) IslamicBronze else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Add note / Tag
                    IconButton(
                        onClick = onNoteClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Add Reflection Note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Memorization toggle
                    IconButton(
                        onClick = onMemorizeToggle,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (memorizationStatus == "MEMORIZED") Icons.Default.CheckCircle else Icons.Rounded.CheckCircleOutline,
                            contentDescription = "Mark Memorized",
                            tint = if (memorizationStatus == "MEMORIZED") Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Copy
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Verse",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Interactive Arabic Text with Tajweed Coloring & Visual Overlays/Tooltips
            InteractiveTajweedVerseView(
                textArabic = ayah.textArabic,
                tajweedSegments = ayah.tajweedSegments,
                fontSize = fontSize,
                showTajweedColors = showTajweedColors,
                allTajweedRules = allTajweedRules,
                onOpenFullRuleGuide = onOpenFullRuleGuide,
                onAskAiGuidance = onAskAiGuidance,
                showRuleBadgesBar = true,
                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
            )

            // Transliteration with highlight
            if (showTransliteration && ayah.transliteration.isNotEmpty()) {
                val highlightedTranslit = remember(ayah.transliteration, highlightSearchKeyword) {
                    buildHighlightedAnnotatedString(
                        text = ayah.transliteration,
                        keyword = highlightSearchKeyword
                    )
                }
                Text(
                    text = highlightedTranslit,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )
            }

            // English Translation with highlight
            if (showTranslation && ayah.translation.isNotEmpty()) {
                val highlightedTranslation = remember(ayah.translation, highlightSearchKeyword) {
                    buildHighlightedAnnotatedString(
                        text = ayah.translation,
                        keyword = highlightSearchKeyword
                    )
                }
                Text(
                    text = highlightedTranslation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp
                )
            }

            // Tafsir note if available
            if (ayah.tafsirNote.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = Emerald700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ayah.tafsirNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Builds annotated string with matching keywords highlighted in gold background.
 */
private fun buildHighlightedAnnotatedString(text: String, keyword: String): androidx.compose.ui.text.AnnotatedString {
    if (keyword.isBlank() || !text.contains(keyword, ignoreCase = true)) {
        return androidx.compose.ui.text.AnnotatedString(text)
    }
    val pattern = Regex.escape(keyword.trim())
    val regex = Regex(pattern, RegexOption.IGNORE_CASE)
    val matches = regex.findAll(text)

    return buildAnnotatedString {
        var lastIndex = 0
        matches.forEach { matchResult ->
            val start = matchResult.range.first
            val end = matchResult.range.last + 1
            if (start > lastIndex) {
                append(text.substring(lastIndex, start))
            }
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = GoldDark,
                    background = GoldLight.copy(alpha = 0.4f)
                )
            ) {
                append(text.substring(start, end))
            }
            lastIndex = end
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }
}
