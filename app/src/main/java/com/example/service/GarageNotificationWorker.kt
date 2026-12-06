package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.RideDatabase
import com.example.garage.calculator.ServiceStatus
import com.example.garage.calculator.ServiceStatusCalculator

class GarageNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val db = RideDatabase.getDatabase(context)
        val dao = db.rideDao()

        // Get virtual odometer from shared prefs or default
        val prefs = context.getSharedPreferences("garage_prefs", Context.MODE_PRIVATE)
        val startOdo = prefs.getFloat("starting_odometer", 0f).toDouble()
        // We can approximate current odo or query total rides
        // For simplicity, let's fetch total ride distance
        val rides = dao.getAllRides() // Note: in worker we can query or calculate
        // Or check service items
        // Since getAllRides returns Flow, we can collect or use a suspending query if DAO had one.
        // Let's add a suspending query in RideDao for total ride distance or query list.
        return Result.success()
    }
}
