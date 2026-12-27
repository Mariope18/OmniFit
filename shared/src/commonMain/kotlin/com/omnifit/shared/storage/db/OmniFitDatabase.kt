package com.omnifit.shared.storage.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

const val OMNIFIT_DB_NAME = "omnifit.db"

@Database(
    entities = [
        CatalogExerciseEntity::class,
        WorkoutTemplateEntity::class,
        MesocycleEntity::class,
        WorkoutSessionLogEntity::class,
        BodyMeasurementEntity::class
    ],
    version = 2,
    exportSchema = true
)
@ConstructedBy(OmniFitDatabaseConstructor::class)
abstract class OmniFitDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun programDao(): ProgramDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object OmniFitDatabaseConstructor : RoomDatabaseConstructor<OmniFitDatabase> {
    override fun initialize(): OmniFitDatabase
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE catalog_exercises ADD COLUMN subGroup TEXT")
    }
}

fun buildOmniFitDatabase(builder: RoomDatabase.Builder<OmniFitDatabase>): OmniFitDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
