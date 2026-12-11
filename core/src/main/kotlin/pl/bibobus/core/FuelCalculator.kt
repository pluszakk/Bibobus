package pl.bibobus.core

/**
 * Stan początkowy pojazdu: od tego miejsca zaczynamy liczyć.
 * Bak nie musi być pusty ani pełny: [initialFuelLiters] to szacunek kierowcy.
 */
data class VehicleSetup(
    val tankCapacityLiters: Double,
    val initialOdometerKm: Double,
    val initialFuelLiters: Double,
)

/** Udział trybów jazdy w procentach (suma 100). */
data class DrivingMix(val cityPct: Int, val roadPct: Int, val highwayPct: Int) {
    init {
        require(cityPct in 0..100 && roadPct in 0..100 && highwayPct in 0..100) { "Procenty poza zakresem" }
        require(cityPct + roadPct + highwayPct == 100) { "Suma trybów jazdy musi wynosić 100%" }
    }

    companion object {
        val DEFAULT = DrivingMix(50, 35, 15)
    }
}

/**
 * Jedno tankowanie.
 *
 * @param isFull tankowanie do pełna (wtedy po tankowaniu w baku = pojemność baku)
 * @param estimatedLitersAfter przy niepełnym tankowaniu: szacunek, ile jest w baku PO tankowaniu.
 *   Null oznacza brak szacunku: wtedy to tankowanie samo nie ma wyniku, a jego litry
 *   wliczają się do następnego wyniku.
 */
data class FillUp(
    val id: Long,
    val dateEpochDay: Long,
    val odometerKm: Double,
    val liters: Double,
    val costPln: Double,
    val isFull: Boolean,
    val estimatedLitersAfter: Double? = null,
    val mix: DrivingMix = DrivingMix.DEFAULT,
) {
    val pricePerLiter: Double get() = if (liters > 0) costPln / liters else 0.0
}

enum class Accuracy {
    /** Między dwoma tankowaniami do pełna. */
    EXACT,

    /** Opiera się na szacunku poziomu paliwa w baku. */
    APPROXIMATE,
}

data class Consumption(
    val litersPer100Km: Double,
    val distanceKm: Double,
    val litersUsed: Double,
    val accuracy: Accuracy,
)

data class FillUpResult(
    val fillUp: FillUp,
    /** Kilometry od poprzedniego tankowania (lub od stanu początkowego). */
    val distanceSincePreviousKm: Double,
    /** Szacowany poziom paliwa w baku po tym tankowaniu (null, gdy nieznany). */
    val levelAfterLiters: Double?,
    /** Spalanie przypisane do tego tankowania (null, gdy nie da się policzyć). */
    val consumption: Consumption?,
)

data class Summary(
    /** Średnie spalanie: dokładne, gdy są co najmniej dwa pełne baki, w przeciwnym razie przybliżone. */
    val average: Consumption?,
    val averagePricePerLiter: Double?,
    val costPer100Km: Double?,
    val totalLiters: Double,
    val totalCost: Double,
    /** Szacowany poziom paliwa po ostatnim tankowaniu. */
    val currentLevelLiters: Double?,
)

object FuelCalculator {

    /**
     * Liczy spalanie dla każdego tankowania.
     *
     * Zasady:
     * - Tankowanie do pełna, przed którym było inne tankowanie do pełna: wynik DOKŁADNY
     *   = suma litrów zatankowanych po poprzednim pełnym (łącznie z tym) / km od poprzedniego pełnego.
     * - Pozostałe tankowania ze znanym poziomem po tankowaniu (pełne bez poprzedniego pełnego
     *   albo częściowe z szacunkiem): wynik PRZYBLIŻONY
     *   = (poziom po poprzednim znanym punkcie + litry zatankowane od tamtej pory - poziom teraz) / km.
     *   Stan początkowy jest takim punktem (z szacunkiem kierowcy).
     * - Częściowe tankowanie bez szacunku: brak wyniku, jego litry wchodzą do kolejnego wyniku.
     */
    fun compute(setup: VehicleSetup, fillUps: List<FillUp>): List<FillUpResult> {
        val sorted = fillUps.sortedWith(compareBy({ it.odometerKm }, { it.dateEpochDay }, { it.id }))
        val capacity = setup.tankCapacityLiters

        // Ostatni punkt ze znanym poziomem paliwa.
        var anchorOdo = setup.initialOdometerKm
        var anchorLevel: Double? = setup.initialFuelLiters.coerceIn(0.0, capacity)
        var litersSinceAnchor = 0.0
        var anchorIsFull = false

        // Ostatni pełny bak (do wyniku dokładnego).
        var lastFullOdo: Double? = null
        var litersSinceFull = 0.0

        var prevOdo = setup.initialOdometerKm
        val results = ArrayList<FillUpResult>(sorted.size)

        for (f in sorted) {
            val distance = f.odometerKm - prevOdo
            prevOdo = f.odometerKm
            litersSinceAnchor += f.liters
            litersSinceFull += f.liters

            val levelAfter: Double? = when {
                f.isFull -> capacity
                f.estimatedLitersAfter != null -> f.estimatedLitersAfter.coerceIn(0.0, capacity)
                else -> null // bez szacunku nie zgadujemy poziomu
            }

            var consumption: Consumption? = null
            if (f.isFull && lastFullOdo != null) {
                consumption = consumption(litersSinceFull, f.odometerKm - lastFullOdo, Accuracy.EXACT)
            } else if (levelAfter != null && anchorLevel != null) {
                val used = anchorLevel + litersSinceAnchor - levelAfter
                val accuracy = if (anchorIsFull && f.isFull) Accuracy.EXACT else Accuracy.APPROXIMATE
                consumption = consumption(used, f.odometerKm - anchorOdo, accuracy)
            }

            results += FillUpResult(f, distance, levelAfter, consumption)

            if (levelAfter != null) {
                anchorOdo = f.odometerKm
                anchorLevel = levelAfter
                litersSinceAnchor = 0.0
                anchorIsFull = f.isFull
            }
            if (f.isFull) {
                lastFullOdo = f.odometerKm
                litersSinceFull = 0.0
            }
        }
        return results
    }

    fun summarize(setup: VehicleSetup, fillUps: List<FillUp>): Summary {
        val results = compute(setup, fillUps)
        val totalLiters = fillUps.sumOf { it.liters }
        val totalCost = fillUps.sumOf { it.costPln }
        val avgPrice = if (totalLiters > 0) totalCost / totalLiters else null

        val sorted = results.map { it.fillUp }
        val fulls = sorted.filter { it.isFull }
        val average: Consumption? = if (fulls.size >= 2) {
            val first = fulls.first()
            val last = fulls.last()
            val liters = sorted.filter { it.odometerKm > first.odometerKm && it.odometerKm <= last.odometerKm }
                .sumOf { it.liters }
            consumption(liters, last.odometerKm - first.odometerKm, Accuracy.EXACT)
        } else {
            // Od stanu początkowego do ostatniego tankowania ze znanym poziomem.
            val lastKnown = results.lastOrNull { it.levelAfterLiters != null }
            if (lastKnown != null) {
                val liters = sorted.filter { it.odometerKm <= lastKnown.fillUp.odometerKm }.sumOf { it.liters }
                val used = setup.initialFuelLiters.coerceIn(0.0, setup.tankCapacityLiters) + liters - lastKnown.levelAfterLiters!!
                consumption(used, lastKnown.fillUp.odometerKm - setup.initialOdometerKm, Accuracy.APPROXIMATE)
            } else null
        }

        val lastKnownIdx = results.indexOfLast { it.levelAfterLiters != null }
        val currentLevel = when {
            results.isEmpty() -> setup.initialFuelLiters
            lastKnownIdx == results.lastIndex -> results.last().levelAfterLiters
            else -> null
        }

        return Summary(
            average = average,
            averagePricePerLiter = avgPrice,
            costPer100Km = if (average != null && avgPrice != null) average.litersPer100Km * avgPrice else null,
            totalLiters = totalLiters,
            totalCost = totalCost,
            currentLevelLiters = currentLevel,
        )
    }

    private fun consumption(liters: Double, distanceKm: Double, accuracy: Accuracy): Consumption? {
        if (distanceKm <= 0.0 || liters < 0.0) return null
        return Consumption(liters / distanceKm * 100.0, distanceKm, liters, accuracy)
    }
}
