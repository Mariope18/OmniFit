package com.omnifit.shared.storage.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_exercises ORDER BY name ASC")
    fun observeAll(): Flow<List<CatalogExerciseEntity>>

    @Query("SELECT * FROM catalog_exercises ORDER BY name ASC")
    suspend fun getAllOnce(): List<CatalogExerciseEntity>

    @Query("SELECT COUNT(*) FROM catalog_exercises")
    suspend fun countAll(): Int

    @Upsert
    suspend fun upsertAll(items: List<CatalogExerciseEntity>)

    @Upsert
    suspend fun upsert(item: CatalogExerciseEntity)

    @Query("DELETE FROM catalog_exercises WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomById(id: String)

    @Query("DELETE FROM catalog_exercises WHERE isCustom = 0")
    suspend fun deleteAllDefault()
}

@Dao
interface ProgramDao {
    @Query("SELECT * FROM workout_templates WHERE source = :source ORDER BY updatedAtEpochMs DESC, name ASC")
    fun observeTemplatesBySource(source: String): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates ORDER BY updatedAtEpochMs DESC, name ASC")
    suspend fun getAllTemplatesOnce(): List<WorkoutTemplateEntity>

    @Upsert
    suspend fun upsertTemplate(template: WorkoutTemplateEntity)

    @Query("DELETE FROM workout_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: String)

    @Query("DELETE FROM workout_templates")
    suspend fun clearAllTemplates()

    @Query("SELECT * FROM mesocycles WHERE source = :source ORDER BY isActive DESC, createdAtEpochMs DESC")
    fun observeMesocyclesBySource(source: String): Flow<List<MesocycleEntity>>

    @Query("SELECT * FROM mesocycles ORDER BY isActive DESC, createdAtEpochMs DESC")
    suspend fun getAllMesocyclesOnce(): List<MesocycleEntity>

    @Upsert
    suspend fun upsertMesocycle(mesocycle: MesocycleEntity)

    @Query("DELETE FROM mesocycles WHERE id = :id")
    suspend fun deleteMesocycleById(id: String)

    @Query("DELETE FROM mesocycles")
    suspend fun clearAllMesocycles()
}

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_session_logs ORDER BY completedAtEpochMs DESC")
    fun observeAllLogs(): Flow<List<WorkoutSessionLogEntity>>

    @Query("SELECT * FROM workout_session_logs ORDER BY completedAtEpochMs DESC")
    suspend fun getAllLogsOnce(): List<WorkoutSessionLogEntity>

    @Upsert
    suspend fun upsertLog(log: WorkoutSessionLogEntity)

    @Query("DELETE FROM workout_session_logs WHERE id = :id")
    suspend fun deleteLogById(id: String)

    @Query("DELETE FROM workout_session_logs")
    suspend fun clearAllLogs()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY recordedAtEpochMs DESC")
    fun observeAllMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY recordedAtEpochMs DESC")
    suspend fun getAllMeasurementsOnce(): List<BodyMeasurementEntity>

    @Upsert
    suspend fun upsertMeasurement(entry: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: String)

    @Query("DELETE FROM body_measurements")
    suspend fun clearAllMeasurements()
}
