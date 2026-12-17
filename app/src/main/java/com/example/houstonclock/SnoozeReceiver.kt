package com.example.houstonclock

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SnoozeReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        ctx.getSystemService(NotificationManager::class.java)
            .cancel(intent.getIntExtra("id", 0))
        val at = System.currentTimeMillis() + 10 * 60 * 1000
        val r = Reminder(
            (System.currentTimeMillis() / 1000).toInt(), 0, 0,
            intent.getStringExtra("note") ?: "", false, at,
            intent.getStringExtra("zone") ?: "UTC", intent.getStringExtra("place") ?: ""
        )
        val list = Reminders.load(ctx)
        list.add(r)
        Reminders.save(ctx, list)
        Reminders.schedule(ctx, r)
        ClockWidget.refresh(ctx)
    }
}
