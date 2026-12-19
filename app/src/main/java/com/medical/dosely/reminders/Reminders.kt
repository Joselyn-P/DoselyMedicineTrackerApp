package com.medical.dosely.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.medical.dosely.MainActivity
import com.medical.dosely.data.repository.HomeRepository
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

private const val ALARM = "dosely.ALARM"
private const val TAKEN = "dosely.TAKEN"
private const val SNOOZE = "dosely.SNOOZE"

data class Reminder(val id: String, val at: Long, val text: String)

object Reminders {
    private fun prefs(context: Context) = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    private fun load(context: Context): Map<String, Reminder> =
        prefs(context).all.mapValues { (id, value) ->
            val json = JSONObject(value as String)
            Reminder(id, json.getLong("at"), json.getString("text"))
        }

    private fun pending(context: Context, action: String, id: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ReminderReceiver::class.java).setAction(action)
                .setData(Uri.parse("dosely://dose/$id")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun schedule(context: Context, reminder: Reminder) {
        prefs(context).edit().putString(
            reminder.id, JSONObject().put("at", reminder.at).put("text", reminder.text).toString()
        ).apply()
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = pending(context, ALARM, reminder.id)
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, intent)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, intent)
    }

    fun cancel(context: Context, id: String) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, ALARM, id))
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
        prefs(context).edit().remove(id).apply()
    }

    /** Used when signing out, so reminders don't keep appearing for a signed-out account. */
    fun cancelAll(context: Context) = load(context).keys.forEach { cancel(context, it) }

    fun restore(context: Context) = load(context).values
        .filter { it.at > System.currentTimeMillis() }
        .forEach { schedule(context, it) }

    suspend fun sync(context: Context, repository: HomeRepository, profileId: String) {
        TakenQueue.upload(context)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        for (i in 0L..6L) repository.generateDoses(profileId, today.plusDays(i), zone)

        val logs = repository.getDoseLogsForDay(
            profileId,
            today.atStartOfDay(zone).toInstant(),
            today.plusDays(7).atStartOfDay(zone).toInstant()
        )
        val saved = load(context)
        val now = System.currentTimeMillis()
        val queued = TakenQueue.all(context).keys
        val wanted = logs.filter { it.status == "pending" && it.id !in queued }.mapNotNull { log ->
            val due = OffsetDateTime.parse(log.scheduledAt).toInstant().toEpochMilli()
            val at = maxOf(due, saved[log.id]?.at ?: due)
            val med = log.medications
            if (at > now) Reminder(log.id, at, "${med.name} ${med.dosage}") else null
        }
        val keep = wanted.map { it.id }.toSet()
        val stillPending = logs.filter { it.status == "pending" && it.id !in queued }.map { it.id }.toSet()
        (saved.keys - keep - stillPending).forEach { cancel(context, it) }
        wanted.forEach { schedule(context, it) }
        checkStock(context, repository, profileId)
    }

    fun snooze(context: Context, id: String) {
        val text = load(context)[id]?.text ?: "Your medicine"
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
        schedule(context, Reminder(id, System.currentTimeMillis() + 15 * 60_000, text))
    }

    private suspend fun checkStock(context: Context, repository: HomeRepository, profileId: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val warned = context.getSharedPreferences("stock_warnings", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        repository.getStock(profileId).forEach { med ->
            val limit = med.refillAlertDays ?: return@forEach
            val count = med.pillCount ?: return@forEach
            val perDay = med.pillsPerDose * med.schedules.sumOf { it.daysOfWeek.size } / 7.0
            if (perDay <= 0 || count / perDay > limit || warned.getString(med.id, null) == today) return@forEach
            manager.createNotificationChannel(
                NotificationChannel("stock", "Low stock", NotificationManager.IMPORTANCE_DEFAULT))
            manager.notify(med.id.hashCode(), NotificationCompat.Builder(context, "stock")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Running low: ${med.name}")
                .setContentText("About ${(count / perDay).toInt()} days left")
                .build())
            warned.edit().putString(med.id, today).apply()
        }
    }

    fun show(context: Context, id: String, title: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("doses", "Medicine reminders", NotificationManager.IMPORTANCE_HIGH))
        val text = load(context)[id]?.text ?: "Open Dosely"
        val open = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(id.hashCode(), NotificationCompat.Builder(context, "doses")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .addAction(0, "Taken", pending(context, TAKEN, id))
            .addAction(0, "Snooze 15 min", pending(context, SNOOZE, id))
            .build())
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) return Reminders.restore(context)
        val id = intent.data?.lastPathSegment ?: return
        when (intent.action) {
            ALARM -> Reminders.show(context, id, "Time for your medicine")
            SNOOZE -> Reminders.snooze(context, id)
            TAKEN -> {
                TakenQueue.add(context, id)
                Reminders.cancel(context, id)
            }
        }
    }
}