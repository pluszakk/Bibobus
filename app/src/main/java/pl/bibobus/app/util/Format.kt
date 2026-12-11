package pl.bibobus.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PL = Locale.forLanguageTag("pl-PL")
private val symbols = DecimalFormatSymbols(PL).apply { groupingSeparator = ' ' }

private fun fmt(pattern: String) = DecimalFormat(pattern, symbols)

fun Double.fmt1(): String = fmt("#,##0.0").format(this)
fun Double.fmt2(): String = fmt("#,##0.00").format(this)
fun Double.fmtKm(): String = fmt("#,##0").format(this)

/** Do pól edycji: bez separatora tysięcy, z przecinkiem. */
fun Double.forInput(): String = if (this % 1.0 == 0.0) this.toLong().toString() else fmt("0.##").format(this)

private val shortDate = DateTimeFormatter.ofPattern("d MMM", PL)
private val longDate = DateTimeFormatter.ofPattern("d MMMM yyyy", PL)
val inputDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", PL)

fun Long.shortDate(): String = LocalDate.ofEpochDay(this).format(shortDate)
fun Long.longDate(): String = LocalDate.ofEpochDay(this).format(longDate)
fun Long.inputDate(): String = LocalDate.ofEpochDay(this).format(inputDate)

fun parseInputDate(s: String): LocalDate? = runCatching { LocalDate.parse(s.trim(), inputDate) }.getOrNull()
