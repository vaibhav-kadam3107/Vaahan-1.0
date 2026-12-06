package com.example

import com.example.data.FuelEntry
import com.example.data.ServiceItem
import com.example.garage.calculator.MileageCalculator
import com.example.garage.calculator.OdometerCalculator
import com.example.garage.calculator.ServiceStatus
import com.example.garage.calculator.ServiceStatusCalculator
import org.junit.Assert.*
import org.junit.Test

class GarageCalculatorsTest {

    @Test
    fun testOdometerCalibrationClamping() {
        val computedNormal = OdometerCalculator.computeOdometer(1000.0, 100.0, 1.0)
        assertEquals(1100.0, computedNormal, 0.001)

        // Factor 1.5 should clamp to 1.1
        val computedHigh = OdometerCalculator.computeOdometer(1000.0, 100.0, 1.5)
        assertEquals(1110.0, computedHigh, 0.001)

        // Factor 0.5 should clamp to 0.9
        val computedLow = OdometerCalculator.computeOdometer(1000.0, 100.0, 0.5)
        assertEquals(1090.0, computedLow, 0.001)
    }

    @Test
    fun testFullToFullMileageWithPartialFills() {
        val t = System.currentTimeMillis()
        val entries = listOf(
            FuelEntry(id = 1, dateTime = t - 3000, odometerKm = 1000.0, litres = 10.0, pricePerLitre = 100.0, totalCost = 1000.0, fullTank = true, notes = null),
            FuelEntry(id = 2, dateTime = t - 2000, odometerKm = 1200.0, litres = 5.0, pricePerLitre = 100.0, totalCost = 500.0, fullTank = false, notes = "partial"),
            FuelEntry(id = 3, dateTime = t - 1000, odometerKm = 1500.0, litres = 10.0, pricePerLitre = 100.0, totalCost = 1000.0, fullTank = true, notes = null)
        )

        val summary = MileageCalculator.calculate(entries, t)
        // Distance = 1500 - 1000 = 500 km
        // Litres added from fill 1 to fill 2 = 5.0 + 10.0 = 15.0 litres
        // Kmpl = 500 / 15 = 33.333 km/l
        assertNotNull(summary.averageKmpl)
        assertEquals(33.333, summary.averageKmpl!!, 0.01)
    }

    @Test
    fun testServiceStatusBoundaries() {
        val t = System.currentTimeMillis()
        val item = ServiceItem(
            id = 1,
            name = "Engine oil",
            intervalKm = 1000.0,
            intervalMonths = null,
            lastDoneKm = 0.0,
            lastDoneDate = t,
            notes = null
        )

        // At 500 km -> OK
        val resOk = ServiceStatusCalculator.calculateStatus(item, 500.0, t)
        assertEquals(ServiceStatus.OK, resOk.status)

        // At 920 km (interval 1000, threshold 10% = 100km, so <= 900 is due soon or overdue; 920 is within 10% i.e. rem 80km <= 100km) -> Due Soon
        val resDueSoon = ServiceStatusCalculator.calculateStatus(item, 920.0, t)
        assertEquals(ServiceStatus.DUE_SOON, resDueSoon.status)

        // At 1050 km -> Overdue
        val resOverdue = ServiceStatusCalculator.calculateStatus(item, 1050.0, t)
        assertEquals(ServiceStatus.OVERDUE, resOverdue.status)
    }
}
