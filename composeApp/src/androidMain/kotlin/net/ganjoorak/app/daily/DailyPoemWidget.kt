package net.ganjoorak.app.daily

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.local.DailyPoem

/**
 * Daily-poem home-screen widget, built with Glance. It shows the stored poem of the day and
 * opens that poem on tap. Updates come from the daily worker and from the app (after a
 * re-pick) through [updateDailyPoemWidgets]; `updatePeriodMillis` stays 0, so the system
 * never wakes the app for it.
 *
 * Glance runs on WorkManager and Room, which R8 can strip in release builds; the keep rules
 * in `androidApp/proguard-rules.pro` guard that, and a minified release build is the check.
 */
class DailyPoemWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyPoemWidget()
}

class DailyPoemWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val poem = runCatching { AppGraph.instance.dailyPoem.dailyPoem.value }.getOrNull()
        provideContent { DailyPoemContent(context, poem) }
    }
}

/** Redraws every widget instance from the stored poem of the day. */
suspend fun updateDailyPoemWidgets(context: Context) {
    DailyPoemWidget().updateAll(context)
}

private val WidgetBackground = Color(0xE8F5F0E6)
private val PoetColor = Color(0xFF212121)
private val LinesColor = Color(0xFF424242)

@Composable
private fun DailyPoemContent(context: Context, poem: DailyPoem?) {
    val heading = if (poem == null) "گنجورک" else "${poem.poetName} — ${poem.title}"
    val body = poem?.lines?.joinToString("\n") ?: "شعر امروز هنوز انتخاب نشده است؛ برنامه را باز کنید."
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(WidgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openPoemIntent(context, poem?.ref))),
    ) {
        Text(
            heading,
            modifier = GlanceModifier.fillMaxWidth(),
            style = TextStyle(
                color = ColorProvider(day = PoetColor, night = PoetColor),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
            ),
        )
        Text(
            body,
            modifier = GlanceModifier.fillMaxWidth().padding(top = 4.dp),
            maxLines = 4,
            style = TextStyle(
                color = ColorProvider(day = LinesColor, night = LinesColor),
                fontSize = 15.sp,
                textAlign = TextAlign.Right,
            ),
        )
    }
}

/** [net.ganjoorak.app.platform.refreshDailyPoemWidget] is implemented in `platform/DailyPoemPlatform.android.kt`. */
