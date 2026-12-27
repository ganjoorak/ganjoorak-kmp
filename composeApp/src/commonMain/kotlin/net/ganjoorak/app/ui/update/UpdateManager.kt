package net.ganjoorak.app.ui.update

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.ganjoorak.app.data.local.SettingsStore
import net.ganjoorak.app.data.remote.json
import net.ganjoorak.app.platform.appVersion
import net.ganjoorak.app.platform.currentTimeMillis

private const val GITHUB_REPO = "ganjoorak/ganjoorak-kmp"
private const val LATEST_RELEASE_URL = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"
private const val AUTO_CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000

/** File name of the downloaded APK for [info], inside the platform's update cache. */
fun updateApkFileName(info: UpdateInfo): String = "ganjoorak-${info.versionCode}.apk"

/**
 * Checks the latest GitHub release, downloads the APK and hands it to the
 * system installer. Quiet when up to date: the automatic check (at most once
 * a day, on app start) never shows anything unless an update is available,
 * and a version the user dismissed with «بعداً» is not offered again until a
 * newer one appears. The system installer always shows its own confirmation;
 * nothing is ever installed silently.
 */
class UpdateManager(
    private val http: HttpClient,
    private val settings: SettingsStore,
    private val platform: UpdatePlatform,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val state: StateFlow<UpdateStatus> = _state.asStateFlow()

    /** False on desktop: the UI offers a GitHub link instead of a download. */
    val canInstallApk: Boolean get() = platform.canInstallApk

    private var downloadJob: Job? = null

    /** Fire-and-forget check for UI call sites (Settings row, app start). */
    fun checkAsync(force: Boolean = false) {
        scope.launch { check(force) }
    }

    suspend fun check(force: Boolean = false) {
        val current = _state.value
        if (current is UpdateStatus.Checking || current is UpdateStatus.Downloading) return
        val now = currentTimeMillis()
        val stored = settings.settings.value
        if (!force && now - stored.lastUpdateCheckMillis < AUTO_CHECK_INTERVAL_MILLIS) return
        _state.value = UpdateStatus.Checking
        try {
            val release = http.get(LATEST_RELEASE_URL) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
            }.json<GithubReleaseDto>()
            val tag = release.tag_name
            if (tag.isBlank()) throw IllegalStateException("release has no tag")
            val metadata = http.get("https://github.com/$GITHUB_REPO/releases/download/$tag/update.json")
                .json<UpdateMetadataDto>()
            if (metadata.versionCode <= 0) throw IllegalStateException("update.json has no versionCode")
            settings.update { it.copy(lastUpdateCheckMillis = now) }
            val installed = appVersion()
            val newer = if (installed.versionCode > 0) {
                metadata.versionCode > installed.versionCode
            } else {
                metadata.versionName.isNotBlank() && metadata.versionName != installed.versionName
            }
            if (!newer) {
                _state.value = UpdateStatus.UpToDate
                return
            }
            if (!force && metadata.versionCode == stored.skippedUpdateVersionCode) {
                _state.value = UpdateStatus.Idle
                return
            }
            val apkAsset = release.assets.firstOrNull { it.name == metadata.apk }
            val apkUrl = apkAsset?.browser_download_url
                ?: "https://github.com/$GITHUB_REPO/releases/download/$tag/${metadata.apk}"
            val apkSize = (apkAsset?.size ?: metadata.apkSize).takeIf { it > 0 } ?: metadata.apkSize
            _state.value = UpdateStatus.Available(
                UpdateInfo(
                    tag = tag,
                    versionName = metadata.versionName,
                    versionCode = metadata.versionCode,
                    apkUrl = apkUrl,
                    apkSizeBytes = apkSize,
                    releaseUrl = release.html_url.ifBlank { "https://github.com/$GITHUB_REPO/releases/tag/$tag" },
                    notes = release.body.orEmpty(),
                ),
            )
        } catch (e: Exception) {
            _state.value = UpdateStatus.Failed("بررسی به‌روزرسانی ناموفق بود. اتصال اینترنت را بررسی کنید.", manual = force)
        }
    }

    /** Starts (or restarts) the APK download for [info]; progress flows through [state]. */
    fun download(info: UpdateInfo) {
        if (_state.value is UpdateStatus.Downloading) return
        downloadJob = scope.launch {
            _state.value = UpdateStatus.Downloading(info, 0f, 0, info.apkSizeBytes)
            val ok = try {
                platform.downloadApk(info.apkUrl, updateApkFileName(info)) { downloaded, total ->
                    val progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
                    _state.value = UpdateStatus.Downloading(info, progress, downloaded, total)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            _state.value = if (ok) UpdateStatus.Downloaded(info) else UpdateStatus.Failed("دانلود به‌روزرسانی ناموفق بود.", manual = true)
        }
    }

    /** Cancels an in-flight download and drops back to idle. */
    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        if (_state.value is UpdateStatus.Downloading) _state.value = UpdateStatus.Idle
    }

    /** Hands the downloaded APK to the system installer. */
    fun install(info: UpdateInfo) {
        scope.launch {
            when (val result = platform.startInstall(updateApkFileName(info))) {
                InstallStart.Started -> {
                    // The system installer owns the rest; a cancelled system
                    // install counts as «بعداً» so the user is not nagged.
                    settings.update { it.copy(skippedUpdateVersionCode = info.versionCode) }
                    _state.value = UpdateStatus.Installing
                }
                InstallStart.NeedsUnknownSources -> _state.value = UpdateStatus.NeedsPermission(info)
                is InstallStart.Failed -> _state.value = UpdateStatus.Failed(result.message, manual = true)
            }
        }
    }

    /** «بعداً»: don't offer this version again until a newer one appears. */
    fun later(info: UpdateInfo) {
        settings.update { it.copy(skippedUpdateVersionCode = info.versionCode) }
        _state.value = UpdateStatus.Idle
    }

    /** Dismisses the prompt; cancels a download in flight. */
    fun dismiss() {
        cancelDownload()
        _state.value = UpdateStatus.Idle
    }

    fun openInstallSettings() = platform.openUnknownSourcesSettings()
    fun openReleasePage(info: UpdateInfo) = platform.openUrl(info.releaseUrl)
}
