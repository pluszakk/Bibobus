package pl.bibobus.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bibobus.app.ui.theme.Green
import pl.bibobus.app.ui.theme.GreenLight
import pl.bibobus.app.ui.theme.Ground
import pl.bibobus.app.ui.theme.Muted
import pl.bibobus.app.ui.theme.Orange
import pl.bibobus.app.ui.theme.OrangeText
import pl.bibobus.app.util.fmt1
import pl.bibobus.core.Accuracy
import pl.bibobus.core.Consumption
import pl.bibobus.core.DrivingMix

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Ground),
    )
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
    ) { content() }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Muted,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp),
    )
}

@Composable
fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    decimal: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || it == ',' || it == '.' || it == ' ' }) },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    )
}

fun accuracyColor(a: Accuracy) = if (a == Accuracy.EXACT) Green else OrangeText

/** "7,1" albo "~6,9" dla wyniku przybliżonego. */
fun Consumption.label(): String = (if (accuracy == Accuracy.APPROXIMATE) "~" else "") + litersPer100Km.fmt1()

@Composable
fun MixBar(mix: DrivingMix, modifier: Modifier = Modifier, height: Int = 6) {
    Row(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape((height / 2).dp)),
        horizontalArrangement = Arrangement.Start,
    ) {
        if (mix.cityPct > 0) Box(Modifier.weight(mix.cityPct.toFloat()).fillMaxHeight().background(Green))
        if (mix.roadPct > 0) Box(Modifier.weight(mix.roadPct.toFloat()).fillMaxHeight().background(GreenLight))
        if (mix.highwayPct > 0) Box(Modifier.weight(mix.highwayPct.toFloat()).fillMaxHeight().background(Orange))
    }
}

@Composable
fun SmallMuted(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 12.sp, color = Muted, modifier = modifier)
}

@Composable
fun LabeledValue(label: String, value: String, color: Color = Color.Unspecified) {
    Column {
        Text(label, fontSize = 12.sp, color = color.copy(alpha = 0.8f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}
