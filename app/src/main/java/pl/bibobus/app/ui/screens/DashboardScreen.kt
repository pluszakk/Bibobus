package pl.bibobus.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bibobus.app.UiState
import pl.bibobus.app.ui.theme.Green
import pl.bibobus.app.ui.theme.Ground
import pl.bibobus.app.ui.theme.Ink
import pl.bibobus.app.ui.theme.Muted
import pl.bibobus.app.util.fmt1
import pl.bibobus.app.util.fmt2
import pl.bibobus.app.util.fmtKm
import pl.bibobus.app.util.shortDate
import pl.bibobus.core.Accuracy
import pl.bibobus.core.FillUpResult
import java.time.LocalDate

@Composable
fun DashboardScreen(
    state: UiState,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Ground)
            .safeDrawingPadding()
    ) {
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        state.vehicle?.let {
                            SmallMuted("${it.name} · ${it.tankCapacityLiters.fmtKm()} l")
                        }
                        Text("Bibobus", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ustawienia")
                    }
                }
            }

            if (!state.loading && state.vehicle == null) {
                item { Onboarding(onSettings) }
                return@LazyColumn
            }

            item { HeroCard(state) }
            item { MonthTiles(state) }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ostatnie tankowania", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onHistory) { Text("Wszystkie") }
                }
            }

            if (state.results.isEmpty()) {
                item {
                    Text(
                        "Brak tankowań. Dodaj pierwsze przyciskiem poniżej.",
                        color = Muted,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            } else {
                item {
                    Card(Modifier.padding(horizontal = 16.dp)) {
                        Column {
                            state.results.take(5).forEachIndexed { i, r ->
                                if (i > 0) HorizontalDivider(color = Color(0xFFEDEFEC))
                                FillUpRow(r, onClick = { onOpen(r.fillUp.id) })
                            }
                        }
                    }
                }
            }
        }

        if (state.vehicle != null) {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                containerColor = Ink,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Tankowanie", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }
}

@Composable
private fun Onboarding(onSettings: () -> Unit) {
    Card(Modifier.padding(16.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Witaj w Bibobusie!", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "Na start podaj pojemność baku, aktualny przebieg i ile mniej więcej paliwa jest teraz w baku. " +
                    "Nie musi być ani pusty, ani pełny.",
                color = Muted,
            )
            Button(onClick = onSettings) { Text("Ustaw pojazd") }
        }
    }
}

@Composable
private fun HeroCard(state: UiState) {
    val s = state.summary
    val avg = s?.average
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Green)
            .padding(20.dp)
    ) {
        val title = when (avg?.accuracy) {
            Accuracy.EXACT -> "Średnie spalanie (pełne baki)"
            Accuracy.APPROXIMATE -> "Średnie spalanie (szacunek)"
            null -> "Średnie spalanie"
        }
        Text(title, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(avg?.label() ?: "–", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Text(" l/100 km", color = Color.White, fontSize = 16.sp, modifier = Modifier.padding(bottom = 10.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            val last = state.results.firstOrNull { it.consumption != null }?.consumption
            LabeledValue("Ostatnie", last?.let { it.label() + " l" } ?: "–", Color.White)
            LabeledValue("Koszt / 100 km", s?.costPer100Km?.let { it.fmt2() + " zł" } ?: "–", Color.White)
            LabeledValue("W baku ~", s?.currentLevelLiters?.let { it.fmt1().removeSuffix(",0") + " l" } ?: "?", Color.White)
        }
    }
}

@Composable
private fun MonthTiles(state: UiState) {
    val now = LocalDate.now()
    val month = state.results.map { it.fillUp }.filter {
        val d = LocalDate.ofEpochDay(it.dateEpochDay)
        d.year == now.year && d.month == now.month
    }
    val monthCost = month.sumOf { it.costPln }
    val monthLiters = month.sumOf { it.liters }
    val monthKm = state.results.filter { r -> month.any { it.id == r.fillUp.id } }.sumOf { it.distanceSincePreviousKm }

    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Tile("Ten miesiąc", monthCost.fmt2() + " zł", "${monthLiters.fmt1()} l · ${monthKm.fmtKm()} km", Modifier.weight(1f))
        Tile(
            "Średnia cena",
            state.summary?.averagePricePerLiter?.let { it.fmt2() + " zł/l" } ?: "–",
            "z ${state.results.size} tankowań",
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun Tile(label: String, value: String, sub: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        SmallMuted(label)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        SmallMuted(sub)
    }
}

@Composable
fun FillUpRow(r: FillUpResult, onClick: () -> Unit) {
    val f = r.fillUp
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("${f.dateEpochDay.shortDate()} · ${f.odometerKm.fmtKm()} km", fontWeight = FontWeight.SemiBold)
            SmallMuted(
                "${f.liters.fmt1()} l · ${f.costPln.fmt2()} zł · " + if (f.isFull) "do pełna" else "częściowe"
            )
        }
        val c = r.consumption
        Column(horizontalAlignment = Alignment.End) {
            Text(
                c?.label() ?: "–",
                fontWeight = FontWeight.Bold,
                color = c?.let { accuracyColor(it.accuracy) } ?: Muted,
            )
            SmallMuted(
                when (c?.accuracy) {
                    Accuracy.EXACT -> "l/100 km"
                    Accuracy.APPROXIMATE -> "szacunek"
                    null -> "brak danych"
                },
                Modifier,
            )
        }
    }
}
