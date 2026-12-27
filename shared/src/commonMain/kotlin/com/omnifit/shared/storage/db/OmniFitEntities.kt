package com.omnifit.shared.storage.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.omnifit.shared.model.BodyMeasurementEntry
import com.omnifit.shared.model.CatalogExercise
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.Mesocycle
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.MuscleSubGroup
import com.omnifit.shared.model.WorkoutDayTemplate
import com.omnifit.shared.model.WorkoutSessionLog
import com.omnifit.shared.storage.OmniFitJson
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

@Entity(tableName = "catalog_exercises")
data class CatalogExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: String,
    val subGroup: String? = null,
    val equipment: String,
    val isUnilateral: Boolean,
    val isTimed: Boolean,
    val isBodyweight: Boolean,
    val isCustom: Boolean,
    val aliasesJson: String
)

@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val source: String,
    val payloadJson: String,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "mesocycles")
data class MesocycleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val source: String,
    val isActive: Boolean,
    val createdAtEpochMs: Long,
    val payloadJson: String
)

@Entity(tableName = "workout_session_logs")
data class WorkoutSessionLogEntity(
    @PrimaryKey val id: String,
    val source: String,
    val mesocycleId: String?,
    val weekNumber: Int?,
    val workoutDayId: String,
    val workoutName: String,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long,
    val durationSec: Int,
    val payloadJson: String
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    val recordedAtEpochMs: Long,
    val weightKg: Double?,
    val neckCm: Double?,
    val abdomenCm: Double?,
    val waistCm: Double?,
    val hipsCm: Double?,
    val payloadJson: String
)

private val stringListSerializer = ListSerializer(String.serializer())

fun CatalogExercise.toEntity(): CatalogExerciseEntity = CatalogExerciseEntity(
    id = id,
    name = name,
    muscleGroup = muscleGroup.name,
    subGroup = subGroup?.name,
    equipment = equipment.name,
    isUnilateral = isUnilateral,
    isTimed = isTimed,
    isBodyweight = isBodyweight,
    isCustom = isCustom,
    aliasesJson = OmniFitJson.encodeToString(stringListSerializer, aliases)
)

fun CatalogExerciseEntity.toDomain(): CatalogExercise = CatalogExercise(
    id = id,
    name = name,
    muscleGroup = MuscleGroup.fromStored(muscleGroup),
    subGroup = MuscleSubGroup.fromStored(subGroup),
    equipment = runCatching { EquipmentType.valueOf(equipment) }.getOrDefault(EquipmentType.ALTRO),
    isUnilateral = isUnilateral,
    isTimed = isTimed,
    isBodyweight = isBodyweight,
    isCustom = isCustom,
    aliases = runCatching { OmniFitJson.decodeFromString(stringListSerializer, aliasesJson) }.getOrDefault(emptyList())
)

fun WorkoutDayTemplate.toEntity(updatedAtEpochMs: Long = 0L): WorkoutTemplateEntity = WorkoutTemplateEntity(
    id = id,
    name = name,
    source = source.name,
    payloadJson = OmniFitJson.encodeToString(WorkoutDayTemplate.serializer(), this),
    updatedAtEpochMs = updatedAtEpochMs
)

fun WorkoutTemplateEntity.toDomain(): WorkoutDayTemplate =
    OmniFitJson.decodeFromString(WorkoutDayTemplate.serializer(), payloadJson)

fun Mesocycle.toEntity(): MesocycleEntity = MesocycleEntity(
    id = id,
    name = name,
    source = source.name,
    isActive = isActive,
    createdAtEpochMs = createdAtEpochMs,
    payloadJson = OmniFitJson.encodeToString(Mesocycle.serializer(), this)
)

fun MesocycleEntity.toDomain(): Mesocycle =
    OmniFitJson.decodeFromString(Mesocycle.serializer(), payloadJson)

fun WorkoutSessionLog.toEntity(): WorkoutSessionLogEntity = WorkoutSessionLogEntity(
    id = id,
    source = source.name,
    mesocycleId = mesocycleId,
    weekNumber = weekNumber,
    workoutDayId = workoutDayId,
    workoutName = workoutName,
    startedAtEpochMs = startedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs,
    durationSec = durationSec,
    payloadJson = OmniFitJson.encodeToString(WorkoutSessionLog.serializer(), this)
)

fun WorkoutSessionLogEntity.toDomain(): WorkoutSessionLog =
    OmniFitJson.decodeFromString(WorkoutSessionLog.serializer(), payloadJson)

fun BodyMeasurementEntry.toEntity(): BodyMeasurementEntity = BodyMeasurementEntity(
    id = id,
    recordedAtEpochMs = recordedAtEpochMs,
    weightKg = weightKg,
    neckCm = neckCm,
    abdomenCm = abdomenCm,
    waistCm = waistCm,
    hipsCm = hipsCm,
    payloadJson = OmniFitJson.encodeToString(BodyMeasurementEntry.serializer(), this)
)

fun BodyMeasurementEntity.toDomain(): BodyMeasurementEntry =
    OmniFitJson.decodeFromString(BodyMeasurementEntry.serializer(), payloadJson)
