package com.omnifit.shared.storage

import com.omnifit.shared.model.BodyMeasurementEntry
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.DefaultCatalog
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.UserPreferences
import com.omnifit.shared.model.UserProfile
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.model.WorkoutSource
import com.omnifit.shared.storage.db.OmniFitDatabase
import com.omnifit.shared.storage.db.toDomain
import com.omnifit.shared.storage.db.toEntity
import com.omnifit.shared.storage.preferences.UserSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable

@Serializable
data class OmniFitBackupSnapshot(
    val version: Int = 1,
    val exportedAtEpochMs: Long = 0L,
    val profile: UserProfile,
    val preferences: UserPreferences,
    val customExercises: List<CatalogExercise> = emptyList(),
    val templates: List<WorkoutDayTemplate> = emptyList(),
    val mesocycles: List<Mesocycle> = emptyList(),
    val logs: List<WorkoutSessionLog> = emptyList(),
    val measurements: List<BodyMeasurementEntry> = emptyList()
)

class OmniFitLocalRepository(
    private val database: OmniFitDatabase,
    val settings: UserSettingsRepository
) {
    private val catalogDao = database.catalogDao()
    private val programDao = database.programDao()
    private val workoutLogDao = database.workoutLogDao()
    private val bodyMeasurementDao = database.bodyMeasurementDao()

    val catalogFlow: Flow<List<CatalogExercise>> = catalogDao.observeAll().map { rows ->
        rows.map { it.toDomain() }
    }

    val logsFlow: Flow<List<WorkoutSessionLog>> = workoutLogDao.observeAllLogs().map { rows ->
        rows.map { it.toDomain() }
    }

    val measurementsFlow: Flow<List<BodyMeasurementEntry>> = bodyMeasurementDao.observeAllMeasurements().map { rows ->
        rows.map { it.toDomain() }
    }

    fun observeTemplates(source: WorkoutSource): Flow<List<WorkoutDayTemplate>> =
        programDao.observeTemplatesBySource(source.name).map { rows -> rows.map { it.toDomain() } }

    fun observeMesocycles(source: WorkoutSource): Flow<List<Mesocycle>> =
        programDao.observeMesocyclesBySource(source.name).map { rows -> rows.map { it.toDomain() } }

    suspend fun ensureDefaultCatalogSeeded() {
        catalogDao.upsertAll(DefaultCatalog.exercises.map { it.toEntity() })
    }

    suspend fun upsertCatalogExercise(exercise: CatalogExercise) {
        catalogDao.upsert(exercise.toEntity())
    }

    suspend fun deleteCustomExercise(id: String) {
        catalogDao.deleteCustomById(id)
    }

    suspend fun upsertTemplate(template: WorkoutDayTemplate, updatedAtEpochMs: Long = Clock.System.now().toEpochMilliseconds()) {
        programDao.upsertTemplate(template.toEntity(updatedAtEpochMs))
    }

    suspend fun deleteTemplate(id: String) {
        programDao.deleteTemplateById(id)
    }

    suspend fun upsertMesocycle(mesocycle: Mesocycle) {
        programDao.upsertMesocycle(mesocycle.toEntity())
    }

    suspend fun deleteMesocycle(id: String) {
        programDao.deleteMesocycleById(id)
    }

    suspend fun upsertLog(log: WorkoutSessionLog) {
        workoutLogDao.upsertLog(log.toEntity())
    }

    suspend fun deleteLog(id: String) {
        workoutLogDao.deleteLogById(id)
    }

    suspend fun upsertMeasurement(entry: BodyMeasurementEntry) {
        bodyMeasurementDao.upsertMeasurement(entry.toEntity())
    }

    suspend fun deleteMeasurement(id: String) {
        bodyMeasurementDao.deleteMeasurementById(id)
    }

    suspend fun exportBackupSnapshot(): OmniFitBackupSnapshot {
        val profile = settings.getProfileOnce()
        val preferences = settings.getPreferencesOnce()
        val customExercises = catalogDao.getAllOnce().map { it.toDomain() }.filter { it.isCustom }
        val templates = programDao.getAllTemplatesOnce().map { it.toDomain() }
        val mesocycles = programDao.getAllMesocyclesOnce().map { it.toDomain() }
        val logs = workoutLogDao.getAllLogsOnce().map { it.toDomain() }
        val measurements = bodyMeasurementDao.getAllMeasurementsOnce().map { it.toDomain() }
        return OmniFitBackupSnapshot(
            version = 1,
            exportedAtEpochMs = Clock.System.now().toEpochMilliseconds(),
            profile = profile,
            preferences = preferences,
            customExercises = customExercises,
            templates = templates,
            mesocycles = mesocycles,
            logs = logs,
            measurements = measurements
        )
    }

    suspend fun exportBackupJson(): String =
        OmniFitPrettyJson.encodeToString(OmniFitBackupSnapshot.serializer(), exportBackupSnapshot())

    suspend fun importBackupJson(rawJson: String): OmniFitBackupSnapshot {
        val snapshot = OmniFitJson.decodeFromString(OmniFitBackupSnapshot.serializer(), rawJson)
        settings.replaceAll(snapshot.profile, snapshot.preferences)

        ensureDefaultCatalogSeeded()
        if (snapshot.customExercises.isNotEmpty()) {
            catalogDao.upsertAll(snapshot.customExercises.map { it.copy(isCustom = true).toEntity() })
        }

        programDao.clearAllTemplates()
        snapshot.templates.forEach { template ->
            programDao.upsertTemplate(template.toEntity(snapshot.exportedAtEpochMs))
        }

        programDao.clearAllMesocycles()
        snapshot.mesocycles.forEach { mesocycle ->
            programDao.upsertMesocycle(mesocycle.toEntity())
        }

        workoutLogDao.clearAllLogs()
        snapshot.logs.forEach { log ->
            workoutLogDao.upsertLog(log.toEntity())
        }

        bodyMeasurementDao.clearAllMeasurements()
        snapshot.measurements.forEach { entry ->
            bodyMeasurementDao.upsertMeasurement(entry.toEntity())
        }

        return snapshot
    }
}
