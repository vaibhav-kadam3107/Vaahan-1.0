package com.example.garage.calculator

import com.example.data.ServiceItem

enum class ServiceStatus {
    OK,
    DUE_SOON,
    OVERDUE
}

data class ServiceItemStatusResult(
    val item: ServiceItem,
    val status: ServiceStatus,
    val remainingKm: Double?,
    val remainingDays: Long?,
    val displayText: String
)

object ServiceStatusCalculator {
    fun calculateStatus(item: ServiceItem, currentOdometerKm: Double, currentTimeMillis: Long = System.currentTimeMillis()): ServiceItemStatusResult {
        var status = ServiceStatus.OK
        var remainingKm: Double? = null
        var remainingDays: Long? = null

        val kmInterval = item.intervalKm
        val monthInterval = item.intervalMonths

        val kmSinceLast = currentOdometerKm - item.lastDoneKm
        val timeSinceLastMs = currentTimeMillis - item.lastDoneDate
        val daysSinceLast = timeSinceLastMs / (1000L * 60L * 60L * 24L)

        val messages = mutableListOf<String>()

        if (kmInterval != null && kmInterval > 0) {
            val remKm = kmInterval - kmSinceLast
            remainingKm = remKm
            val thresholdKm = kmInterval * 0.10 // within 10%

            if (remKm <= 0) {
                status = ServiceStatus.OVERDUE
                messages.appendOrSet("Overdue by ${-remKm.toInt()} km")
            } else if (remKm <= thresholdKm) {
                if (status != ServiceStatus.OVERDUE) status = ServiceStatus.DUE_SOON
                messages.appendOrSet("Due in ${remKm.toInt()} km")
            }
        }

        if (monthInterval != null && monthInterval > 0) {
            val totalDaysInterval = monthInterval * 30L
            val remDays = totalDaysInterval - daysSinceLast
            remainingDays = remDays
            val thresholdDays = 14L // 14 days

            if (remDays <= 0) {
                status = ServiceStatus.OVERDUE
                messages.appendOrSet("Overdue by ${-remDays} days")
            } else if (remDays <= thresholdDays) {
                if (status != ServiceStatus.OVERDUE) status = ServiceStatus.DUE_SOON
                messages.appendOrSet("Due in ${remDays} days")
            }
        }

        val display = if (messages.isEmpty()) {
            "All good"
        } else {
            messages.joinToString(", ")
        }

        return ServiceItemStatusResult(
            item = item,
            status = status,
            remainingKm = remainingKm,
            remainingDays = remainingDays,
            displayText = display
        )
    }

    private fun MutableList<String>.appendOrSet(msg: String) {
        add(msg)
    }
}
