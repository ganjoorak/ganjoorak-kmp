package net.ganjoorak.app.ui.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import net.ganjoorak.app.platform.AndroidPlatform
import java.io.File

class AndroidUpdatePlatform(private val http: HttpClient) : UpdatePlatform {
    private val context: Context get() = AndroidPlatform.context

    override val canInstallApk: Boolean = true

    private fun updatesDir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

    override suspend fun downloadApk(url: String, fileName: String, onProgress: (Long, Long) -> Unit): Boolean {
        val file = File(updatesDir(), fileName)
        return try {
            http.prepareGet(url).execute { response ->
                val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
                val channel: ByteReadChannel = response.bodyAsChannel()
                file.outputStream().buffered().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = channel.readAvailable(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
            }
            true
        } catch (e: CancellationException) {
            file.delete()
            throw e
        } catch (e: Exception) {
            file.delete()
            false
        }
    }

    override fun startInstall(fileName: String): InstallStart {
        val file = File(updatesDir(), fileName)
        if (!file.isFile) return InstallStart.Failed("فایل دانلودشده پیدا نشد.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            return InstallStart.NeedsUnknownSources
        }
        return try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            try {
                session.openWrite(file.name, 0, file.length()).use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                    session.fsync(out)
                }
                // The installer fills in the result extras, so the callback
                // PendingIntent must be mutable (Android 12+).
                val statusIntent = Intent(context, InstallStatusReceiver::class.java)
                val pending = PendingIntent.getBroadcast(
                    context, sessionId, statusIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
                session.commit(pending.intentSender)
            } finally {
                session.close()
            }
            InstallStart.Started
        } catch (e: Exception) {
            installViaView(file)
        }
    }

    /** Fallback when the installer session fails: the system package installer opens it. */
    private fun installViaView(file: File): InstallStart {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val view = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(view)
            InstallStart.Started
        } catch (e: Exception) {
            InstallStart.Failed("نصب آغاز نشد: ${e.message ?: "خطای نامشخص"}")
        }
    }

    override fun canRequestInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    override fun openUnknownSourcesSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    override fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

actual fun createUpdatePlatform(http: HttpClient): UpdatePlatform = AndroidUpdatePlatform(http)
