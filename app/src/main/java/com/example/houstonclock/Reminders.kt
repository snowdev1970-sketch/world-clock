package com.example.houstonclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZoneId
import java.time.ZonedDateTime

/** User choices. Default place: Texas, United States (Houston time). */
object Settings {
    private fun p(ctx: Context) = ctx.getSharedPreferences("settings", 0)
    fun zone(ctx: Context) = p(ctx).getString("zone", "America/Chicago")!!
    fun country(ctx: Context) = p(ctx).getString("country", "United States")!!
    fun region(ctx: Context) = p(ctx).getString("region", "Texas")!!
    fun flag(ctx: Context) = p(ctx).getString("flag", "🇺🇸")!!
    fun label(ctx: Context) = "${flag(ctx)} ${region(ctx)}, ${country(ctx)}"
    fun theme(ctx: Context) = p(ctx).getInt("theme", 0)
    fun use24(ctx: Context) = p(ctx).getBoolean("use24", false)

    fun setPlace(ctx: Context, pl: Place) {
        p(ctx).edit().putString("zone", pl.zone).putString("country", pl.country)
            .putString("region", pl.region).putString("flag", pl.flag).apply()
    }
    fun setTheme(ctx: Context, i: Int) = p(ctx).edit().putInt("theme", i).apply()
    fun setUse24(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("use24", v).apply()
}

data class Reminder(
    val id: Int, val hour: Int, val minute: Int,
    val note: String, val daily: Boolean, var triggerAt: Long,
    val zone: String, val place: String
)

object Reminders {
    private const val PREFS = "reminders"

    fun load(ctx: Context): MutableList<Reminder> {
        val out = mutableListOf<Reminder>()
        val raw = ctx.getSharedPreferences(PREFS, 0).getString("list", "[]") ?: "[]"
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(Reminder(o.getInt("id"), o.getInt("h"), o.getInt("m"),
                o.getString("note"), o.getBoolean("daily"), o.getLong("t"),
                o.optString("z", "America/Chicago"), o.optString("p", "Houston")))
        }
        return out
    }

    fun save(ctx: Context, list: List<Reminder>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("h", it.hour).put("m", it.minute)
                .put("note", it.note).put("daily", it.daily).put("t", it.triggerAt)
                .put("z", it.zone).put("p", it.place))
        }
        ctx.getSharedPreferences(PREFS, 0).edit().putString("list", arr.toString()).apply()
    }

    fun nextTrigger(h: Int, m: Int, zone: String): Long {
        val z = ZoneId.of(zone)
        val now = ZonedDateTime.now(z)
        var t = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t.toInstant().toEpochMilli()
    }

    private fun pending(ctx: Context, id: Int) = PendingIntent.getBroadcast(
        ctx, id, Intent(ctx, AlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(ctx: Context, r: Reminder) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val show = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(r.triggerAt, show), pending(ctx, r.id))
    }

    fun cancel(ctx: Context, id: Int) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, id))
    }

    fun rescheduleAll(ctx: Context) {
        val list = load(ctx)
        list.forEach {
            if (it.triggerAt <= System.currentTimeMillis())
                it.triggerAt = nextTrigger(it.hour, it.minute, it.zone)
            schedule(ctx, it)
        }
        save(ctx, list)
    }
}
