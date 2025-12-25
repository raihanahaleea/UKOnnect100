package com.example.ukonnect2.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.Calendar
import java.util.concurrent.TimeUnit
import java.util.Date

private val REMINDER_OFFSET_MS = TimeUnit.MINUTES.toMillis(5)

private const val CHANNEL_ID_ABSENSI = "absensi_reminder_channel"
private const val CHANNEL_NAME_ABSENSI = "Pengingat Absensi"
private const val TAG = "AbsensiScheduler"

private const val ACTION_ABSENSI_MASUK = "com.example.ukonnect2.ACTION_ABSENSI_MASUK"
private const val ACTION_ABSENSI_PULANG = "com.example.ukonnect2.ACTION_ABSENSI_PULANG"


class AbsensiScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_ABSENSI,
                CHANNEL_NAME_ABSENSI,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Saluran untuk notifikasi pengingat absensi harian."
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun scheduleDailyReminders(
        targetMasukHour: Int = 20, // TARGET BARU: 20:10
        targetMasukMinute: Int = 10, // TARGET BARU: 10
        targetPulangHour: Int = 17,
        targetPulangMinute: Int = 0
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Izin Exact Alarm tidak diberikan. Absensi akan dijadwalkan (inexact repeating).")
        }

        // 1. Jadwalkan Pengingat MASUK (Notif 20:05)
        scheduleSingleDailyAlarm(
            targetHour = targetMasukHour,
            targetMinute = targetMasukMinute,
            action = ACTION_ABSENSI_MASUK,
            requestCode = 101,
            isRescheduling = false
        )

        // 2. Jadwalkan Pengingat PULANG (Notif 16:55)
        scheduleSingleDailyAlarm(
            targetHour = targetPulangHour,
            targetMinute = targetPulangMinute,
            action = ACTION_ABSENSI_PULANG,
            requestCode = 102,
            isRescheduling = false
        )

        Log.i(TAG, "Pengingat harian Absensi (Masuk & Pulang) telah dijadwalkan.")
    }

    internal fun scheduleSingleDailyAlarm(
        targetHour: Int,
        targetMinute: Int,
        action: String,
        requestCode: Int,
        isRescheduling: Boolean = false
    ) {
        val canUseExactAlarm = !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms())

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            timeInMillis = timeInMillis - REMINDER_OFFSET_MS

            if (isRescheduling || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, AbsensiReceiver::class.java).apply {
            this.action = action
            putExtra("ABSENSI_TYPE", if (action == ACTION_ABSENSI_MASUK) "Masuk" else "Pulang")
            putExtra("TARGET_HOUR", targetHour)
            putExtra("TARGET_MINUTE", targetMinute)
            putExtra("REQUEST_CODE", requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canUseExactAlarm) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
                Log.i(TAG, "Alarm EXACT $action dijadwalkan pada: ${Date(calendar.timeInMillis)}")
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException saat menjadwalkan alarm EXACT Absensi: ${e.message}")
            }
        } else {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
            Log.i(TAG, "Alarm INEXACT (repeating) $action dijadwalkan pada: ${Date(calendar.timeInMillis)}")
        }
    }

    fun cancelAllReminders() {
        cancelSingleReminder(101, ACTION_ABSENSI_MASUK)
        cancelSingleReminder(102, ACTION_ABSENSI_PULANG)
        Log.i(TAG, "Semua pengingat Absensi dibatalkan.")
    }

    private fun cancelSingleReminder(requestCode: Int, action: String) {
        val intent = Intent(context, AbsensiReceiver::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}