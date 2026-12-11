package pl.bibobus.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.bibobus.app.MainViewModel
import pl.bibobus.app.UiState
import pl.bibobus.app.data.VehicleEntity
import pl.bibobus.app.ui.theme.Green
import pl.bibobus.app.ui.theme.Ground
import pl.bibobus.app.ui.theme.Muted
import pl.bibobus.app.ui.theme.OrangeText
import pl.bibobus.app.util.forInput
import pl.bibobus.core.parseDecimal

@Composable
fun SettingsScreen(vm: MainViewModel, state: UiState, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val v = state.vehicle

    var name by remember { mutableStateOf("Bibobus") }
    var capacity by remember { mutableStateOf("") }
    var startOdo by remember { mutableStateOf("") }
    var startFuel by remember { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }

    LaunchedEffect(v) {
        if (v != null) {
            name = v.name
            capacity = v.tankCapacityLiters.forInput()
            startOdo = v.initialOdometerKm.forInput()
            startFuel = v.initialFuelLiters.forInput()
        }
    }

    val pCapacity = parseDecimal(capacity)?.takeIf { it > 0 }
    val pOdo = parseDecimal(startOdo)
    val pFuel = parseDecimal(startFuel)?.takeIf { it >= 0 && (pCapacity == null || it <= pCapacity) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val csv = vm.exportCsv()
        scope.launch {
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
            }
            Toast.makeText(context, "Wyeksportowano", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            } ?: ""
            val n = vm.importCsv(text)
            Toast.makeText(context, "Zaimportowano: $n", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(containerColor = Ground, topBar = { BackTopBar("Pojazd i ustawienia", onBack) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            SectionLabel("Pojazd")
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nazwa") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField("Pojemność baku (l)", capacity, { capacity = it }, Modifier.fillMaxWidth(), showErrors && pCapacity == null)
            }

            SectionLabel("Stan początkowy")
            Card(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Od tego miejsca liczymy spalanie. Bak nie musi być pusty ani pełny: podaj, ile mniej więcej w nim jest.",
                        fontSize = 13.sp,
                        color = Muted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumberField("Przebieg startowy", startOdo, { startOdo = it }, Modifier.weight(1f), showErrors && pOdo == null)
                        NumberField("W baku ok. (l)", startFuel, { startFuel = it }, Modifier.weight(1f), showErrors && pFuel == null)
                    }
                }
            }

            Button(
                onClick = {
                    if (pCapacity == null || pOdo == null || pFuel == null) {
                        showErrors = true
                    } else {
                        vm.saveVehicle(VehicleEntity(1, name.ifBlank { "Bibobus" }, pCapacity, pOdo, pFuel))
                        onBack()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            ) { Text("Zapisz") }
            if (showErrors) {
                Text(
                    "Uzupełnij poprawnie pola zaznaczone na czerwono (paliwo w baku nie może przekraczać pojemności).",
                    fontSize = 12.sp,
                    color = OrangeText,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            SectionLabel("Jak liczymy spalanie")
            Card(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Dokładnie: między dwoma tankowaniami do pełna. Litry z tankowań pomiędzy dzielimy przez przejechane km.",
                        fontSize = 13.sp,
                        color = Green,
                    )
                    Text(
                        "Przybliżenie (~): przy częściowym tankowaniu, z Twojego szacunku poziomu paliwa w baku.",
                        fontSize = 13.sp,
                        color = OrangeText,
                    )
                }
            }

            if (v != null) {
                SectionLabel("Dane")
                Card(Modifier.padding(horizontal = 16.dp)) {
                    Column {
                        TextButton(onClick = { exportLauncher.launch("bibobus.csv") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Eksport do CSV", fontWeight = FontWeight.Medium, color = Color.Unspecified)
                        }
                        HorizontalDivider(color = Color(0xFFEDEFEC))
                        TextButton(
                            onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Import z CSV", fontWeight = FontWeight.Medium, color = Color.Unspecified)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
