package net.ganjoorak.app.ui.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

/**
 * Receives the PackageInstaller session result. Success needs no feedback —
 * the system installer already shows the new app. Failures get a toast: the
 * sheet that started the install is already gone by then.
 */
class InstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        if (status != PackageInstaller.STATUS_SUCCESS) {
            Toast.makeText(context, "نصب به‌روزرسانی ناموفق بود.", Toast.LENGTH_LONG).show()
        }
    }
}
