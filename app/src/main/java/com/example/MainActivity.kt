package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.QuranViewModel
import com.example.ui.components.AudioPlayerBottomSheet
import com.example.ui.components.BookmarkNoteDialog
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.components.TajweedDetailSheet
import com.example.ui.screens.BookmarksAndHifzScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.screens.TajweedGuideScreen
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald900
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: QuranViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                QuranMainApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranMainApp(viewModel: QuranViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val selectedRule by viewModel.selectedTajweedRule.collectAsState()
    val noteDialogAyah by viewModel.noteDialogAyah.collectAsState()
    val selectedSurah by viewModel.selectedSurah.collectAsState()

    var isPlayerExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "القرآن الكريم",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = GoldPrimary
                        )
                        Text(
                            text = "•",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when (currentTab) {
                                AppTab.HOME -> "Surah Index"
                                AppTab.READER -> "Surah ${selectedSurah.nameEnglish}"
                                AppTab.TAJWEED -> "Tajweed Rules"
                                AppTab.BOOKMARKS -> "Saved & Hifz"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column {
                // Floating Mini Audio Player Bar
                MiniAudioPlayerBar(
                    playerState = playerState,
                    audioPlayer = viewModel.audioPlayer,
                    onExpandPlayer = { isPlayerExpanded = true }
                )

                // Navigation Bar
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = currentTab == AppTab.HOME,
                        onClick = { viewModel.setTab(AppTab.HOME) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "Surahs"
                            )
                        },
                        label = { Text("Surahs", fontWeight = if (currentTab == AppTab.HOME) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Emerald900,
                            selectedTextColor = Emerald900,
                            indicatorColor = Emerald700.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_home")
                    )

                    NavigationBarItem(
                        selected = currentTab == AppTab.READER,
                        onClick = { viewModel.setTab(AppTab.READER) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = "Reader"
                            )
                        },
                        label = { Text("Reader", fontWeight = if (currentTab == AppTab.READER) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Emerald900,
                            selectedTextColor = Emerald900,
                            indicatorColor = Emerald700.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_reader")
                    )

                    NavigationBarItem(
                        selected = currentTab == AppTab.TAJWEED,
                        onClick = { viewModel.setTab(AppTab.TAJWEED) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = "Tajweed"
                            )
                        },
                        label = { Text("Tajweed", fontWeight = if (currentTab == AppTab.TAJWEED) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Emerald900,
                            selectedTextColor = Emerald900,
                            indicatorColor = Emerald700.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_tajweed")
                    )

                    NavigationBarItem(
                        selected = currentTab == AppTab.BOOKMARKS,
                        onClick = { viewModel.setTab(AppTab.BOOKMARKS) },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == AppTab.BOOKMARKS) Icons.Filled.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Saved & Hifz"
                            )
                        },
                        label = { Text("Saved & Hifz", fontWeight = if (currentTab == AppTab.BOOKMARKS) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Emerald900,
                            selectedTextColor = Emerald900,
                            indicatorColor = Emerald700.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_bookmarks")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = currentTab,
                label = "screen_transition"
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> HomeScreen(viewModel = viewModel)
                    AppTab.READER -> SurahReaderScreen(viewModel = viewModel)
                    AppTab.TAJWEED -> TajweedGuideScreen(viewModel = viewModel)
                    AppTab.BOOKMARKS -> BookmarksAndHifzScreen(viewModel = viewModel)
                }
            }
        }
    }

    // Modal Bottom Sheet: Full Audio Recitation Player
    if (isPlayerExpanded) {
        AudioPlayerBottomSheet(
            playerState = playerState,
            audioPlayer = viewModel.audioPlayer,
            onDismiss = { isPlayerExpanded = false }
        )
    }

    // Modal Bottom Sheet: Tajweed Rule Inspector
    if (selectedRule != null) {
        TajweedDetailSheet(
            rule = selectedRule!!,
            onDismiss = { viewModel.selectTajweedRule(null) }
        )
    }

    // Modal Dialog: Bookmark with Reflection Note
    if (noteDialogAyah != null) {
        BookmarkNoteDialog(
            ayah = noteDialogAyah!!,
            surahName = selectedSurah.nameEnglish,
            onDismiss = { viewModel.closeBookmarkNoteDialog() },
            onSave = { tag, note ->
                viewModel.saveBookmarkNote(tag, note)
            }
        )
    }
}
