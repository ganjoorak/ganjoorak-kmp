package net.ganjoorak.app.ui.update

import io.ktor.client.HttpClient
import java.awt.Desktop
import java.net.URI
import net.ganjoorak.app.platform.copyText

/**
 * Desktop never installs an APK: the update sheet offers the GitHub release
 * page instead. Downloading an Android APK here would be useless.
 */
class DesktopUpdatePlatform : UpdatePlatform {
    override val canInstallApk: Boolean = false

    override suspend fun downloadApk(url: String, fileName: String, onProgress: (Long, Long) -> Unit): Boolean = false

    override fun startInstall(fileName: String): InstallStart = InstallStart.Failed("desktop")

    override fun canRequestInstall(): Boolean = true

    override fun openUnknownSourcesSettings() = Unit

    override fun openUrl(url: String) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
            } else {
                copyText(url)
            }
        } catch (e: Exception) {
            copyText(url)
        }
    }
}

actual fun createUpdatePlatform(http: HttpClient): UpdatePlatform = DesktopUpdatePlatform()
