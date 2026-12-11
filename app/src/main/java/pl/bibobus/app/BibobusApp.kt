package pl.bibobus.app

import android.app.Application
import pl.bibobus.app.data.AppDatabase
import pl.bibobus.app.data.FuelRepository

class BibobusApp : Application() {
    val repository: FuelRepository by lazy { FuelRepository(AppDatabase.get(this)) }
}
