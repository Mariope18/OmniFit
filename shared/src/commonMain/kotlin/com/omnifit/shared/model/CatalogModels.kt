package com.omnifit.shared.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object MuscleGroupSerializer : KSerializer<MuscleGroup> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.omnifit.shared.model.MuscleGroup", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: MuscleGroup) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): MuscleGroup =
        MuscleGroup.fromStored(decoder.decodeString())
}

@Serializable(with = MuscleGroupSerializer::class)
enum class MuscleGroup(val label: String) {
    PETTO("Petto"),
    DORSO("Dorso"),
    SPALLE("Spalle"),
    BRACCIA("Braccia"),
    GAMBE("Gambe"),
    GLUTEI("Glutei"),
    POLPACCI("Polpacci"),
    ADDOME("Addome");

    fun subGroups(): List<MuscleSubGroup> = when (this) {
        BRACCIA -> listOf(MuscleSubGroup.BICIPITI, MuscleSubGroup.TRICIPITI)
        GAMBE -> listOf(MuscleSubGroup.QUADRICIPITI, MuscleSubGroup.FEMORALI)
        else -> emptyList()
    }

    companion object {
        fun fromStored(raw: String): MuscleGroup {
            val upper = raw.trim().uppercase()
            entries.firstOrNull { it.name == upper }?.let { return it }
            return when (upper) {
                "SPINTA" -> PETTO
                "TIRATA" -> DORSO
                "CORE" -> ADDOME
                "MOBILITA" -> GAMBE
                "ALTRO" -> PETTO
                else -> PETTO
            }
        }
    }
}

@Serializable
enum class MuscleSubGroup(val label: String, val parent: MuscleGroup) {
    BICIPITI("Bicipiti", MuscleGroup.BRACCIA),
    TRICIPITI("Tricipiti", MuscleGroup.BRACCIA),
    QUADRICIPITI("Quadricipiti", MuscleGroup.GAMBE),
    FEMORALI("Femorali", MuscleGroup.GAMBE);

    companion object {
        fun fromStored(raw: String?): MuscleSubGroup? {
            val upper = raw?.trim()?.uppercase().orEmpty()
            if (upper.isEmpty()) return null
            return entries.firstOrNull { it.name == upper }
        }
    }
}

@Serializable
enum class EquipmentType(val label: String) {
    BILANCIERE("Bilanciere"),
    MANUBRI("Manubri"),
    MACCHINE("Macchine"),
    CAVI("Cavi"),
    CORPO_LIBERO("Corpo libero"),
    KETTLEBELL("Kettlebell"),
    ELASTICI("Elastici"),
    ALTRO("Altro")
}

@Serializable
data class CatalogExercise(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val subGroup: MuscleSubGroup? = null,
    val equipment: EquipmentType,
    val isUnilateral: Boolean = false,
    val isTimed: Boolean = false,
    val isBodyweight: Boolean = false,
    val isCustom: Boolean = false,
    val aliases: List<String> = emptyList()
) {
    fun groupSummaryLabel(): String =
        if (subGroup != null) "${muscleGroup.label} · ${subGroup.label}" else muscleGroup.label
}

object DefaultCatalog {
    val exercises: List<CatalogExercise> = listOf(
        // ============================================================
        // PETTO (22)
        // ============================================================
        // Bilanciere (5)
        CatalogExercise(
            id = "panca_piana_bilanciere",
            name = "Panca piana bilanciere",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("panca piana", "bench press", "flat bench", "barbell bench press")
        ),
        CatalogExercise(
            id = "panca_inclinata_bilanciere",
            name = "Panca inclinata bilanciere",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("panca inclinata", "incline bench press", "incline barbell press")
        ),
        CatalogExercise(
            id = "panca_declinata_bilanciere",
            name = "Panca declinata bilanciere",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("panca declinata", "decline bench press", "decline barbell press")
        ),
        CatalogExercise(
            id = "panca_piana_multipower",
            name = "Panca piana Multipower",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("panca piana smith machine", "smith machine bench press", "multipower bench")
        ),
        CatalogExercise(
            id = "panca_inclinata_multipower",
            name = "Panca inclinata Multipower",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("panca inclinata smith machine", "smith incline bench", "multipower inclinata")
        ),
        // Manubri (6)
        CatalogExercise(
            id = "panca_manubri",
            name = "Panca piana manubri",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("panca manubri", "spinte piane manubri", "dumbbell bench press", "db bench")
        ),
        CatalogExercise(
            id = "panca_inclinata_manubri",
            name = "Panca inclinata manubri",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("spinte inclinate manubri", "incline dumbbell press", "db incline bench")
        ),
        CatalogExercise(
            id = "panca_declinata_manubri",
            name = "Panca declinata manubri",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("spinte declinate manubri", "decline dumbbell press")
        ),
        CatalogExercise(
            id = "croci_manubri",
            name = "Croci manubri panca piana",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("croci manubri", "croci piane", "dumbbell fly", "chest fly")
        ),
        CatalogExercise(
            id = "croci_inclinata_manubri",
            name = "Croci manubri panca inclinata",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("croci inclinate", "incline dumbbell fly")
        ),
        CatalogExercise(
            id = "floor_press_manubri",
            name = "Floor press manubri",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("floor press", "spinte a terra manubri", "dumbbell floor press")
        ),
        // Macchine (4)
        CatalogExercise(
            id = "chest_press",
            name = "Chest Press",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("chest press macchina", "spinte petto macchina", "seated chest press")
        ),
        CatalogExercise(
            id = "chest_press_inclinata",
            name = "Chest Press inclinata",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("incline chest press", "spinte inclinate macchina")
        ),
        CatalogExercise(
            id = "chest_press_declinata",
            name = "Chest Press declinata",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("decline chest press", "spinte declinate macchina")
        ),
        CatalogExercise(
            id = "pectoral_machine",
            name = "Pectoral Machine (Croci macchina)",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("pec deck", "pectoral", "croci macchina", "butterfly", "machine fly")
        ),
        // Cavi (3)
        CatalogExercise(
            id = "croci_cavi_alti",
            name = "Croci ai cavi alti",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CAVI,
            aliases = listOf("high to low cable fly", "croci cavi", "cable crossover")
        ),
        CatalogExercise(
            id = "croci_cavi_bassi",
            name = "Croci ai cavi bassi",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CAVI,
            aliases = listOf("low to high cable fly", "croci dal basso")
        ),
        CatalogExercise(
            id = "chest_press_cavi",
            name = "Chest Press ai cavi",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CAVI,
            aliases = listOf("spinte ai cavi", "cable chest press")
        ),
        // Corpo libero (4)
        CatalogExercise(
            id = "push_up",
            name = "Piegamenti a terra (Push-Up)",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("push up", "push-up", "piegamenti", "flessioni")
        ),
        CatalogExercise(
            id = "push_up_inclinati",
            name = "Piegamenti inclinati",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("incline push up", "piegamenti mani rialzo", "push up inclinati")
        ),
        CatalogExercise(
            id = "push_up_declinati",
            name = "Piegamenti declinati",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("decline push up", "piegamenti piedi rialzo", "push up declinati")
        ),
        CatalogExercise(
            id = "dip_petto",
            name = "Dip alle parallele (focus petto)",
            muscleGroup = MuscleGroup.PETTO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("dip", "dips", "chest dip", "parallele petto")
        ),

        // ============================================================
        // DORSO (27)
        // ============================================================
        // Bilanciere (4)
        CatalogExercise(
            id = "rematore_bilanciere",
            name = "Rematore bilanciere",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("barbell row", "bent over row", "rematore prono")
        ),
        CatalogExercise(
            id = "pendlay_row",
            name = "Pendlay Row",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("rematore pendlay", "pendlay")
        ),
        CatalogExercise(
            id = "t_bar_row",
            name = "T-Bar Row",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("t bar", "rematore t bar", "landmine row")
        ),
        CatalogExercise(
            id = "seal_row_bilanciere",
            name = "Seal Row bilanciere",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("seal row", "rematore su panca bilanciere")
        ),
        // Manubri (4)
        CatalogExercise(
            id = "rematore_manubrio",
            name = "Rematore manubrio",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("rematore con manubrio", "rematore singolo", "one arm row", "dumbbell row")
        ),
        CatalogExercise(
            id = "rematore_manubrio_doppio",
            name = "Rematore manubrio doppio",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("rematore manubri", "rematore doppio manubri", "bent over dumbbell row")
        ),
        CatalogExercise(
            id = "rematore_inclinata_manubri",
            name = "Rematore manubri su panca inclinata",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("chest supported dumbbell row", "rematore su panca")
        ),
        CatalogExercise(
            id = "seal_row_manubri",
            name = "Seal Row manubri",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("dumbbell seal row")
        ),
        // Macchine (11)
        CatalogExercise(
            id = "lat_machine",
            name = "Lat Machine presa larga",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("lat machine", "lat pulldown", "wide grip lat pulldown")
        ),
        CatalogExercise(
            id = "lat_machine_stretta",
            name = "Lat Machine presa stretta",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("close grip lat pulldown", "lat stretta")
        ),
        CatalogExercise(
            id = "lat_machine_supina",
            name = "Lat Machine presa supina",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("reverse grip lat pulldown", "lat inversa", "lat presa inversa")
        ),
        CatalogExercise(
            id = "lat_machine_triangolo",
            name = "Lat Machine triangolo",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("lat triangolo", "v bar pulldown", "lat presa neutra")
        ),
        CatalogExercise(
            id = "pulley_basso",
            name = "Pulley basso",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("seated cable row", "pulley", "pulley triangolo")
        ),
        CatalogExercise(
            id = "pulley_presa_larga",
            name = "Pulley presa larga",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("wide grip seated row", "pulley largo")
        ),
        CatalogExercise(
            id = "pulley_singolo",
            name = "Pulley singolo",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            isUnilateral = true,
            aliases = listOf("pulley mono", "pulley unilaterale", "single arm cable row", "pulley un braccio")
        ),
        CatalogExercise(
            id = "vertical_row",
            name = "Vertical Row",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("row machine", "chest supported row", "rematore macchina", "seated row machine")
        ),
        CatalogExercise(
            id = "high_row",
            name = "High Row",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("high row machine", "pulley alto macchina", "lat convergent")
        ),
        CatalogExercise(
            id = "low_row",
            name = "Low Row",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("low row machine", "rematore basso macchina")
        ),
        CatalogExercise(
            id = "trazioni_assistite_macchina",
            name = "Trazioni assistite (macchina)",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("assisted pull up", "easy power", "lat assistita")
        ),
        // Cavi (3)
        CatalogExercise(
            id = "pulldown_braccia_tese",
            name = "Pull-down a braccia tese",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CAVI,
            aliases = listOf("straight arm pulldown", "pullover ai cavi", "pulldown corda")
        ),
        CatalogExercise(
            id = "rematore_cavo_alto",
            name = "Rematore cavo alto",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CAVI,
            aliases = listOf("high cable row", "cable high row")
        ),
        CatalogExercise(
            id = "rematore_cavo_basso",
            name = "Rematore cavo basso",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CAVI,
            aliases = listOf("low cable row", "cable low row")
        ),
        // Corpo libero (5)
        CatalogExercise(
            id = "trazioni",
            name = "Trazioni alla sbarra presa prona",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("trazioni", "trazioni alla sbarra", "pull up", "pull-up")
        ),
        CatalogExercise(
            id = "trazioni_supine",
            name = "Trazioni presa supina (Chin-Up)",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("chin up", "chin-up", "trazioni inverse", "trazioni supine")
        ),
        CatalogExercise(
            id = "trazioni_neutre",
            name = "Trazioni presa neutra",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("neutral grip pull up", "trazioni parallele")
        ),
        CatalogExercise(
            id = "trazioni_elastico",
            name = "Trazioni con elastico",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("banded pull up", "trazioni assistite elastico")
        ),
        CatalogExercise(
            id = "australian_pull_up",
            name = "Australian Pull-Up (rematore inverso)",
            muscleGroup = MuscleGroup.DORSO,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("inverted row", "rematore inverso", "bodyweight row", "trx row")
        ),

        // ============================================================
        // SPALLE (20)
        // ============================================================
        // Bilanciere (4)
        CatalogExercise(
            id = "military_press_piedi",
            name = "Military Press in piedi",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("military press", "overhead press", "ohp", "lento avanti in piedi")
        ),
        CatalogExercise(
            id = "military_press_seduto",
            name = "Military Press seduto",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("lento avanti bilanciere", "seated overhead press", "military seduto")
        ),
        CatalogExercise(
            id = "military_press_multipower",
            name = "Military Press Multipower",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("military press smith machine", "smith overhead press", "lento multipower")
        ),
        CatalogExercise(
            id = "tirate_mento_bilanciere",
            name = "Tirate al mento bilanciere",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("upright row", "tirate al mento")
        ),
        // Manubri (7)
        CatalogExercise(
            id = "military_manubri",
            name = "Lento avanti manubri",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("military press manubri", "shoulder press manubri", "military manubri", "dumbbell shoulder press")
        ),
        CatalogExercise(
            id = "lento_avanti_singolo",
            name = "Lento avanti manubrio singolo",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("single arm shoulder press", "military singolo", "lento singolo")
        ),
        CatalogExercise(
            id = "arnold_press",
            name = "Arnold Press",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("arnold", "arnold press manubri")
        ),
        CatalogExercise(
            id = "alzate_laterali",
            name = "Alzate laterali manubri",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("alzate laterali", "lateral raise", "dumbbell lateral raise")
        ),
        CatalogExercise(
            id = "alzate_laterali_inclinata",
            name = "Alzate laterali manubrio su panca inclinata",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("incline lateral raise", "alzate laterali panca", "alzate laterali singolo")
        ),
        CatalogExercise(
            id = "alzate_frontali_manubri",
            name = "Alzate frontali manubri",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("front raise", "alzate frontali")
        ),
        CatalogExercise(
            id = "alzate_posteriori_90_manubri",
            name = "Alzate posteriori a 90° manubri",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("rear delt fly", "alzate a 90", "alzate posteriori", "croci inverse manubri")
        ),
        // Macchine (3)
        CatalogExercise(
            id = "shoulder_press",
            name = "Shoulder Press",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("shoulder press macchina", "spinte spalle macchina")
        ),
        CatalogExercise(
            id = "lateral_raise_machine",
            name = "Lateral Raise Machine",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("alzate laterali macchina", "deltoid raise machine")
        ),
        CatalogExercise(
            id = "reverse_pec_deck",
            name = "Reverse Pec Deck (alzate posteriori macchina)",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("rear delt machine", "pectoral inversa", "alzate posteriori macchina", "deltoidi posteriori macchina")
        ),
        // Cavi (4)
        CatalogExercise(
            id = "alzate_laterali_cavi",
            name = "Alzate laterali ai cavi",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.CAVI,
            isUnilateral = true,
            aliases = listOf("cable lateral raise", "alzate laterali cavo")
        ),
        CatalogExercise(
            id = "alzate_frontali_cavi",
            name = "Alzate frontali ai cavi",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.CAVI,
            aliases = listOf("cable front raise", "alzate frontali cavo")
        ),
        CatalogExercise(
            id = "alzate_posteriori_cavi",
            name = "Alzate posteriori ai cavi (croci inverse)",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.CAVI,
            aliases = listOf("cable rear delt fly", "croci inverse ai cavi")
        ),
        CatalogExercise(
            id = "face_pull",
            name = "Face Pull",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.CAVI,
            aliases = listOf("facepull", "tirate al viso", "face pull corda")
        ),
        // Corpo libero (2)
        CatalogExercise(
            id = "v_push_up",
            name = "V Push-Up",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("pike push up", "pike push-up", "piegamenti spalle", "v pushup")
        ),
        CatalogExercise(
            id = "handstand_push_up",
            name = "Handstand Push-Up",
            muscleGroup = MuscleGroup.SPALLE,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("hspu", "piegamenti in verticale")
        ),

        // ============================================================
        // BRACCIA — BICIPITI (13)
        // ============================================================
        // Bilanciere (3)
        CatalogExercise(
            id = "curl_bilanciere",
            name = "Curl bilanciere (dritto)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("barbell curl", "curl bilanciere", "bicipiti bilanciere")
        ),
        CatalogExercise(
            id = "curl_bilanciere_ez",
            name = "Curl bilanciere EZ",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("ez bar curl", "curl ez", "curl sagomato")
        ),
        CatalogExercise(
            id = "curl_inverso_bilanciere",
            name = "Curl inverso bilanciere",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("reverse curl", "curl presa prona")
        ),
        // Manubri (5)
        CatalogExercise(
            id = "curl_manubri",
            name = "Curl manubri",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("curl bicipiti manubri", "bicep curl", "curl alternato", "dumbbell curl")
        ),
        CatalogExercise(
            id = "hammer_curl",
            name = "Hammer Curl",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("hammer curl manubri", "curl a martello", "curl martello")
        ),
        CatalogExercise(
            id = "curl_inclinata_manubri",
            name = "Curl su panca inclinata manubri",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("incline dumbbell curl", "curl inclinata")
        ),
        CatalogExercise(
            id = "curl_concentrato",
            name = "Curl concentrato manubrio",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("concentration curl", "curl concentrato")
        ),
        CatalogExercise(
            id = "spider_curl_manubri",
            name = "Spider Curl manubri",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("spider curl")
        ),
        // Macchine (2)
        CatalogExercise(
            id = "curl_panca_scott_macchina",
            name = "Curl alla panca Scott (macchina)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("preacher curl", "panca scott", "scott curl")
        ),
        CatalogExercise(
            id = "biceps_curl_machine",
            name = "Biceps Curl Machine",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("curl macchina", "arm curl machine")
        ),
        // Cavi (3)
        CatalogExercise(
            id = "curl_cavi_bassi",
            name = "Curl ai cavi bassi (barra / EZ)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.CAVI,
            aliases = listOf("cable curl", "curl cavo basso", "curl ai cavi")
        ),
        CatalogExercise(
            id = "hammer_curl_cavi",
            name = "Hammer Curl ai cavi (corda)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.CAVI,
            aliases = listOf("rope hammer curl", "curl corda", "curl a martello cavi")
        ),
        CatalogExercise(
            id = "curl_cavi_singolo",
            name = "Curl ai cavi singolo",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.BICIPITI,
            equipment = EquipmentType.CAVI,
            isUnilateral = true,
            aliases = listOf("single arm cable curl", "curl cavo singolo", "bayesian curl")
        ),

        // ============================================================
        // BRACCIA — TRICIPITI (16)
        // ============================================================
        // Bilanciere (3)
        CatalogExercise(
            id = "french_press_ez",
            name = "French Press bilanciere EZ",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("skull crusher", "french press ez", "french press bilanciere")
        ),
        CatalogExercise(
            id = "panca_presa_stretta_bilanciere",
            name = "Panca piana presa stretta bilanciere",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("close grip bench press", "panca stretta")
        ),
        CatalogExercise(
            id = "panca_presa_stretta_multipower",
            name = "Panca piana presa stretta Multipower",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("close grip smith bench", "panca stretta smith machine", "panca stretta multipower")
        ),
        // Manubri (4)
        CatalogExercise(
            id = "french_press_manubri",
            name = "French Press manubri",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("estensioni tricipiti manubri", "skull crusher manubri")
        ),
        CatalogExercise(
            id = "estensioni_tricipiti_testa_manubrio",
            name = "Estensioni tricipiti sopra la testa manubrio",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("overhead triceps extension", "french press seduto manubrio")
        ),
        CatalogExercise(
            id = "estensioni_tricipiti_singolo",
            name = "Estensioni tricipiti manubrio singolo",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("single arm overhead extension", "french press singolo")
        ),
        CatalogExercise(
            id = "kickback_manubrio",
            name = "Kickback manubrio",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("tricep kickback", "estensioni dietro manubrio")
        ),
        // Macchine (2)
        CatalogExercise(
            id = "triceps_dip_machine",
            name = "Triceps Dip Machine",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("dip machine", "seated dip machine")
        ),
        CatalogExercise(
            id = "triceps_extension_machine",
            name = "Triceps Extension Machine",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("tricipiti macchina", "arm extension machine")
        ),
        // Cavi (4)
        CatalogExercise(
            id = "pushdown_corda",
            name = "Pushdown ai cavi (corda)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CAVI,
            aliases = listOf("rope pushdown", "push down corda", "tricipiti corda")
        ),
        CatalogExercise(
            id = "pushdown_barra",
            name = "Pushdown ai cavi (barra dritta)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CAVI,
            aliases = listOf("bar pushdown", "push down barra", "tricipiti barra")
        ),
        CatalogExercise(
            id = "pushdown_singolo",
            name = "Pushdown ai cavi singolo",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CAVI,
            isUnilateral = true,
            aliases = listOf("single arm pushdown", "push down singolo")
        ),
        CatalogExercise(
            id = "estensioni_tricipiti_testa_cavi",
            name = "Estensioni tricipiti sopra la testa ai cavi (corda)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CAVI,
            aliases = listOf("overhead cable extension", "katana extension", "french press cavi")
        ),
        // Corpo libero (3)
        CatalogExercise(
            id = "dip_tricipiti",
            name = "Dip alle parallele (focus tricipiti)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("tricep dip", "parallele tricipiti", "dip")
        ),
        CatalogExercise(
            id = "bench_dip",
            name = "Bench Dip (dip su panca)",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("dip panca", "dip su panca")
        ),
        CatalogExercise(
            id = "diamond_push_up",
            name = "Diamond Push-Up",
            muscleGroup = MuscleGroup.BRACCIA,
            subGroup = MuscleSubGroup.TRICIPITI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("piegamenti diamante", "piegamenti stretti", "close grip push up")
        ),

        // ============================================================
        // GAMBE — QUADRICIPITI (19)
        // ============================================================
        // Bilanciere (6)
        CatalogExercise(
            id = "squat_bilanciere",
            name = "Squat bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("back squat", "squat", "barbell squat")
        ),
        CatalogExercise(
            id = "front_squat_bilanciere",
            name = "Front Squat bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("front squat", "squat frontale")
        ),
        CatalogExercise(
            id = "squat_multipower",
            name = "Squat Multipower",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("squat smith machine", "smith squat")
        ),
        CatalogExercise(
            id = "squat_bulgaro_multipower",
            name = "Squat Bulgaro Multipower",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            isUnilateral = true,
            aliases = listOf("bulgarian split squat smith machine", "bulgaro multipower", "bulgarian multipower")
        ),
        CatalogExercise(
            id = "affondi_bilanciere",
            name = "Affondi bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            isUnilateral = true,
            aliases = listOf("barbell lunge", "affondi con bilanciere")
        ),
        CatalogExercise(
            id = "affondi_multipower",
            name = "Affondi Multipower",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.BILANCIERE,
            isUnilateral = true,
            aliases = listOf("smith machine lunge", "affondi smith machine", "split squat multipower")
        ),
        // Manubri (6)
        CatalogExercise(
            id = "goblet_squat",
            name = "Goblet Squat",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("squat goblet", "goblet squat manubrio")
        ),
        CatalogExercise(
            id = "squat_bulgaro",
            name = "Squat Bulgaro manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("squat bulgaro", "squat bulgaro con manubri", "bulgarian split squat", "bulgaro")
        ),
        CatalogExercise(
            id = "affondi_sul_posto_manubri",
            name = "Affondi sul posto manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("split squat", "affondi statici", "affondi da fermo", "static lunge")
        ),
        CatalogExercise(
            id = "affondi_indietro_manubri",
            name = "Affondi indietro manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("affondi indietro", "reverse lunge", "affondi manubri")
        ),
        CatalogExercise(
            id = "affondi_avanti_manubri",
            name = "Affondi in avanti manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("forward lunge", "affondi avanti")
        ),
        CatalogExercise(
            id = "affondi_camminati_manubri",
            name = "Affondi camminati manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("walking lunge", "affondi in camminata")
        ),
        // Macchine (4)
        CatalogExercise(
            id = "leg_press",
            name = "Leg Press 45°",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("leg press", "pressa gambe", "pressa 45")
        ),
        CatalogExercise(
            id = "leg_press_orizzontale",
            name = "Leg Press orizzontale",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("horizontal leg press", "pressa orizzontale")
        ),
        CatalogExercise(
            id = "hack_squat",
            name = "Hack Squat",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("hack squat macchina")
        ),
        CatalogExercise(
            id = "leg_extension",
            name = "Leg Extension",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("leg ext", "estensioni gambe")
        ),
        // Corpo libero (3)
        CatalogExercise(
            id = "squat_corpo_libero",
            name = "Squat a corpo libero",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("air squat", "bodyweight squat", "squat bw")
        ),
        CatalogExercise(
            id = "affondi_corpo_libero",
            name = "Affondi a corpo libero",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isBodyweight = true,
            aliases = listOf("bodyweight lunge", "affondi bw")
        ),
        CatalogExercise(
            id = "step_up",
            name = "Step-Up",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.QUADRICIPITI,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isBodyweight = true,
            aliases = listOf("step up", "salita sul box", "box step up")
        ),

        // ============================================================
        // GAMBE — FEMORALI (12)
        // ============================================================
        // Bilanciere (4)
        CatalogExercise(
            id = "stacco_bilanciere",
            name = "Stacco da terra bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("stacco", "deadlift", "stacco convenzionale")
        ),
        CatalogExercise(
            id = "rdl_bilanciere",
            name = "Stacco rumeno bilanciere (RDL)",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("rdl bilanciere", "romanian deadlift", "stacco rumeno")
        ),
        CatalogExercise(
            id = "rdl_split_stance_bilanciere",
            name = "Stacco rumeno in split stance bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.BILANCIERE,
            isUnilateral = true,
            aliases = listOf("b-stance rdl", "b stance", "stacco rumeno bilanciere singolo", "rdl singolo bilanciere")
        ),
        CatalogExercise(
            id = "good_morning_bilanciere",
            name = "Good Morning bilanciere",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("good morning", "goodmorning")
        ),
        // Manubri (3)
        CatalogExercise(
            id = "rdl_manubri",
            name = "Stacco rumeno manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("rdl manubri", "rdl", "romanian deadlift dumbbell")
        ),
        CatalogExercise(
            id = "rdl_split_stance_manubri",
            name = "Stacco rumeno in split stance manubri",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("b-stance rdl manubri", "b stance manubri", "stacco rumeno singolo manubri")
        ),
        CatalogExercise(
            id = "rdl_gamba_singola_manubrio",
            name = "Stacco rumeno gamba singola manubrio",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("single leg rdl", "stacco rumeno monopodalico", "rdl singolo manubrio")
        ),
        // Macchine (3)
        CatalogExercise(
            id = "leg_curl",
            name = "Leg Curl sdraiato",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("leg curl", "lying leg curl", "leg curl prono")
        ),
        CatalogExercise(
            id = "leg_curl_seduto",
            name = "Leg Curl seduto",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("seated leg curl")
        ),
        CatalogExercise(
            id = "leg_curl_piedi",
            name = "Leg Curl in piedi",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.MACCHINE,
            isUnilateral = true,
            aliases = listOf("standing leg curl", "leg curl singolo")
        ),
        // Corpo libero (2)
        CatalogExercise(
            id = "nordic_hamstring_curl",
            name = "Nordic Hamstring Curl",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("nordic curl", "nordic")
        ),
        CatalogExercise(
            id = "hyperextension_femorali",
            name = "Hyperextension 45° (focus femorali)",
            muscleGroup = MuscleGroup.GAMBE,
            subGroup = MuscleSubGroup.FEMORALI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("iperestensioni", "back extension", "hyperextension")
        ),

        // ============================================================
        // GLUTEI (14)
        // ============================================================
        // Bilanciere (3)
        CatalogExercise(
            id = "hip_thrust",
            name = "Hip Thrust bilanciere",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("hip thrust", "barbell hip thrust")
        ),
        CatalogExercise(
            id = "hip_thrust_multipower",
            name = "Hip Thrust Multipower",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("hip thrust smith machine", "smith hip thrust")
        ),
        CatalogExercise(
            id = "ponte_glutei_bilanciere",
            name = "Ponte glutei bilanciere (Glute Bridge)",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("glute bridge bilanciere", "barbell glute bridge")
        ),
        // Manubri (1)
        CatalogExercise(
            id = "hip_thrust_manubrio",
            name = "Hip Thrust manubrio",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("dumbbell hip thrust")
        ),
        // Macchine (4)
        CatalogExercise(
            id = "hip_thrust_machine",
            name = "Hip Thrust Machine",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("glute drive", "hip thrust macchina")
        ),
        CatalogExercise(
            id = "abductor_machine",
            name = "Abductor Machine",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("abduttori", "hip abduction machine", "abductor")
        ),
        CatalogExercise(
            id = "adductor_machine",
            name = "Adductor Machine",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("adduttori", "hip adduction machine", "adductor")
        ),
        CatalogExercise(
            id = "glute_kickback_machine",
            name = "Glute Kickback Machine",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.MACCHINE,
            isUnilateral = true,
            aliases = listOf("slanci glutei macchina", "glute machine", "kickback macchina")
        ),
        // Cavi (2)
        CatalogExercise(
            id = "slanci_glutei_cavi",
            name = "Slanci glutei ai cavi (Cable Kickback)",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.CAVI,
            isUnilateral = true,
            aliases = listOf("cable kickback", "glute kickback cavi", "slanci dietro cavi")
        ),
        CatalogExercise(
            id = "abduzione_anca_cavi",
            name = "Abduzione anca ai cavi",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.CAVI,
            isUnilateral = true,
            aliases = listOf("cable hip abduction", "slanci laterali cavi")
        ),
        // Corpo libero (4)
        CatalogExercise(
            id = "ponte_glutei_terra",
            name = "Ponte glutei a terra",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("glute bridge", "ponte glutei")
        ),
        CatalogExercise(
            id = "ponte_glutei_singolo",
            name = "Ponte glutei gamba singola",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isBodyweight = true,
            aliases = listOf("single leg glute bridge", "ponte glutei monopodalico")
        ),
        CatalogExercise(
            id = "slanci_glutei_terra",
            name = "Slanci glutei a terra (Donkey Kick)",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isBodyweight = true,
            aliases = listOf("donkey kick", "slanci quadrupedi")
        ),
        CatalogExercise(
            id = "clamshell",
            name = "Abduzione anca laterale / Clamshell",
            muscleGroup = MuscleGroup.GLUTEI,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isBodyweight = true,
            aliases = listOf("clamshell", "conchiglia", "side lying hip abduction")
        ),

        // ============================================================
        // POLPACCI (8)
        // ============================================================
        // Bilanciere (2)
        CatalogExercise(
            id = "calf_raise_multipower",
            name = "Calf Raise Multipower",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.BILANCIERE,
            aliases = listOf("calf raise smith machine", "polpacci multipower", "smith calf raise")
        ),
        CatalogExercise(
            id = "calf_raise_singolo_multipower",
            name = "Calf Raise singolo Multipower",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.BILANCIERE,
            isUnilateral = true,
            aliases = listOf("single leg calf raise multipower", "polpacci singolo multipower", "smith single calf")
        ),
        // Manubri (3)
        CatalogExercise(
            id = "calf_raise_rialzo_manubri",
            name = "Calf Raise su rialzo manubri",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("calf raise manubri", "polpacci su scalino", "standing dumbbell calf raise")
        ),
        CatalogExercise(
            id = "calf_raise_rialzo",
            name = "Calf Raise singolo su rialzo manubrio",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.MANUBRI,
            isUnilateral = true,
            aliases = listOf("calf raise su rialzo", "calf raise", "polpacci su scalino singolo", "single leg calf raise", "polpacci")
        ),
        CatalogExercise(
            id = "calf_raise_seduto_manubri",
            name = "Calf Raise seduto manubri",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.MANUBRI,
            aliases = listOf("seated dumbbell calf raise", "polpacci seduto manubri")
        ),
        // Macchine (3)
        CatalogExercise(
            id = "standing_calf_raise",
            name = "Standing Calf Raise (macchina)",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("calf machine", "polpacci in piedi macchina", "standing calf")
        ),
        CatalogExercise(
            id = "seated_calf_raise",
            name = "Seated Calf Raise (macchina)",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("polpacci seduto macchina", "seated calf")
        ),
        CatalogExercise(
            id = "calf_raise_leg_press",
            name = "Calf Raise alla Leg Press",
            muscleGroup = MuscleGroup.POLPACCI,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("calf pressa", "leg press calf raise", "polpacci pressa")
        ),

        // ============================================================
        // ADDOME (12)
        // ============================================================
        // Macchine (1)
        CatalogExercise(
            id = "crunch_machine",
            name = "Crunch Machine (macchina addominali)",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.MACCHINE,
            aliases = listOf("ab crunch machine", "addominali macchina")
        ),
        // Cavi (2)
        CatalogExercise(
            id = "crunch_cavi",
            name = "Crunch ai cavi (in ginocchio)",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CAVI,
            aliases = listOf("cable crunch", "crunch corda", "kneeling cable crunch")
        ),
        CatalogExercise(
            id = "pallof_press_cavi",
            name = "Pallof Press ai cavi",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CAVI,
            isUnilateral = true,
            aliases = listOf("pallof press", "anti rotazione cavi")
        ),
        // Corpo libero (9)
        CatalogExercise(
            id = "plank",
            name = "Plank isometrico",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isTimed = true,
            isBodyweight = true,
            aliases = listOf("plank", "plank frontale")
        ),
        CatalogExercise(
            id = "side_plank",
            name = "Side Plank",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isUnilateral = true,
            isTimed = true,
            isBodyweight = true,
            aliases = listOf("plank laterale", "side plank isometrico")
        ),
        CatalogExercise(
            id = "dead_bug",
            name = "Dead Bug",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("deadbug")
        ),
        CatalogExercise(
            id = "crunch_terra",
            name = "Crunch a terra",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("crunch", "addominali a terra")
        ),
        CatalogExercise(
            id = "reverse_crunch",
            name = "Reverse Crunch",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("crunch inverso")
        ),
        CatalogExercise(
            id = "leg_raise_terra",
            name = "Leg Raise a terra",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("alzata gambe a terra", "lying leg raise")
        ),
        CatalogExercise(
            id = "hanging_leg_raise",
            name = "Leg Raise alla sbarra (Hanging)",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("hanging leg raise", "alzata gambe sbarra", "knee raise sbarra")
        ),
        CatalogExercise(
            id = "bicycle_crunch",
            name = "Bicycle Crunch",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("crunch bicicletta", "bicicletta")
        ),
        CatalogExercise(
            id = "russian_twist",
            name = "Russian Twist",
            muscleGroup = MuscleGroup.ADDOME,
            equipment = EquipmentType.CORPO_LIBERO,
            isBodyweight = true,
            aliases = listOf("twist russo", "torsioni busto")
        )
    )
}
