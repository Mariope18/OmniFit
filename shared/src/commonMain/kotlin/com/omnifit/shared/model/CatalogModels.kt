package com.omnifit.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class MuscleGroup(val label: String) {
    SPINTA("Spinta"),
    TIRATA("Tirata"),
    GAMBE("Gambe"),
    CORE("Core"),
    MOBILITA("Mobilità"),
    ALTRO("Altro")
}

@Serializable
enum class EquipmentType(val label: String) {
    MANUBRI("Manubri"),
    BILANCIERE("Bilanciere"),
    CORPO_LIBERO("Corpo libero"),
    MACCHINE("Macchine"),
    CAVI("Cavi"),
    KETTLEBELL("Kettlebell"),
    ELASTICI("Elastici"),
    ALTRO("Altro")
}

@Serializable
data class CatalogExercise(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: EquipmentType,
    val isUnilateral: Boolean = false,
    val isTimed: Boolean = false,
    val isBodyweight: Boolean = false,
    val isCustom: Boolean = false,
    val aliases: List<String> = emptyList()
)

object DefaultCatalog {
    val exercises: List<CatalogExercise> = listOf(
        // Spinta
        CatalogExercise(
            id = "panca_manubri",
            name = "Panca piana manubri",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("panca manubri", "spinte piane manubri", "dumbbell bench press")
        ),
        CatalogExercise(
            id = "panca_inclinata_manubri",
            name = "Panca inclinata manubri",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("spinte inclinate manubri", "incline dumbbell press")
        ),
        CatalogExercise(
            id = "panca_piana_bilanciere",
            name = "Panca piana bilanciere",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("panca piana", "bench press")
        ),
        CatalogExercise(
            id = "croci_manubri",
            name = "Croci manubri",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("croci piane", "dumbbell fly")
        ),
        CatalogExercise(
            id = "military_manubri",
            name = "Military Press manubri",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("lento avanti manubri", "shoulder press manubri", "military manubri")
        ),
        CatalogExercise(
            id = "alzate_laterali",
            name = "Alzate laterali",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("lateral raise", "alzate laterali manubri")
        ),
        CatalogExercise(
            id = "french_press_manubri",
            name = "French Press manubri",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("estensioni tricipiti manubri", "skull crusher manubri")
        ),
        CatalogExercise(
            id = "push_up",
            name = "Piegamenti a terra (Push-Up)",
            muscleGroup = MuscleGroup.SPINTA,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("push up", "push-up", "piegamenti")
        ),
        // Tirata
        CatalogExercise(
            id = "rematore_manubrio",
            name = "Rematore con manubrio",
            muscleGroup = MuscleGroup.TIRATA,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("rematore manubrio", "one arm row", "rematore singolo")
        ),
        CatalogExercise(
            id = "trazioni",
            name = "Trazioni alla sbarra",
            muscleGroup = MuscleGroup.TIRATA,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("trazioni", "pull up", "pull-up")
        ),
        CatalogExercise(
            id = "lat_machine",
            name = "Lat Machine",
            muscleGroup = MuscleGroup.TIRATA,
            equipment = EquipmentType.CAVI,
            aliases = listOf("lat pulldown", "lat machine presa larga")
        ),
        CatalogExercise(
            id = "pulley_basso",
            name = "Pulley basso",
            muscleGroup = MuscleGroup.TIRATA,
            equipment = EquipmentType.CAVI,
            aliases = listOf("seated cable row", "rematore cavo basso")
        ),
        CatalogExercise(
            id = "curl_manubri",
            name = "Curl bicipiti manubri",
            muscleGroup = MuscleGroup.TIRATA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("curl manubri", "bicep curl", "curl alternato")
        ),
        CatalogExercise(
            id = "hammer_curl",
            name = "Hammer Curl manubri",
            muscleGroup = MuscleGroup.TIRATA,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("curl a martello", "hammer curl")
        ),
        // Gambe
        CatalogExercise(
            id = "squat_bulgaro",
            name = "Squat Bulgaro con manubri",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("squat bulgaro", "bulgarian split squat", "bulgaro")
        ),
        CatalogExercise(
            id = "squat_bilanciere",
            name = "Squat bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("back squat", "squat")
        ),
        CatalogExercise(
            id = "goblet_squat",
            name = "Goblet Squat",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("squat goblet", "goblet squat manubrio")
        ),
        CatalogExercise(
            id = "affondi_indietro_manubri",
            name = "Affondi indietro manubri",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("affondi indietro", "reverse lunge", "affondi manubri")
        ),
        CatalogExercise(
            id = "rdl_manubri",
            name = "Stacco rumeno manubri",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("rdl manubri", "rdl", "romanian deadlift")
        ),
        CatalogExercise(
            id = "stacco_bilanciere",
            name = "Stacco da terra bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("stacco", "deadlift")
        ),
        CatalogExercise(
            id = "hip_thrust",
            name = "Hip Thrust",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("hip thrust bilanciere", "ponte glutei bilanciere")
        ),
        CatalogExercise(
            id = "leg_press",
            name = "Leg Press 45°",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("leg press", "pressa gambe")
        ),
        CatalogExercise(
            id = "leg_extension",
            name = "Leg Extension",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("leg ext")
        ),
        CatalogExercise(
            id = "leg_curl",
            name = "Leg Curl",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("leg curl sdraiato", "leg curl seduto")
        ),
        CatalogExercise(
            id = "calf_raise_rialzo",
            name = "Calf Raise su rialzo",
            muscleGroup = MuscleGroup.GAMBE,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isBodyweight = true,
            aliases = listOf("calf raise", "polpacci su scalino", "polpacci")
        ),
        // Core
        CatalogExercise(
            id = "plank",
            name = "Plank isometrico",
            muscleGroup = MuscleGroup.CORE,
            equipment = EquipmentType.CORPO_LIBERO,
            isTimed = true,
            isBodyweight = true,
            aliases = listOf("plank", "plank frontale")
        ),
        CatalogExercise(
            id = "side_plank",
            name = "Side Plank",
            muscleGroup = MuscleGroup.CORE,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isTimed = true,
            isBodyweight = true,
            aliases = listOf("plank laterale", "side plank isometrico")
        ),
        CatalogExercise(
            id = "dead_bug",
            name = "Dead Bug",
            muscleGroup = MuscleGroup.CORE,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("deadbug")
        )
    )
}
