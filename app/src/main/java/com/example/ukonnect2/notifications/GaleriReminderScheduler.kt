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
import java.util.Date

private const val CHANNEL_ID_GALERI = "galeri_reminder_channel"
private const val CHANNEL_NAME_GALERI = "Pengingat Galeri"
private const val TAG = "GaleriScheduler"
private const val REQUEST_CODE_GALERI = 301

class GaleriReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = context.getSharedPreferences("galeri_reminder", Context.MODE_PRIVATE)

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_GALERI,
                CHANNEL_NAME_GALERI,
                NotificationManager.IMPORTANCE_LOW
            )
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun scheduleDailyCheck(
        deadlineHour: Int = 18,
        deadlineMinute: Int = 10
    ) {

        prefs.edit()
            .putInt("deadline_hour", deadlineHour)
            .putInt("deadline_minute", deadlineMinute)
            .apply()

        val notifTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, deadlineHour)
            set(Calendar.MINUTE, deadlineMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DATE, 1)
            }
        }

        val intent = Intent(context, GaleriReceiver::class.java)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_GALERI,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExactAlarm = !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms())

        if (canUseExactAlarm) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    notifTime.timeInMillis,
                    pendingIntent
                )
                Log.i(TAG, "Galeri alarm EXACT dijadwalkan: ${Date(notifTime.timeInMillis)}")
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException saat menjadwalkan alarm EXACT Galeri: ${e.message}")
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                notifTime.timeInMillis,
                pendingIntent
            )
            Log.i(TAG, "Galeri alarm NON-EXACT dijadwalkan: ${Date(notifTime.timeInMillis)}")
        }
    }

    fun rescheduleFromStoredTime() {
        val hour = prefs.getInt("deadline_hour", 18)
        val minute = prefs.getInt("deadline_minute", 10)
        scheduleDailyCheck(hour, minute)
    }
}