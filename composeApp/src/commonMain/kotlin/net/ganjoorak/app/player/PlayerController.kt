package net.ganjoorak.app.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.PoemRepository
import net.ganjoorak.app.data.Recitation
import net.ganjoorak.app.data.VerseTiming
import net.ganjoorak.app.platform.AudioPlayer

data class PlayerState(
    val poemRef: PoemRef? = null,
    val poemTitle: String = "",
    val poetName: String = "",
    val poetImageUrl: String? = null,
    val recitation: Recitation? = null,
    val recitations: List<Recitation> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val activeVerseOrder: Int? = null,
    /** Twine's playback speed (1f default); kept across tracks, applied on every play. */
    val playbackSpeed: Float = 1f,
    /** Twine's sleep timer; [sleepTimerRemainingMs] is -1 while EndOfTrack waits for the track to end. */
    val sleepTimer: SleepTimerOption = SleepTimerOption.None,
    val sleepTimerRemainingMs: Long? = null,
) {
    val isActive: Boolean get() = recitation != null
    val recitationIndex: Int get() = recitations.indexOfFirst { it.id == recitation?.id }
    val hasPreviousRecitation: Boolean get() = recitationIndex > 0
    val hasNextRecitation: Boolean get() = recitationIndex >= 0 && recitationIndex < recitations.lastIndex
}

/** Twine's sleep-timer options (AudioPlayer.kt): off, stop at the end of the track, or after N minutes. */
sealed interface SleepTimerOption {
    data object None : SleepTimerOption
    data object EndOfTrack : SleepTimerOption
    data class Minutes(val minutes: Int) : SleepTimerOption
}

/** Twine's speed cycle (ReaderPage.kt): 0.5 → 1 → 1.5 → 2 → 0.5. */
fun nextPlaybackSpeed(currentSpeed: Float): Float =
    when (currentSpeed) {
        0.5f -> 1f
        1f -> 1.5f
        1.5f -> 2f
        2f -> 0.5f
        else -> 1f
    }

/** Finds the verse being recited at [positionMs], given timings sorted by start. */
fun activeVerseAt(timings: List<VerseTiming>, positionMs: Long): Int? {
    if (timings.isEmpty() || positionMs < timings.first().startMs) return null
    var low = 0
    var high = timings.lastIndex
    while (low < high) {
        val mid = (low + high + 1) / 2
        if (timings[mid].startMs <= positionMs) low = mid else high = mid - 1
    }
    return timings[low].verseOrder.takeIf { it > 0 }
}

/** App-wide recitation player shared by the feed, poem screen and mini player. Main thread only. */
class PlayerController(
    private val player: AudioPlayer,
    private val repository: PoemRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    val isSupported: Boolean get() = player.isSupported

    /** False on desktop (the Clip engine has no rate control); the speed button hides then. */
    val supportsPlaybackSpeed: Boolean get() = player.supportsPlaybackSpeed

    private var timings: List<VerseTiming> = emptyList()
    private var ticker: Job? = null
    private var timingJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var currentPoem: Poem? = null

    fun play(poem: Poem, recitation: Recitation = poem.recitations.first()) {
        if (!player.isSupported) {
            player.load(recitation.mp3Url)
            return
        }
        val current = _state.value
        if (current.poemRef == poem.ref && current.recitation?.id == recitation.id) {
            if (!current.isPlaying) resume()
            return
        }
        timings = emptyList()
        timingJob?.cancel()
        if (recitation.inSync) {
            timingJob = scope.launch {
                timings = runCatching { repository.timings(recitation.id) }.getOrDefault(emptyList())
            }
        }
        currentPoem = poem
        // Speed and sleep timer survive track changes (Twine keeps them on
        // the player, not the track); capture before the state is replaced.
        val speed = _state.value.playbackSpeed
        val timer = _state.value.sleepTimer
        val timerRemaining = _state.value.sleepTimerRemainingMs
        player.load(recitation.mp3Url)
        player.setPlaybackSpeed(speed)
        player.play()
        _state.value = PlayerState(
            poemRef = poem.ref,
            poemTitle = poem.title,
            poetName = poem.poetName,
            poetImageUrl = poem.poetImageUrl,
            recitation = recitation,
            recitations = poem.recitations,
            isPlaying = true,
            isBuffering = true,
            playbackSpeed = speed,
            sleepTimer = timer,
            sleepTimerRemainingMs = timerRemaining,
        )
        startTicker()
    }

    fun toggle() {
        if (_state.value.isPlaying) pause() else resume()
    }

    fun pause() {
        player.pause()
        _state.update { it.copy(isPlaying = false) }
    }

    fun resume() {
        if (!_state.value.isActive) return
        if (player.isEnded) player.seekTo(0)
        player.play()
        _state.update { it.copy(isPlaying = true) }
        startTicker()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs)
        _state.update { it.copy(positionMs = positionMs, activeVerseOrder = activeVerseAt(timings, positionMs)) }
    }

    /** Twine's ±30s skip: jumps [deltaMs] from the current position, clamped to the track. */
    fun seekBy(deltaMs: Long) {
        val state = _state.value
        if (!state.isActive || state.durationMs <= 0) return
        seekTo((state.positionMs + deltaMs).coerceIn(0, state.durationMs))
    }

    /** Twine's speed: no-op on engines that cannot change rate (desktop). */
    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
        _state.update { it.copy(playbackSpeed = speed) }
    }

    /**
     * Twine's sleep timer (AndroidAudioPlayer.setSleepTimer): the countdown
     * runs on wall-clock time, ticking once a second; on expiry it pauses
     * and resets to [SleepTimerOption.None]. EndOfTrack is a -1ms marker —
     * the ticker stops the player when the recitation ends instead.
     */
    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        when (option) {
            SleepTimerOption.None -> {
                _state.update { it.copy(sleepTimer = SleepTimerOption.None, sleepTimerRemainingMs = null) }
            }
            SleepTimerOption.EndOfTrack -> {
                _state.update { it.copy(sleepTimer = SleepTimerOption.EndOfTrack, sleepTimerRemainingMs = -1L) }
            }
            is SleepTimerOption.Minutes -> {
                val millis = option.minutes * 60_000L
                _state.update { it.copy(sleepTimer = option, sleepTimerRemainingMs = millis) }
                sleepTimerJob = scope.launch {
                    var remaining = millis
                    while (remaining > 0) {
                        delay(1000)
                        remaining -= 1000
                        _state.update { it.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0)) }
                    }
                    pause()
                    _state.update { it.copy(sleepTimer = SleepTimerOption.None, sleepTimerRemainingMs = null) }
                }
            }
        }
    }

    /** Jumps to the moment a verse is recited; does nothing when timings are unknown. */
    fun seekToVerse(verseOrder: Int) {
        val timing = timings.firstOrNull { it.verseOrder == verseOrder } ?: return
        seekTo(timing.startMs)
        if (!_state.value.isPlaying) resume()
    }

    fun stop() {
        ticker?.cancel()
        timingJob?.cancel()
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        player.stop()
        timings = emptyList()
        currentPoem = null
        _state.value = PlayerState()
    }

    /** Plays the previous recitation of the current poem, if any. */
    fun playPrevious() {
        val poem = currentPoem ?: return
        val index = _state.value.recitationIndex
        if (index > 0) play(poem, poem.recitations[index - 1])
    }

    /** Plays the next recitation of the current poem, if any. */
    fun playNext() {
        val poem = currentPoem ?: return
        val index = _state.value.recitationIndex
        if (index >= 0 && index < poem.recitations.lastIndex) play(poem, poem.recitations[index + 1])
    }

    fun playRecitation(recitation: Recitation) {
        val poem = currentPoem ?: return
        play(poem, recitation)
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                val position = player.positionMs
                val ended = player.isEnded
                _state.update {
                    it.copy(
                        isPlaying = player.isPlaying || (it.isPlaying && !ended),
                        isBuffering = player.isBuffering,
                        positionMs = position,
                        durationMs = player.durationMs.coerceAtLeast(0),
                        activeVerseOrder = if (ended) null else activeVerseAt(timings, position),
                    )
                }
                if (ended) {
                    // EndOfTrack sleep timer: Twine clears the -1 marker at
                    // track end; we stop the player outright, which also
                    // clears the timer and hides the chip.
                    if (_state.value.sleepTimer is SleepTimerOption.EndOfTrack) {
                        stop()
                    } else {
                        _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    }
                    break
                }
                delay(200)
            }
        }
    }
}
