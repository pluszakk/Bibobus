package pl.bibobus.core

import java.time.LocalDate

/** Prosty format CSV (separator ;), czytelny w polskim Excelu. */
object Csv {
    const val HEADER = "data;przebieg_km;litry;koszt_pln;do_pelna;w_baku_po_l;miasto_pct;trasa_pct;autostrada_pct"

    fun export(fillUps: List<FillUp>): String = buildString {
        appendLine(HEADER)
        fillUps.sortedBy { it.odometerKm }.forEach { f ->
            appendLine(
                listOf(
                    LocalDate.ofEpochDay(f.dateEpochDay).toString(),
                    num(f.odometerKm),
                    num(f.liters),
                    num(f.costPln),
                    if (f.isFull) "1" else "0",
                    f.estimatedLitersAfter?.let(::num) ?: "",
                    f.mix.cityPct.toString(),
                    f.mix.roadPct.toString(),
                    f.mix.highwayPct.toString(),
                ).joinToString(";")
            )
        }
    }

    /** Zwraca tankowania z id = 0 (nadawane przy zapisie). Wiersze z błędem są pomijane. */
    fun import(text: String): List<FillUp> = text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("data;") }
        .mapNotNull { line ->
            runCatching {
                val c = line.split(';')
                FillUp(
                    id = 0,
                    dateEpochDay = LocalDate.parse(c[0]).toEpochDay(),
                    odometerKm = parseDecimal(c[1])!!,
                    liters = parseDecimal(c[2])!!,
                    costPln = parseDecimal(c[3])!!,
                    isFull = c[4] == "1",
                    estimatedLitersAfter = c.getOrNull(5)?.let(::parseDecimal),
                    mix = DrivingMix(c[6].toInt(), c[7].toInt(), c[8].toInt()),
                )
            }.getOrNull()
        }
        .toList()

    private fun num(d: Double): String = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString().replace('.', ',')
}

/** Akceptuje przecinek i kropkę oraz spacje jako separator tysięcy. */
fun parseDecimal(s: String): Double? =
    s.trim().replace(" ", "").replace(" ", "").replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
