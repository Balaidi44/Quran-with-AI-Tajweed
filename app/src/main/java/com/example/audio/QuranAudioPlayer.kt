package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.example.data.local.QuranDataProvider
import com.example.data.model.Ayah
import com.example.data.model.Reciter
import com.example.data.model.Surah
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioRepeatMode(val title: String, val count: Int) {
    OFF("Once", 1),
    REPEAT_3X("Repeat 3x", 3),
    REPEAT_5X("Repeat 5x", 5),
    LOOP_AYAH("Loop Verse", Int.MAX_VALUE),
    CONTINUOUS_SURAH("Continuous Surah", 1)
}

data class PlayerState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Surah? = null,
    val currentAyah: Ayah? = null,
    val currentVerseIndex: Int = 0,
    val currentReciter: Reciter = QuranDataProvider.reciters[0],
    val currentPositionMs: Long = 0,
    val totalDurationMs: Long = 0,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.CONTINUOUS_SURAH,
    val repeatCountRemaining: Int = 1,
    val errorMessage: String? = null,
    val isPlayerExpanded: Boolean = false
)

class QuranAudioPlayer(private val context: Context) {

    private val tag = "QuranAudioPlayer"
    private var mediaPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    @Volatile
    private var isPrepared = false

    @Volatile
    private var isPreparing = false

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private var activePlaylist: List<Ayah> = emptyList()

    private fun getOrCreateMediaPlayer(): MediaPlayer {
        val currentMp = mediaPlayer
        if (currentMp != null) {
            return currentMp
        }
        return MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { mp ->
                isPreparing = false
                isPrepared = true
                try {
                    val duration = try { mp.duration.toLong() } catch (e: Exception) { 0L }
                    _playerState.value = _playerState.value.copy(
                        isBuffering = false,
                        isPlaying = true,
                        totalDurationMs = duration
                    )
                    mp.start()
                    applyPlaybackSpeed()
                    startProgressTracker()
                } catch (e: Exception) {
                    Log.e(tag, "Error on prepared listener", e)
                }
            }
            setOnCompletionListener {
                isPrepared = false
                isPreparing = false
                stopProgressTracker()
                handlePlaybackCompleted()
            }
            setOnErrorListener { mp, what, extra ->
                Log.e(tag, "MediaPlayer error: what=$what extra=$extra")
                isPrepared = false
                isPreparing = false
                stopProgressTracker()
                try {
                    mp.reset()
                } catch (e: Exception) {
                    Log.e(tag, "Error resetting player on error", e)
                }
                _playerState.value = _playerState.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Recitation audio stream currently unavailable. Retrying..."
                )
                true
            }
        }.also { mediaPlayer = it }
    }

    fun playAyah(surah: Surah, ayah: Ayah, reciter: Reciter = _playerState.value.currentReciter, playlist: List<Ayah>? = null) {
        if (playlist != null) {
            activePlaylist = playlist
        } else if (activePlaylist.isEmpty() || activePlaylist.firstOrNull()?.surahNumber != surah.number) {
            activePlaylist = QuranDataProvider.getVersesForSurah(surah.number)
        }

        val verseIndex = activePlaylist.indexOfFirst { it.ayahNumber == ayah.ayahNumber }.coerceAtLeast(0)

        _playerState.value = _playerState.value.copy(
            currentSurah = surah,
            currentAyah = ayah,
            currentVerseIndex = verseIndex,
            currentReciter = reciter,
            isBuffering = true,
            isPlaying = false,
            errorMessage = null,
            repeatCountRemaining = _playerState.value.repeatMode.count
        )

        val audioUrl = buildAudioUrl(surah.number, ayah.ayahNumber, reciter)
        startStream(audioUrl)
    }

    fun playSurah(surah: Surah, startAyahIndex: Int = 0, reciter: Reciter = _playerState.value.currentReciter) {
        val verses = QuranDataProvider.getVersesForSurah(surah.number)
        activePlaylist = verses
        if (verses.isNotEmpty()) {
            val targetAyah = verses.getOrElse(startAyahIndex) { verses[0] }
            playAyah(surah, targetAyah, reciter, verses)
        }
    }

    private fun startStream(url: String) {
        stopProgressTracker()
        isPrepared = false
        isPreparing = true
        try {
            val mp = getOrCreateMediaPlayer()
            try {
                mp.reset()
            } catch (e: Exception) {
                Log.w(tag, "Reset before setDataSource failed, recreating player", e)
                mediaPlayer?.release()
                mediaPlayer = null
                getOrCreateMediaPlayer()
            }
            val activeMp = mediaPlayer ?: getOrCreateMediaPlayer()
            activeMp.setDataSource(url)
            activeMp.prepareAsync()
        } catch (e: Exception) {
            Log.e(tag, "Failed to start audio stream", e)
            isPrepared = false
            isPreparing = false
            _playerState.value = _playerState.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "Audio playback error: ${e.localizedMessage}"
            )
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (!isPrepared || isPreparing) return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _playerState.value = _playerState.value.copy(isPlaying = false)
                stopProgressTracker()
            } else {
                mp.start()
                _playerState.value = _playerState.value.copy(isPlaying = true)
                startProgressTracker()
            }
        } catch (e: Exception) {
            Log.e(tag, "Toggle play/pause error", e)
        }
    }

    fun pause() {
        if (!isPrepared || isPreparing) return
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) {
                    mp.pause()
                    _playerState.value = _playerState.value.copy(isPlaying = false)
                    stopProgressTracker()
                }
            } catch (e: Exception) {
                Log.e(tag, "Pause error", e)
            }
        }
    }

    fun resume() {
        if (!isPrepared || isPreparing) return
        mediaPlayer?.let { mp ->
            try {
                if (!mp.isPlaying) {
                    mp.start()
                    _playerState.value = _playerState.value.copy(isPlaying = true)
                    startProgressTracker()
                }
            } catch (e: Exception) {
                Log.e(tag, "Resume error", e)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        if (!isPrepared || isPreparing) return
        mediaPlayer?.let { mp ->
            try {
                mp.seekTo(positionMs.toInt())
                _playerState.value = _playerState.value.copy(currentPositionMs = positionMs)
            } catch (e: Exception) {
                Log.e(tag, "Seek error", e)
            }
        }
    }

    fun nextAyah() {
        val state = _playerState.value
        val surah = state.currentSurah ?: return
        val nextIndex = state.currentVerseIndex + 1
        if (nextIndex < activePlaylist.size) {
            val nextAyah = activePlaylist[nextIndex]
            playAyah(surah, nextAyah, state.currentReciter, activePlaylist)
        }
    }

    fun previousAyah() {
        val state = _playerState.value
        val surah = state.currentSurah ?: return
        val prevIndex = (state.currentVerseIndex - 1).coerceAtLeast(0)
        if (activePlaylist.isNotEmpty()) {
            val prevAyah = activePlaylist[prevIndex]
            playAyah(surah, prevAyah, state.currentReciter, activePlaylist)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _playerState.value = _playerState.value.copy(playbackSpeed = speed)
        if (isPrepared && !isPreparing) {
            applyPlaybackSpeed()
        }
    }

    private fun applyPlaybackSpeed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && isPrepared && !isPreparing) {
            mediaPlayer?.let { mp ->
                try {
                    val params = mp.playbackParams
                    params.speed = _playerState.value.playbackSpeed
                    mp.playbackParams = params
                } catch (e: Exception) {
                    Log.e(tag, "Speed change failed", e)
                }
            }
        }
    }

    fun setRepeatMode(mode: AudioRepeatMode) {
        _playerState.value = _playerState.value.copy(
            repeatMode = mode,
            repeatCountRemaining = mode.count
        )
    }

    fun setReciter(reciter: Reciter) {
        _playerState.value = _playerState.value.copy(currentReciter = reciter)
        val state = _playerState.value
        if (state.currentSurah != null && state.currentAyah != null && state.isPlaying) {
            playAyah(state.currentSurah, state.currentAyah, reciter, activePlaylist)
        }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _playerState.value = _playerState.value.copy(isPlayerExpanded = expanded)
    }

    private fun handlePlaybackCompleted() {
        val state = _playerState.value
        val surah = state.currentSurah ?: return
        val ayah = state.currentAyah ?: return

        when (state.repeatMode) {
            AudioRepeatMode.LOOP_AYAH -> {
                playAyah(surah, ayah, state.currentReciter, activePlaylist)
            }
            AudioRepeatMode.REPEAT_3X, AudioRepeatMode.REPEAT_5X -> {
                val remaining = state.repeatCountRemaining - 1
                if (remaining > 0) {
                    _playerState.value = state.copy(repeatCountRemaining = remaining)
                    playAyah(surah, ayah, state.currentReciter, activePlaylist)
                } else {
                    // move to next verse
                    _playerState.value = state.copy(repeatCountRemaining = state.repeatMode.count)
                    advanceOrStop()
                }
            }
            AudioRepeatMode.CONTINUOUS_SURAH -> {
                advanceOrStop()
            }
            AudioRepeatMode.OFF -> {
                _playerState.value = state.copy(isPlaying = false, currentPositionMs = 0)
                stopProgressTracker()
            }
        }
    }

    private fun advanceOrStop() {
        val state = _playerState.value
        val surah = state.currentSurah ?: return
        val nextIndex = state.currentVerseIndex + 1
        if (nextIndex < activePlaylist.size) {
            val nextAyah = activePlaylist[nextIndex]
            playAyah(surah, nextAyah, state.currentReciter, activePlaylist)
        } else {
            _playerState.value = state.copy(isPlaying = false, currentPositionMs = 0)
            stopProgressTracker()
        }
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                if (isPrepared && !isPreparing) {
                    mediaPlayer?.let { mp ->
                        try {
                            if (mp.isPlaying) {
                                val currentPos = mp.currentPosition.toLong()
                                val duration = mp.duration.toLong()
                                _playerState.value = _playerState.value.copy(
                                    currentPositionMs = currentPos,
                                    totalDurationMs = duration
                                )
                            }
                        } catch (e: Exception) {
                            Log.w(tag, "Non-critical error reading player position", e)
                        }
                    }
                }
                delay(250)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun buildAudioUrl(surahNumber: Int, ayahNumber: Int, reciter: Reciter): String {
        // Islamic Network CDN uses absolute ayah number in the Quran (1 to 6236)
        var globalAyahIndex = 0
        for (s in QuranDataProvider.allSurahs) {
            if (s.number == surahNumber) {
                globalAyahIndex += ayahNumber
                break
            } else {
                globalAyahIndex += s.versesCount
            }
        }
        return "${reciter.audioUrlPattern}$globalAyahIndex.mp3"
    }

    fun release() {
        stopProgressTracker()
        isPrepared = false
        isPreparing = false
        try {
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.e(tag, "Error releasing MediaPlayer", e)
        }
        mediaPlayer = null
        scope.cancel()
    }
}
