package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookmarkEntity
import com.example.data.model.MarkedVerseEntity
import com.example.data.model.MemorizationEntity
import com.example.ui.QuranViewModel
import com.example.ui.components.AyahNumberBadge
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksAndHifzScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val bookmarks by viewModel.allBookmarks.collectAsState()
    val favoriteVerses by viewModel.favoriteVerses.collectAsState()
    val lastReadLocations by viewModel.lastReadLocations.collectAsState()
    val memorizationList by viewModel.memorizationList.collectAsState()
    val readingGoal by viewModel.readingGoal.collectAsState()

    var selectedSection by remember { mutableStateOf(0) } // 0: Saved & Marked, 1: Hifz, 2: Reading Goal
    var selectedTagFilter by remember { mutableStateOf("All") }

    val tags = listOf("All", "⭐ Favorites", "📍 Last-Read Locations", "Bookmarks", "Daily Recite", "Memorization", "Tafsir Note")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
    ) {
        // Section Segmented Selector
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = Emerald700,
                        activeContentColor = Color.White
                    )
                ) {
                    Text("Saved Verses", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }

                SegmentedButton(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = Emerald700,
                        activeContentColor = Color.White
                    )
                ) {
                    Text("Hifz Tracker", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }

                SegmentedButton(
                    selected = selectedSection == 2,
                    onClick = { selectedSection = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = Emerald700,
                        activeContentColor = Color.White
                    )
                ) {
                    Text("Goals", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        when (selectedSection) {
            0 -> {
                // Filter Chips Row
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tags) { tag ->
                            FilterChip(
                                selected = selectedTagFilter == tag,
                                onClick = { selectedTagFilter = tag },
                                label = { Text(tag) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Emerald700,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Show Favorite Verses if Selected or in "All"
                if (selectedTagFilter == "⭐ Favorites") {
                    if (favoriteVerses.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.StarBorder,
                                title = "No Favorite Verses Marked",
                                description = "Tap the ⭐ star icon next to any verse while reading to mark and quickly retrieve your favorite verses here."
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "Favorite Verses (${favoriteVerses.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Emerald800
                            )
                        }
                        items(favoriteVerses, key = { "fav_${it.id}" }) { item ->
                            MarkedVerseItemCard(
                                markedVerse = item,
                                onOpen = { viewModel.jumpToMarkedVerse(item) },
                                onDelete = { viewModel.deleteMarkedVerse(item) }
                            )
                        }
                    }
                } else if (selectedTagFilter == "📍 Last-Read Locations") {
                    if (lastReadLocations.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Place,
                                title = "No Last-Read Locations Saved",
                                description = "Tap the 📍 pin icon next to any verse in the reader to save your exact reading progress location."
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "Saved Reading Locations (${lastReadLocations.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = IslamicBronze
                            )
                        }
                        items(lastReadLocations, key = { "lr_${it.id}" }) { item ->
                            MarkedVerseItemCard(
                                markedVerse = item,
                                onOpen = { viewModel.jumpToMarkedVerse(item) },
                                onDelete = { viewModel.deleteMarkedVerse(item) }
                            )
                        }
                    }
                } else {
                    // "All" or Specific Tag Filter
                    val filteredBookmarks = if (selectedTagFilter == "All" || selectedTagFilter == "Bookmarks") {
                        bookmarks
                    } else {
                        bookmarks.filter { it.tag.equals(selectedTagFilter, ignoreCase = true) }
                    }

                    // Combined Section Display
                    if (selectedTagFilter == "All") {
                        if (lastReadLocations.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📍 Saved Locations",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IslamicBronze
                                    )
                                }
                            }
                            items(lastReadLocations.take(2), key = { "all_lr_${it.id}" }) { item ->
                                MarkedVerseItemCard(
                                    markedVerse = item,
                                    onOpen = { viewModel.jumpToMarkedVerse(item) },
                                    onDelete = { viewModel.deleteMarkedVerse(item) }
                                )
                            }
                        }

                        if (favoriteVerses.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "⭐ Favorite Verses",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald800
                                    )
                                }
                            }
                            items(favoriteVerses.take(3), key = { "all_fav_${it.id}" }) { item ->
                                MarkedVerseItemCard(
                                    markedVerse = item,
                                    onOpen = { viewModel.jumpToMarkedVerse(item) },
                                    onDelete = { viewModel.deleteMarkedVerse(item) }
                                )
                            }
                        }

                        item {
                            Text(
                                text = "🔖 Bookmarked Verses & Notes (${filteredBookmarks.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Emerald800
                            )
                        }
                    }

                    if (filteredBookmarks.isEmpty() && favoriteVerses.isEmpty() && lastReadLocations.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.BookmarkBorder,
                                title = "No Saved Verses Yet",
                                description = "Use the Star ⭐, Bookmark 🔖, or Pin 📍 buttons in the Quran reader to store your favorite verses and reading positions."
                            )
                        }
                    } else if (filteredBookmarks.isNotEmpty()) {
                        items(filteredBookmarks, key = { it.id }) { bookmark ->
                            BookmarkItemCard(
                                bookmark = bookmark,
                                onOpenAyah = {
                                    val surah = viewModel.allSurahs.firstOrNull { it.number == bookmark.surahNumber }
                                    if (surah != null) {
                                        viewModel.selectSurah(surah, bookmark.ayahNumber)
                                    }
                                },
                                onDelete = { viewModel.deleteBookmark(bookmark) }
                            )
                        }
                    }
                }
            }
            1 -> {
                // Hifz Tracker Section
                item {
                    val memorizedCount = memorizationList.count { it.status == "MEMORIZED" }
                    val learningCount = memorizationList.count { it.status == "LEARNING" }
                    val revisionCount = memorizationList.count { it.status == "REVISION" }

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
                                    text = "Quran Memorization Progress (الحفظ)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    HifzStatPill("Memorized", memorizedCount, Emerald50, Emerald900)
                                    HifzStatPill("In Progress", learningCount, GoldLight.copy(alpha = 0.3f), GoldLight)
                                    HifzStatPill("For Revision", revisionCount, Emerald100.copy(alpha = 0.2f), Color.White)
                                }
                            }
                        }
                    }
                }

                if (memorizationList.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.CheckCircleOutline,
                            title = "No Verses in Hifz List",
                            description = "Mark verses as 'Memorized' or 'Learning' in the Surah reader to track your Quran memorization journey."
                        )
                    }
                } else {
                    items(memorizationList, key = { it.ayahKey }) { item ->
                        val surah = viewModel.allSurahs.firstOrNull { it.number == item.surahNumber }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (surah != null) {
                                        viewModel.selectSurah(surah, item.ayahNumber)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    AyahNumberBadge(ayahNumber = item.ayahNumber)

                                    Column {
                                        Text(
                                            text = "Surah ${surah?.nameEnglish ?: "Surah ${item.surahNumber}"} • Verse ${item.ayahNumber}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Practiced ${item.repetitions} times",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when (item.status) {
                                        "MEMORIZED" -> Emerald700
                                        "LEARNING" -> GoldPrimary
                                        else -> IslamicBronze
                                    }
                                ) {
                                    Text(
                                        text = item.status.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                // Reading Goal & Streak Section
                item {
                    val goal = readingGoal
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Daily Recitation Habit",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald800
                                    )
                                    Text(
                                        text = "Consistency in reading the Holy Quran",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(GoldPrimary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Divider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Current Streak",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${goal?.streakDays ?: 5} Days 🔥",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald800
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Today's Target",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${goal?.dailyTargetVerses ?: 10} Verses / Day",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald800
                                    )
                                }
                            }

                            val progress = ((goal?.versesReadToday ?: 0).toFloat() / (goal?.dailyTargetVerses ?: 10).toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Today's Progress",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald700
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Emerald700,
                                    trackColor = Emerald100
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
fun HifzStatPill(
    label: String,
    count: Int,
    containerColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.padding(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}

@Composable
fun BookmarkItemCard(
    bookmark: BookmarkEntity,
    onOpenAyah: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateStr = remember(bookmark.timestamp) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(bookmark.timestamp))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenAyah() }
            .testTag("bookmark_item_${bookmark.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AyahNumberBadge(ayahNumber = bookmark.ayahNumber)

                    Column {
                        Text(
                            text = "Surah ${bookmark.surahName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Verse ${bookmark.ayahNumber} • $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Emerald50
                    ) {
                        Text(
                            text = bookmark.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald800,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Bookmark",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Arabic text preview
            Text(
                text = bookmark.ayahArabic,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                color = Emerald800,
                textAlign = androidx.compose.ui.text.style.TextAlign.Right,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            // English translation preview
            Text(
                text = bookmark.ayahTranslation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Reflection Note if present
            if (bookmark.note.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notes,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = bookmark.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MarkedVerseItemCard(
    markedVerse: MarkedVerseEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateStr = remember(markedVerse.timestamp) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(markedVerse.timestamp))
    }
    val isFav = markedVerse.markType == "FAVORITE"
    val isLastRead = markedVerse.markType == "LAST_READ"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("marked_verse_${markedVerse.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isFav) GoldPrimary.copy(alpha = 0.6f)
            else if (isLastRead) IslamicBronze.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Icon badge + Surah Name & Ayah Number + Delete Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AyahNumberBadge(ayahNumber = markedVerse.ayahNumber)

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Surah ${markedVerse.surahNameEnglish}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (markedVerse.surahNameArabic.isNotEmpty()) {
                                Text(
                                    text = markedVerse.surahNameArabic,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 14.sp,
                                    color = Emerald800
                                )
                            }
                        }
                        Text(
                            text = "Verse ${markedVerse.ayahNumber} • $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isFav) GoldLight.copy(alpha = 0.2f) else IslamicBronze.copy(alpha = 0.15f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Star else Icons.Filled.Place,
                                contentDescription = null,
                                tint = if (isFav) GoldDark else IslamicBronze,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isFav) "Favorite" else "Last Read",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFav) GoldDark else IslamicBronze,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp).testTag("delete_marked_${markedVerse.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove Mark",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Arabic text preview
            if (markedVerse.textArabic.isNotEmpty()) {
                Text(
                    text = markedVerse.textArabic,
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    color = Emerald800,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Right,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // English translation preview
            if (markedVerse.translation.isNotEmpty()) {
                Text(
                    text = markedVerse.translation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Note / Label if present
            if (markedVerse.note.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notes,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = markedVerse.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick Jump Action Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Emerald50,
                        contentColor = Emerald800
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Read in Surah",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Emerald700,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
