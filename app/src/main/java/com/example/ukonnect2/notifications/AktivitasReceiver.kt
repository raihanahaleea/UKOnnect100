package com.example.ukonnect2.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ukonnect2.R

private const val CHANNEL_ID_AKTIVITAS = "aktivitas_reminder_channel"
private const val TAG = "AktivitasReceiver"

private const val ACTION_AKTIVITAS_REMINDER =
    "com.example.ukonnect2.ACTION_AKTIVITAS_REMINDER"

private const val ACTION_AKTIVITAS_DAILY_CHECK =
    "com.example.ukonnect2.ACTION_AKTIVITAS_DAILY_CHECK"

class AktivitasReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        val action = intent.action
        Log.d(TAG, "onReceive action=$action")

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (action) {
            ACTION_AKTIVITAS_REMINDER -> {
                val activityId = intent.getIntExtra("ACTIVITAS_ID", 0)
                val title = intent.getStringExtra("ACTIVITAS_TITLE") ?: "Aktivitas Terjadwal"

                if (activityId == 0) return

                val notification = NotificationCompat.Builder(context, CHANNEL_ID_AKTIVITAS)
                    .setSmallIcon(R.drawable.ic_calendar)
                    .setContentTitle("🔔 5 Menit Lagi: $title")
                    .setContentText("Aktivitas Anda akan dimulai dalam 5 menit. Jangan sampai terlewat!")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .build()

                notificationManager.notify(activityId, notification)
            }

            ACTION_AKTIVITAS_DAILY_CHECK -> {
                val notification = NotificationCompat.Builder(context, CHANNEL_ID_AKTIVITAS)
                    .setSmallIcon(R.drawable.ic_calendar)
                    .setContentTitle("Pengingat Aktivitas")
                    .setContentText("Jangan lupa cek aktivitas kamu hari ini.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .build()

                notificationManager.notify(401, notification)
            }
        }
    }
}