package net.ganjoorak.app.ui.update

import io.ktor.client.HttpClient

/** Outcome of asking the platform to install a downloaded APK. */
sealed interface InstallStart {
    /** The system installer took over (it shows its own confirmation). */
    data object Started : InstallStart
    /** The user must first allow "install unknown apps" for Ganjoorak in system settings. */
    data object NeedsUnknownSources : InstallStart
    data class Failed(val message: String) : InstallStart
}

/** Android-only work the updater needs; the desktop actual never installs an APK. */
interface UpdatePlatform {
    /** False on desktop: the UI offers a GitHub link instead of a download. */
    val canInstallApk: Boolean
    /** Downloads [url] to the platform's update cache as [fileName]; false on any failure (partial file removed). */
    suspend fun downloadApk(url: String, fileName: String, onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit): Boolean
    /** Starts the install of a previously downloaded [fileName]. */
    fun startInstall(fileName: String): InstallStart
    /** False where the per-app unknown-sources setting does not exist. */
    fun canRequestInstall(): Boolean
    /** Opens the system "install unknown apps" setting for this app. */
    fun openUnknownSourcesSettings()
    /** Opens [url] in the system browser. */
    fun openUrl(url: String)
}

expect fun createUpdatePlatform(http: HttpClient): UpdatePlatform
