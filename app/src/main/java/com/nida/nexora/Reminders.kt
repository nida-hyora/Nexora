package com.nida.nexora

import android.app.*
import android.content.*
import android.os.Build

fun schedule(c: Context, id: Int, title: String, at: Long) {
    val intent = Intent(c, ReminderReceiver::class.java).putExtra("title", title).putExtra("id", id)
    val pending = PendingIntent.getBroadcast(c, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val alarm = c.getSystemService(AlarmManager::class.java)
    alarm.cancel(pending)
    if (at > System.currentTimeMillis()) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val manager = c.getSystemService(NotificationManager::class.java)
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("notes", "Reminders", NotificationManager.IMPORTANCE_HIGH))
            Notification.Builder(c, "notes")
        } else @Suppress("DEPRECATION") Notification.Builder(c)
        val tap = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(i.getIntExtra("id", 0), builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Nexora reminder").setContentText(i.getStringExtra("title"))
            .setContentIntent(tap).setAutoCancel(true).build())
    }
}
