package pl.bibobus.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.bibobus.app.data.VehicleEntity
import pl.bibobus.core.Csv
import pl.bibobus.core.FillUp
import pl.bibobus.core.FillUpResult
import pl.bibobus.core.FuelCalculator
import pl.bibobus.core.Summary

data class UiState(
    val loading: Boolean = true,
    val vehicle: VehicleEntity? = null,
    /** Od najnowszego do najstarszego. */
    val results: List<FillUpResult> = emptyList(),
    val summary: Summary? = null,
) {
    val lastOdometer: Double? get() = results.firstOrNull()?.fillUp?.odometerKm ?: vehicle?.initialOdometerKm
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as BibobusApp).repository

    val state: StateFlow<UiState> = combine(repo.vehicle, repo.fillUps) { vehicle, entities ->
        val fillUps = entities.map { it.toModel() }
        if (vehicle == null) {
            UiState(loading = false)
        } else {
            val setup = vehicle.toSetup()
            UiState(
                loading = false,
                vehicle = vehicle,
                results = FuelCalculator.compute(setup, fillUps).reversed(),
                summary = FuelCalculator.summarize(setup, fillUps),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    suspend fun getFillUp(id: Long): FillUp? = repo.getFillUp(id)?.toModel()

    fun save(fillUp: FillUp) = viewModelScope.launch { repo.save(fillUp) }
    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }
    fun saveVehicle(v: VehicleEntity) = viewModelScope.launch { repo.saveVehicle(v) }

    fun exportCsv(): String = Csv.export(state.value.results.map { it.fillUp })

    /** Zwraca liczbę zaimportowanych wpisów. */
    suspend fun importCsv(text: String): Int {
        val list = Csv.import(text)
        repo.importAll(list)
        return list.size
    }
}
