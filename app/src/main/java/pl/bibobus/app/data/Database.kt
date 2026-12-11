package pl.bibobus.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import pl.bibobus.core.DrivingMix
import pl.bibobus.core.FillUp
import pl.bibobus.core.VehicleSetup

@Entity(tableName = "fill_ups")
data class FillUpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val odometerKm: Double,
    val liters: Double,
    val costPln: Double,
    val isFull: Boolean,
    val estimatedLitersAfter: Double?,
    val cityPct: Int,
    val roadPct: Int,
    val highwayPct: Int,
) {
    fun toModel() = FillUp(
        id = id,
        dateEpochDay = dateEpochDay,
        odometerKm = odometerKm,
        liters = liters,
        costPln = costPln,
        isFull = isFull,
        estimatedLitersAfter = estimatedLitersAfter,
        mix = runCatching { DrivingMix(cityPct, roadPct, highwayPct) }.getOrDefault(DrivingMix.DEFAULT),
    )

    companion object {
        fun from(f: FillUp) = FillUpEntity(
            id = f.id,
            dateEpochDay = f.dateEpochDay,
            odometerKm = f.odometerKm,
            liters = f.liters,
            costPln = f.costPln,
            isFull = f.isFull,
            estimatedLitersAfter = f.estimatedLitersAfter,
            cityPct = f.mix.cityPct,
            roadPct = f.mix.roadPct,
            highwayPct = f.mix.highwayPct,
        )
    }
}

/** Jeden wiersz (id = 1) z ustawieniami pojazdu. */
@Entity(tableName = "vehicle")
data class VehicleEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val tankCapacityLiters: Double,
    val initialOdometerKm: Double,
    val initialFuelLiters: Double,
) {
    fun toSetup() = VehicleSetup(tankCapacityLiters, initialOdometerKm, initialFuelLiters)
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fill_ups ORDER BY odometerKm ASC")
    fun observeFillUps(): Flow<List<FillUpEntity>>

    @Query("SELECT * FROM fill_ups WHERE id = :id")
    suspend fun getFillUp(id: Long): FillUpEntity?

    @Upsert
    suspend fun upsertFillUp(entity: FillUpEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<FillUpEntity>)

    @Delete
    suspend fun deleteFillUp(entity: FillUpEntity)

    @Query("SELECT * FROM vehicle WHERE id = 1")
    fun observeVehicle(): Flow<VehicleEntity?>

    @Upsert
    suspend fun upsertVehicle(entity: VehicleEntity)
}

@Database(entities = [FillUpEntity::class, VehicleEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): FuelDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "bibobus.db")
                .build().also { instance = it }
        }
    }
}

class FuelRepository(db: AppDatabase) {
    private val dao = db.dao()

    val fillUps: Flow<List<FillUpEntity>> = dao.observeFillUps()
    val vehicle: Flow<VehicleEntity?> = dao.observeVehicle()

    suspend fun getFillUp(id: Long) = dao.getFillUp(id)
    suspend fun save(fillUp: FillUp) = dao.upsertFillUp(FillUpEntity.from(fillUp))
    suspend fun delete(id: Long) { dao.getFillUp(id)?.let { dao.deleteFillUp(it) } }
    suspend fun saveVehicle(v: VehicleEntity) = dao.upsertVehicle(v)
    suspend fun importAll(list: List<FillUp>) = dao.insertAll(list.map { FillUpEntity.from(it.copy(id = 0)) })
}
