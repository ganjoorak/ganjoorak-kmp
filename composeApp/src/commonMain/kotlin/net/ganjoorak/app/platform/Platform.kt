package net.ganjoorak.app.platform

/** Minimal audio playback surface implemented per platform. */
interface AudioPlayer {
    /** False where in-app playback isn't available; [load] then hands the URL to the system. */
    val isSupported: Boolean
    val isPlaying: Boolean
    val isBuffering: Boolean
    val isEnded: Boolean
    val positionMs: Long
    val durationMs: Long

    /** False where the engine cannot change rate (desktop Clip); speed UI hides then. */
    val supportsPlaybackSpeed: Boolean get() = false

    fun load(url: String)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun stop()

    /** No-op where [supportsPlaybackSpeed] is false. */
    fun setPlaybackSpeed(speed: Float) {}
}

expect fun createAudioPlayer(): AudioPlayer

expect fun httpEngine(): io.ktor.client.engine.HttpClientEngineFactory<*>

/** Shares [text] through the system sheet. Returns false when it was copied to the clipboard instead. */
expect fun shareText(text: String, title: String): Boolean

expect fun copyText(text: String)

/** PNG bytes of [image]. */
expect fun encodePng(image: androidx.compose.ui.graphics.ImageBitmap): ByteArray

/**
 * Hands a PNG to the system: the share sheet on Android, a save dialog on desktop.
 * Returns a message to show the user, or null when the system UI takes over.
 */
expect fun shareImage(png: ByteArray, fileName: String): String?

import net.ganjoorak.app.ui.update.AppVersion

/** Installed app identity; versionCode 0 means "unknown" (desktop has no Android versionCode). */
expect fun appVersion(): AppVersion

/** Wall-clock milliseconds since the Unix epoch. */
expect fun currentTimeMillis(): Long

/** Durable storage for offline poems and books; lives in app data, never cacheDir. */
expect fun offlineByteStore(): net.ganjoorak.app.data.offline.ByteStore

/**
 * Desktop windows get a floating vertical destination bar on the physical right.
 * Phones get the same destinations in a floating bottom bar. A desktop QA hook,
 * `ganjoorak.nav=bar` or `GANJOORAK_NAV=bar`, forces the phone layout.
 */
expect val usesSideNavigation: Boolean

/** True on desktop targets (JVM), false on Android. Twine's bottom bar uses a 16dp scaffold bottom padding on desktop instead of the phone's 12dp + gesture inset. */
expect val isDesktop: Boolean
