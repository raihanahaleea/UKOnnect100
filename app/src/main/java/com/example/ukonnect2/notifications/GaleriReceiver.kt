package com.example.ukonnect2.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ukonnect2.R
import java.util.*

private const val CHANNEL_ID_GALERI = "galeri_reminder_channel"
private const val TAG = "GaleriReceiver"
private const val NOTIFICATION_ID = 302

class GaleriReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        Log.d(TAG, "Notifikasi Diterima untuk pengingat Galeri.")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_GALERI)
            .setSmallIcon(R.drawable.ic_calendar)
            .setContentTitle("Pengingat Galeri")
            .setContentText("bagikan momen anda hari ini!")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
        Log.i(TAG, "Notifikasi Galeri harian dikirim.")

        try {
            GaleriReminderScheduler(context.applicationContext).rescheduleFromStoredTime()
            Log.i(TAG, "Galeri alarm dijadwalkan ulang untuk hari berikutnya.")
        } catch (e: Exception) {
            Log.e(TAG, "Gagal menjadwalkan ulang alarm galeri: ${e.message}")
        }
    }
}