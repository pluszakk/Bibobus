package pl.bibobus.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bibobus.app.UiState
import pl.bibobus.app.ui.theme.Green
import pl.bibobus.app.ui.theme.Ground
import pl.bibobus.app.ui.theme.Muted
import pl.bibobus.app.ui.theme.Orange
import pl.bibobus.app.util.fmt1
import pl.bibobus.app.util.fmt2
import pl.bibobus.app.util.fmtKm
import pl.bibobus.app.util.longDate
import pl.bibobus.core.Accuracy
import pl.bibobus.core.FillUpResult
import java.time.LocalDate

private enum class Filter { ALL, YEAR, MONTH }

@Composable
fun HistoryScreen(state: UiState, onOpen: (Long) -> Unit, onBack: () -> Unit) {
    var filter by remember { mutableStateOf(Filter.ALL) }
    val now = LocalDate.now()
    val list = state.results.filter {
        val d = LocalDate.ofEpochDay(it.fillUp.dateEpochDay)
        when (filter) {
            Filter.ALL -> true
            Filter.YEAR -> d.year == now.year
            Filter.MONTH -> d.year == now.year && d.month == now.month
        }
    }

    Scaffold(containerColor = Ground, topBar = { BackTopBar("Historia", onBack) }) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(padding),
        ) {
            item { ChartCard(state.results.filter { it.consumption != null }.take(12).reversed()) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    FilterChip(filter == Filter.ALL, { filter = Filter.ALL }, { Text("Wszystkie") })
                    FilterChip(filter == Filter.YEAR, { filter = Filter.YEAR }, { Text(now.year.toString()) })
                    FilterChip(filter == Filter.MONTH, { filter = Filter.MONTH }, { Text("Ten miesiąc") })
                }
            }
            if (list.isEmpty()) {
                item { Text("Brak tankowań w tym okresie.", color = Muted, modifier = Modifier.padding(8.dp)) }
            }
            items(list, key = { it.fillUp.id }) { r -> HistoryItem(r) { onOpen(r.fillUp.id) } }
            item { SmallMuted("Dotknij wpisu, aby poprawić koszt lub inne dane.", Modifier.padding(4.dp)) }
        }
    }
}

@Composable
private fun ChartCard(points: List<FillUpResult>) {
    Card {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Spalanie l/100 km", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                SmallMuted("ostatnie ${points.size}")
            }
            Spacer(Modifier.height(12.dp))
            if (points.isEmpty()) {
                SmallMuted("Wykres pojawi się po dwóch tankowaniach.")
            } else {
                val values = points.map { it.consumption!!.litersPer100Km }
                val avg = values.average()
                val max = (values.maxOrNull() ?: 1.0) * 1.15
                Box {
                    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                        val gap = 8.dp.toPx()
                        val barW = (size.width - gap * (points.size - 1)) / points.size
                        points.forEachIndexed { i, r ->
                            val h = (r.consumption!!.litersPer100Km / max * size.height).toFloat()
                            val color = if (r.consumption!!.accuracy == Accuracy.EXACT) Green else Orange
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(i * (barW + gap), size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(4.dp.toPx()),
                            )
                        }
                        val y = (size.height - avg / max * size.height).toFloat()
                        drawLine(
                            color = Muted,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Legend(Green, "dokładne")
                    Legend(Orange, "przybliżone")
                    SmallMuted("- - - średnia ${avg.fmt1()}")
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(Modifier.width(6.dp))
        SmallMuted(label)
    }
}

@Composable
private fun HistoryItem(r: FillUpResult, onClick: () -> Unit) {
    val f = r.fillUp
    Card(Modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row {
                Text(
                    "${f.dateEpochDay.longDate()} · ${f.odometerKm.fmtKm()} km",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                val c = r.consumption
                Text(
                    c?.let { it.label() + " l" } ?: "–",
                    fontWeight = FontWeight.Bold,
                    color = c?.let { accuracyColor(it.accuracy) } ?: Muted,
                )
            }
            val status = if (f.isFull) "do pełna" else
                "częściowe" + (f.estimatedLitersAfter?.let { ", w baku ~${it.fmtKm()} l" } ?: "")
            SmallMuted(
                "${f.liters.fmt1()} l · ${f.costPln.fmt2()} zł (${f.pricePerLiter.fmt2()} zł/l) · " +
                    "${r.distanceSincePreviousKm.fmtKm()} km · $status",
                Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            MixBar(f.mix)
            Text(
                "miasto ${f.mix.cityPct}% · trasa ${f.mix.roadPct}% · autostrada ${f.mix.highwayPct}%",
                fontSize = 11.sp,
                color = Muted,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
