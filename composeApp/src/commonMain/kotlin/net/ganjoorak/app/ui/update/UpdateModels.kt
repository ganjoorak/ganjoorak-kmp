package net.ganjoorak.app.ui.update

import kotlinx.serialization.Serializable

/** Installed app identity. versionCode 0 means "unknown" (desktop has no Android versionCode). */
data class AppVersion(val versionCode: Long, val versionName: String)

/** What the in-app updater offers the user. */
data class UpdateInfo(
    val tag: String,
    val versionName: String,
    val versionCode: Long,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val releaseUrl: String,
    val notes: String,
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val info: UpdateInfo) : UpdateStatus
    data class Downloading(val info: UpdateInfo, val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : UpdateStatus
    data class Downloaded(val info: UpdateInfo) : UpdateStatus
    data object Installing : UpdateStatus
    data class NeedsPermission(val info: UpdateInfo) : UpdateStatus
    data class Failed(val message: String, val manual: Boolean) : UpdateStatus
}

/** Whether the update prompt (sheet) is shown for this status. Failures only surface when the user asked. */
val UpdateStatus.showPrompt: Boolean
    get() = when (this) {
        is UpdateStatus.Available, is UpdateStatus.Downloading, is UpdateStatus.Downloaded,
        is UpdateStatus.Installing, is UpdateStatus.NeedsPermission -> true
        is UpdateStatus.Failed -> manual
        else -> false
    }

@Serializable
data class GithubReleaseDto(
    val tag_name: String = "",
    val name: String? = null,
    val body: String? = null,
    val html_url: String = "",
    val assets: List<GithubAssetDto> = emptyList(),
)

@Serializable
data class GithubAssetDto(
    val name: String = "",
    val browser_download_url: String = "",
    val size: Long = 0,
)

/** `update.json`, published as a release asset by release.yml (see its "Write update metadata" step). */
@Serializable
data class UpdateMetadataDto(
    val versionCode: Long = 0,
    val versionName: String = "",
    val tag: String = "",
    val apk: String = "androidApp-release.apk",
    val apkSize: Long = 0,
)
