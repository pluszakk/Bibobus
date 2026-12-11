package pl.bibobus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FuelCalculatorTest {
    private val setup = VehicleSetup(tankCapacityLiters = 80.0, initialOdometerKm = 100_000.0, initialFuelLiters = 30.0)
    private var nextId = 1L

    private fun fill(odo: Double, liters: Double, full: Boolean, est: Double? = null, cost: Double = liters * 6.5) =
        FillUp(nextId++, nextId, odo, liters, cost, full, est)

    @Test
    fun firstFullFillUpIsApproximateFromInitialEstimate() {
        // 30 l na starcie, 500 km, dolewamy 60 l do pełna (80): zużyto 30+60-80 = 10 l
        val r = FuelCalculator.compute(setup, listOf(fill(100_500.0, 60.0, full = true)))
        val c = r.single().consumption!!
        assertEquals(Accuracy.APPROXIMATE, c.accuracy)
        assertEquals(2.0, c.litersPer100Km, 1e-9)
        assertEquals(500.0, r.single().distanceSincePreviousKm, 1e-9)
    }

    @Test
    fun fullToFullIsExact() {
        val r = FuelCalculator.compute(
            setup,
            listOf(fill(100_500.0, 60.0, true), fill(101_000.0, 50.0, true)),
        )
        val c = r[1].consumption!!
        assertEquals(Accuracy.EXACT, c.accuracy)
        assertEquals(10.0, c.litersPer100Km, 1e-9)
    }

    @Test
    fun partialWithoutEstimateIsFoldedIntoNextFull() {
        val r = FuelCalculator.compute(
            setup,
            listOf(
                fill(100_500.0, 60.0, true),
                fill(100_800.0, 20.0, false),
                fill(101_000.0, 30.0, true),
            ),
        )
        assertNull(r[1].consumption)
        assertNull(r[1].levelAfterLiters)
        val c = r[2].consumption!!
        assertEquals(Accuracy.EXACT, c.accuracy)
        assertEquals(10.0, c.litersPer100Km, 1e-9) // (20 + 30) / 500 km
    }

    @Test
    fun partialWithEstimateGivesApproximateLegButFullStaysExact() {
        val r = FuelCalculator.compute(
            setup,
            listOf(
                fill(100_500.0, 60.0, true),            // 80 l w baku
                fill(100_800.0, 20.0, false, est = 70.0), // zużyto 80 + 20 - 70 = 30 l na 300 km
                fill(101_000.0, 30.0, true),
            ),
        )
        val partial = r[1].consumption!!
        assertEquals(Accuracy.APPROXIMATE, partial.accuracy)
        assertEquals(10.0, partial.litersPer100Km, 1e-9)
        assertEquals(Accuracy.EXACT, r[2].consumption!!.accuracy)
        assertEquals(10.0, r[2].consumption!!.litersPer100Km, 1e-9)
    }

    @Test
    fun unsortedInputIsSortedByOdometer() {
        val r = FuelCalculator.compute(
            setup,
            listOf(fill(101_000.0, 50.0, true), fill(100_500.0, 60.0, true)),
        )
        assertEquals(100_500.0, r[0].fillUp.odometerKm, 1e-9)
        assertEquals(Accuracy.EXACT, r[1].consumption!!.accuracy)
    }

    @Test
    fun summaryUsesFirstAndLastFullTank() {
        val list = listOf(
            fill(100_500.0, 60.0, true),
            fill(100_800.0, 20.0, false),
            fill(101_000.0, 30.0, true),
            fill(101_400.0, 36.0, true),
        )
        val s = FuelCalculator.summarize(setup, list)
        val avg = s.average!!
        assertEquals(Accuracy.EXACT, avg.accuracy)
        assertEquals((20.0 + 30.0 + 36.0) / 900.0 * 100.0, avg.litersPer100Km, 1e-9)
        assertEquals(6.5, s.averagePricePerLiter!!, 1e-9)
        assertEquals(avg.litersPer100Km * 6.5, s.costPer100Km!!, 1e-9)
        assertEquals(80.0, s.currentLevelLiters!!, 1e-9)
    }

    @Test
    fun summaryWithoutTwoFullsIsApproximate() {
        val s = FuelCalculator.summarize(setup, listOf(fill(100_400.0, 20.0, false, est = 40.0)))
        val avg = s.average!!
        assertEquals(Accuracy.APPROXIMATE, avg.accuracy)
        assertEquals(10.0 / 400.0 * 100.0, avg.litersPer100Km, 1e-9) // 30 + 20 - 40 = 10 l
    }

    @Test
    fun emptyHistory() {
        val s = FuelCalculator.summarize(setup, emptyList())
        assertNull(s.average)
        assertEquals(30.0, s.currentLevelLiters!!, 1e-9)
    }

    @Test
    fun zeroDistanceGivesNoResult() {
        val r = FuelCalculator.compute(setup, listOf(fill(100_000.0, 10.0, true)))
        assertNull(r.single().consumption)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mixMustSumTo100() {
        DrivingMix(50, 40, 20)
    }

    @Test
    fun csvRoundTrip() {
        val list = listOf(
            FillUp(1, 20_000, 100_500.0, 42.3, 276.1, true, null, DrivingMix(60, 30, 10)),
            FillUp(2, 20_007, 100_800.0, 20.0, 129.8, false, 28.5, DrivingMix(20, 50, 30)),
        )
        val back = Csv.import(Csv.export(list))
        assertEquals(2, back.size)
        assertEquals(list[0].copy(id = 0), back[0])
        assertEquals(list[1].copy(id = 0), back[1])
    }

    @Test
    fun parseDecimalAcceptsPolishFormat() {
        assertEquals(1234.5, parseDecimal("1 234,5")!!, 1e-9)
        assertEquals(6.49, parseDecimal("6.49")!!, 1e-9)
        assertNull(parseDecimal(""))
        assertNotNull(parseDecimal("129015"))
    }
}
