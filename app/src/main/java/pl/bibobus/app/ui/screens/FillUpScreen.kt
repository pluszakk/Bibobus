package pl.bibobus.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bibobus.app.MainViewModel
import pl.bibobus.app.UiState
import pl.bibobus.app.ui.theme.Green
import pl.bibobus.app.ui.theme.GreenLight
import pl.bibobus.app.ui.theme.Ground
import pl.bibobus.app.ui.theme.Orange
import pl.bibobus.app.ui.theme.OrangeText
import pl.bibobus.app.util.fmt2
import pl.bibobus.app.util.forInput
import pl.bibobus.app.util.inputDate
import pl.bibobus.app.util.parseInputDate
import pl.bibobus.core.DrivingMix
import pl.bibobus.core.FillUp
import pl.bibobus.core.parseDecimal
import java.time.LocalDate
import kotlin.math.roundToInt

/** Zmienia jeden suwak, a pozostałe dwa skaluje proporcjonalnie, tak by suma była 100. */
internal fun rebalance(mix: IntArray, index: Int, value: Int): IntArray {
    val v = value.coerceIn(0, 100)
    val others = (0..2).filter { it != index }
    val rest = 100 - v
    val sum = mix[others[0]] + mix[others[1]]
    val a = if (sum == 0) rest / 2 else (rest.toDouble() * mix[others[0]] / sum).roundToInt()
    return IntArray(3).also {
        it[index] = v
        it[others[0]] = a
        it[others[1]] = rest - a
    }
}

@Composable
fun FillUpScreen(vm: MainViewModel, state: UiState, fillUpId: Long, onDone: () -> Unit) {
    val capacity = state.vehicle?.tankCapacityLiters ?: 50.0
    val isNew = fillUpId == 0L

    var loaded by remember { mutableStateOf(isNew) }
    var date by remember { mutableStateOf(LocalDate.now().toEpochDay().inputDate()) }
    var odometer by remember { mutableStateOf("") }
    var liters by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var full by remember { mutableStateOf(true) }
    var tankAfter by remember { mutableFloatStateOf((capacity * 0.6).toFloat()) }
    var city by remember { mutableIntStateOf(DrivingMix.DEFAULT.cityPct) }
    var road by remember { mutableIntStateOf(DrivingMix.DEFAULT.roadPct) }
    var highway by remember { mutableIntStateOf(DrivingMix.DEFAULT.highwayPct) }
    var showErrors by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(fillUpId) {
        if (!isNew) {
            vm.getFillUp(fillUpId)?.let { f ->
                date = f.dateEpochDay.inputDate()
                odometer = f.odometerKm.forInput()
                liters = f.liters.forInput()
                cost = f.costPln.forInput()
                full = f.isFull
                f.estimatedLitersAfter?.let { tankAfter = it.toFloat() }
                city = f.mix.cityPct; road = f.mix.roadPct; highway = f.mix.highwayPct
            }
            loaded = true
        }
    }

    val parsedDate = parseInputDate(date)
    val parsedOdo = parseDecimal(odometer)
    val parsedLiters = parseDecimal(liters)?.takeIf { it > 0 }
    val parsedCost = parseDecimal(cost)?.takeIf { it >= 0 }
    val price = if (parsedLiters != null && parsedCost != null) parsedCost / parsedLiters else null

    fun setMix(i: Int, v: Int) {
        val m = rebalance(intArrayOf(city, road, highway), i, v)
        city = m[0]; road = m[1]; highway = m[2]
    }

    Scaffold(
        containerColor = Ground,
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BackTopBar(if (isNew) "Nowe tankowanie" else "Edytuj tankowanie", onDone)
                }
                if (!isNew) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Usuń")
                    }
                }
            }
        },
        bottomBar = {
            Button(
                onClick = {
                    if (parsedDate == null || parsedOdo == null || parsedLiters == null || parsedCost == null) {
                        showErrors = true
                        return@Button
                    }
                    vm.save(
                        FillUp(
                            id = fillUpId,
                            dateEpochDay = parsedDate.toEpochDay(),
                            odometerKm = parsedOdo,
                            liters = parsedLiters,
                            costPln = parsedCost,
                            isFull = full,
                            estimatedLitersAfter = if (full) null else tankAfter.toDouble(),
                            mix = DrivingMix(city, road, highway),
                        )
                    )
                    onDone()
                },
                enabled = loaded,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
                    .height(52.dp),
            ) { Text(if (isNew) "Zapisz tankowanie" else "Zapisz zmiany", fontSize = 16.sp) }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Data (dd.mm.rrrr)", date, { date = it }, Modifier.weight(1f), showErrors && parsedDate == null)
                NumberField("Przebieg (km)", odometer, { odometer = it }, Modifier.weight(1f), showErrors && parsedOdo == null)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Zatankowano (l)", liters, { liters = it }, Modifier.weight(1f), showErrors && parsedLiters == null)
                NumberField("Koszt (zł)", cost, { cost = it }, Modifier.weight(1f), showErrors && parsedCost == null)
            }
            val lastOdo = state.lastOdometer
            SmallMuted(
                buildString {
                    if (price != null) append("Cena: ${price.fmt2()} zł/l · ")
                    append("koszt możesz poprawić później")
                    if (isNew && lastOdo != null) append(" · ostatni przebieg ${lastOdo.forInput()} km")
                },
                Modifier.padding(horizontal = 4.dp),
            )

            Card {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Do pełna", fontWeight = FontWeight.SemiBold)
                            SmallMuted("Daje dokładny wynik spalania")
                        }
                        Switch(checked = full, onCheckedChange = { full = it })
                    }
                    if (!full) {
                        Spacer(Modifier.height(10.dp))
                        Row {
                            Text("Szacunek: ile jest w baku po tankowaniu?", fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text("${tankAfter.roundToInt()} l", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Slider(
                            value = tankAfter,
                            onValueChange = { tankAfter = it.roundToInt().toFloat() },
                            valueRange = 0f..capacity.toFloat(),
                        )
                        Text("Wynik będzie oznaczony jako przybliżony (~)", fontSize = 12.sp, color = OrangeText)
                    }
                }
            }

            Card {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("Tryb jazdy od ost. tankowania", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        SmallMuted("suma 100%")
                    }
                    Spacer(Modifier.height(8.dp))
                    MixBar(DrivingMix(city, road, highway), height = 10)
                    Spacer(Modifier.height(6.dp))
                    MixSlider("Miasto", city, Green) { setMix(0, it) }
                    MixSlider("Trasa", road, GreenLight) { setMix(1, it) }
                    MixSlider("Autostrada", highway, Orange) { setMix(2, it) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Usunąć tankowanie?") },
            text = { Text("Tej operacji nie można cofnąć.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(fillUpId)
                    confirmDelete = false
                    onDone()
                }) { Text("Usuń") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun MixSlider(label: String, value: Int, color: Color, onChange: (Int) -> Unit) {
    Row {
        Text(label, modifier = Modifier.weight(1f))
        Text("$value%", fontWeight = FontWeight.Bold)
    }
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.roundToInt()) },
        valueRange = 0f..100f,
        colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
        modifier = Modifier.background(Color.Transparent),
    )
}
