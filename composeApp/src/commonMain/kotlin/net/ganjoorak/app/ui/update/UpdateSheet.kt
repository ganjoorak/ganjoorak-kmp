package net.ganjoorak.app.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.util.toPersianDigits

/** Body of the update prompt, hosted in an AdaptiveSheet by AppShell. */
@Composable
fun UpdateSheetContent(state: UpdateStatus, manager: UpdateManager) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
        when (state) {
            is UpdateStatus.Available -> AvailableContent(state.info, manager)
            is UpdateStatus.Downloading -> DownloadingContent(state, manager)
            is UpdateStatus.Downloaded -> DownloadedContent(state.info, manager)
            UpdateStatus.Installing -> {
                SheetTitle("در حال نصب")
                SheetBody("پنجرهٔ نصب سیستم را تأیید کنید تا نسخهٔ جدید جایگزین شود.")
                SheetButtons {
                    TextButton(onClick = { manager.dismiss() }) { Text("بستن") }
                }
            }
            is UpdateStatus.NeedsPermission -> {
                SheetTitle("اجازهٔ نصب لازم است")
                SheetBody("برای نصب نسخهٔ دانلودشده از گیت‌هاب، در تنظیمات سیستم اجازهٔ «نصب برنامه‌های ناشناس» را برای گنجورک فعال کنید، بعد دوباره «نصب» را بزنید.")
                SheetButtons {
                    TextButton(onClick = { manager.dismiss() }) { Text("لغو") }
                    TextButton(onClick = { manager.openInstallSettings() }) { Text("باز کردن تنظیمات") }
                    Button(onClick = { manager.install(state.info) }) { Text("نصب") }
                }
            }
            is UpdateStatus.Failed -> {
                SheetTitle("به‌روزرسانی ناموفق بود")
                SheetBody(state.message)
                SheetButtons {
                    TextButton(onClick = { manager.dismiss() }) { Text("بستن") }
                    Button(onClick = { manager.checkAsync(force = true) }) { Text("تلاش دوباره") }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun AvailableContent(info: UpdateInfo, manager: UpdateManager) {
    SheetTitle("نسخهٔ جدید در دسترس است")
    val size = formatMegabytes(info.apkSizeBytes)
    SheetBody("گنجورک ${info.versionName.toPersianDigits()}${if (size.isNotEmpty()) " — $size" else ""}")
    if (info.notes.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(
            info.notes.take(600),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState()),
        )
    }
    SheetButtons {
        TextButton(onClick = { manager.later(info) }) { Text("بعداً") }
        if (manager.canInstallApk) {
            Button(onClick = { manager.download(info) }) { Text("دانلود و نصب") }
        } else {
            Button(onClick = { manager.openReleasePage(info) }) { Text("مشاهده در گیت‌هاب") }
        }
    }
}

@Composable
private fun DownloadingContent(state: UpdateStatus.Downloading, manager: UpdateManager) {
    SheetTitle("در حال دانلود به‌روزرسانی")
    LinearProgressIndicator(progress = state.progress, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    val total = formatMegabytes(state.totalBytes)
    SheetBody(
        if (state.totalBytes > 0) "${formatMegabytes(state.downloadedBytes)} از $total"
        else formatMegabytes(state.downloadedBytes),
    )
    SheetButtons {
        TextButton(onClick = { manager.cancelDownload() }) { Text("لغو") }
    }
}

@Composable
private fun DownloadedContent(info: UpdateInfo, manager: UpdateManager) {
    SheetTitle("دانلود کامل شد")
    SheetBody("نسخهٔ ${info.versionName.toPersianDigits()} آمادهٔ نصب است. نصب را سیستم تأیید می‌کند.")
    SheetButtons {
        TextButton(onClick = { manager.later(info) }) { Text("بعداً") }
        Button(onClick = { manager.install(info) }) { Text("نصب") }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SheetBody(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SheetButtons(content: @Composable () -> Unit) {
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { content() }
}

private fun formatMegabytes(bytes: Long): String {
    if (bytes <= 0) return ""
    val mb = bytes / 1_000_000.0
    val text = if (mb >= 10) mb.toInt().toString() else "%.1f".format(mb)
    return text.toPersianDigits().replace(".", "٫") + " مگابایت"
}
