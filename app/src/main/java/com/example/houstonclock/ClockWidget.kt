package com.example.houstonclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ClockWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val zone = Settings.zone(ctx)
        val th = Themes.get(Settings.theme(ctx))
        val use24 = Settings.use24(ctx)
        val timeFmt = if (use24) "HH:mm" else "h:mm"

        val next = Reminders.load(ctx).minByOrNull { it.triggerAt }
        val text = if (next == null) "No alarms set" else {
            val pat = if (use24) "EEE HH:mm" else "EEE h:mm a"
            val t = DateTimeFormatter.ofPattern(pat)
                .format(Instant.ofEpochMilli(next.triggerAt).atZone(ZoneId.of(next.zone)))
            "⏰ $t" + if (next.note.isNotBlank()) " · ${next.note}" else ""
        }

        for (id in ids) {
            val v = RemoteViews(ctx.packageName, R.layout.widget_clock)
            v.setInt(R.id.root, "setBackgroundResource", th.bg)
            v.setInt(R.id.next, "setBackgroundResource", th.pill)

            for (cid in intArrayOf(R.id.clock, R.id.ampm, R.id.date)) {
                v.setString(cid, "setTimeZone", zone)
            }
            v.setCharSequence(R.id.clock, "setFormat12Hour", timeFmt)
            v.setCharSequence(R.id.clock, "setFormat24Hour", timeFmt)
            v.setViewVisibility(R.id.ampm, if (use24) View.GONE else View.VISIBLE)

            v.setTextColor(R.id.clock, th.time)
            v.setTextColor(R.id.ampm, th.text)
            v.setTextColor(R.id.date, th.text)
            v.setTextColor(R.id.loc, th.sub)
            v.setTextColor(R.id.next, th.text)

            v.setTextViewText(R.id.loc, Settings.label(ctx))
            v.setTextViewText(R.id.next, text)
            v.setOnClickPendingIntent(R.id.root, open)
            mgr.updateAppWidget(id, v)
        }
    }

    companion object {
        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, ClockWidget::class.java))
            ClockWidget().onUpdate(ctx, mgr, ids)
        }
    }
}
