package com.example.houstonclock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.RingtoneManager

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        val list = Reminders.load(ctx)
        val r = list.find { it.id == id } ?: return

        val nm = ctx.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val channel = NotificationChannel("alarm", "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(sound, AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)

        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val snooze = PendingIntent.getBroadcast(
            ctx, r.id + 1,
            Intent(ctx, SnoozeReceiver::class.java)
                .putExtra("id", r.id).putExtra("note", r.note)
                .putExtra("zone", r.zone).putExtra("place", r.place),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val body = r.note.ifBlank { "Time's up!" }
        val n = Notification.Builder(ctx, "alarm")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏰ Reminder")
            .setContentText(body)
            .setSubText(r.place)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(ctx, android.R.drawable.ic_popup_reminder),
                "Snooze 10 min", snooze).build())
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT // keep ringing until dismissed
        nm.notify(r.id, n)

        if (r.daily) {
            r.triggerAt = Reminders.nextTrigger(r.hour, r.minute, r.zone)
            Reminders.save(ctx, list)
            Reminders.schedule(ctx, r)
        } else {
            list.remove(r)
            Reminders.save(ctx, list)
        }
        ClockWidget.refresh(ctx)
    }
}
