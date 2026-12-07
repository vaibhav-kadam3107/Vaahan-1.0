package com.example.garage.calculator

import com.example.data.FuelEntry

data class FuelSummary(
    val averageKmpl: Double?,
    val lastKmpl: Double?,
    val bestKmpl: Double?,
    val costPerKm: Double?,
    val totalSpentThisMonth: Double,
    val totalLitresThisMonth: Double,
    val fillUpsWithKmpl: List<Pair<FuelEntry, Double>>
)

object MileageCalculator {
    fun calculate(entries: List<FuelEntry>, currentMonthMillis: Long = System.currentTimeMillis()): FuelSummary {
        val sorted = entries.sortedBy { it.odometerKm }
        val fillUpsWithKmpl = mutableListOf<Pair<FuelEntry, Double>>()

        var lastFullIndex = -1
        var litresSinceLastFull = 0.0

        for (i in sorted.indices) {
            val entry = sorted[i]
            if (i > 0) {
                litresSinceLastFull += entry.litres
            }

            if (entry.fullTank) {
                if (lastFullIndex != -1) {
                    val prevFull = sorted[lastFullIndex]
                    val dist = entry.odometerKm - prevFull.odometerKm
                    if (dist > 0 && litresSinceLastFull > 0) {
                        val kmpl = dist / litresSinceLastFull
                        fillUpsWithKmpl.add(entry to kmpl)
                    }
                }
                lastFullIndex = i
                litresSinceLastFull = 0.0
            }
        }

        val kmpls = fillUpsWithKmpl.map { it.second }
        val avgKmpl = if (kmpls.isNotEmpty()) kmpls.average() else null
        val lastKmpl = kmpls.lastOrNull()
        val bestKmpl = kmpls.maxOrNull()

        // Cost per km over all entries with distance
        val totalDist = if (sorted.size >= 2) sorted.last().odometerKm - sorted.first().odometerKm else 0.0
        val totalCostAll = sorted.sumOf { it.totalCost }
        val costPerKm = if (totalDist > 0) totalCostAll / totalDist else null

        // Month filter (approx calendar month check or timestamp check)
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = currentMonthMillis
        val targetMonth = cal.get(java.util.Calendar.MONTH)
        val targetYear = cal.get(java.util.Calendar.YEAR)

        val monthEntries = sorted.filter { entry ->
            cal.timeInMillis = entry.dateTime
            cal.get(java.util.Calendar.MONTH) == targetMonth && cal.get(java.util.Calendar.YEAR) == targetYear
        }

        val totalSpentThisMonth = monthEntries.sumOf { it.totalCost }
        val totalLitresThisMonth = monthEntries.sumOf { it.litres }

        return FuelSummary(
            averageKmpl = avgKmpl,
            lastKmpl = lastKmpl,
            bestKmpl = bestKmpl,
            costPerKm = costPerKm,
            totalSpentThisMonth = totalSpentThisMonth,
            totalLitresThisMonth = totalLitresThisMonth,
            fillUpsWithKmpl = fillUpsWithKmpl
        )
    }
}
