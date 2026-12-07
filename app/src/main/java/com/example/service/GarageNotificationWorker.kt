package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.RideDatabase
import com.example.garage.calculator.OdometerCalculator
import com.example.garage.calculator.ServiceStatus
import com.example.garage.calculator.ServiceStatusCalculator

/**
 * Checks every service item against the virtual odometer and posts one notification per
 * due/overdue item. An item is re-notified at most every 3 days while it stays due.
 */
class GarageNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val dao = RideDatabase.getDatabase(context).rideDao()
        val prefs = context.getSharedPreferences("garage_prefs", Context.MODE_PRIVATE)

        val odometer = OdometerCalculator.computeOdometer(
            prefs.getFloat("starting_odometer", 0f).toDouble(),
            dao.getTotalRideDistanceMeters() / 1000.0,
            prefs.getFloat("calibration_factor", 1.0f).toDouble()
        ) + prefs.getFloat("manual_adjustment_km", 0f).toDouble()

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("garage_reminders", "Service reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }

        val now = System.currentTimeMillis()
        val reminderPrefs = context.getSharedPreferences("garage_reminder_log", Context.MODE_PRIVATE)
        for (item in dao.getServiceItemsOnce()) {
            val result = ServiceStatusCalculator.calculateStatus(item, odometer, now)
            val key = "notified_${item.id}"
            if (result.status == ServiceStatus.OK) {
                reminderPrefs.edit().remove(key).apply()
                continue
            }
            val last = reminderPrefs.getLong(key, 0L)
            if (canNotify && now - last >= 3L * 24 * 60 * 60 * 1000) {
                val n = NotificationCompat.Builder(context, "garage_reminders")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(if (result.status == ServiceStatus.OVERDUE) "${item.name} overdue" else "${item.name} due soon")
                    .setContentText(result.displayText)
                    .setAutoCancel(true)
                    .build()
                manager.notify(2000 + item.id.toInt(), n)
                reminderPrefs.edit().putLong(key, now).apply()
            }
        }
        return Result.success()
    }
}
