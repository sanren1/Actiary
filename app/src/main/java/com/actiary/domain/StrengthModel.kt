package com.actiary.domain

import java.math.RoundingMode
import java.util.Locale
import kotlin.math.roundToInt

enum class BodyRegion(val key: String) {
    CHEST("chest"),
    BACK("back"),
    SHOULDERS("shoulders"),
    ARMS("arms"),
    LEGS("legs"),
    ABS("abs"),
}

enum class MuscleGroup(
    val key: String,
    val bit: Int,
    val region: BodyRegion,
    val onFront: Boolean,
    val onBack: Boolean,
) {
    UPPER_CHEST("upper_chest", 14, BodyRegion.CHEST, onFront = true, onBack = false),
    MID_CHEST("mid_chest", 0, BodyRegion.CHEST, onFront = true, onBack = false),
    LOWER_CHEST("lower_chest", 15, BodyRegion.CHEST, onFront = true, onBack = false),
    UPPER_TRAPS("upper_traps", 1, BodyRegion.BACK, onFront = false, onBack = true),
    MID_BACK("mid_back", 18, BodyRegion.BACK, onFront = false, onBack = true),
    LATS("lats", 2, BodyRegion.BACK, onFront = false, onBack = true),
    LOWER_BACK("lower_back", 3, BodyRegion.BACK, onFront = false, onBack = true),
    FRONT_DELTS("front_delts", 4, BodyRegion.SHOULDERS, onFront = true, onBack = false),
    SIDE_DELTS("side_delts", 19, BodyRegion.SHOULDERS, onFront = true, onBack = false),
    REAR_DELTS("rear_delts", 5, BodyRegion.SHOULDERS, onFront = false, onBack = true),
    BICEPS("biceps", 6, BodyRegion.ARMS, onFront = true, onBack = false),
    TRICEPS("triceps", 7, BodyRegion.ARMS, onFront = false, onBack = true),
    FOREARMS("forearms", 8, BodyRegion.ARMS, onFront = true, onBack = true),
    UPPER_ABS("upper_abs", 9, BodyRegion.ABS, onFront = true, onBack = false),
    LOWER_ABS("lower_abs", 16, BodyRegion.ABS, onFront = true, onBack = false),
    OBLIQUES("obliques", 17, BodyRegion.ABS, onFront = true, onBack = false),
    QUADS("quads", 10, BodyRegion.LEGS, onFront = true, onBack = false),
    HAMSTRINGS("hamstrings", 11, BodyRegion.LEGS, onFront = false, onBack = true),
    GLUTES("glutes", 12, BodyRegion.LEGS, onFront = false, onBack = true),
    CALVES("calves", 13, BodyRegion.LEGS, onFront = true, onBack = true),
}

const val ALL_MUSCLE_MASK: Int = (1 shl 20) - 1

/** Legacy bits (pre-subdivision): 0 chest, 1 traps/upper back, 4 front+side delts, 9 abs. */
private val LEGACY_SPLIT = mapOf(
    0 to ((1 shl 14) or (1 shl 15)),
    1 to (1 shl 18),
    4 to (1 shl 19),
    9 to ((1 shl 16) or (1 shl 17)),
)

/** Expands a legacy mask so each old coarse muscle also covers its new sub-muscles. */
fun expandLegacyMask(mask: Int): Int {
    var result = mask
    for ((bit, extra) in LEGACY_SPLIT) {
        if ((mask and (1 shl bit)) != 0) result = result or extra
    }
    return result
}

/** Expands both legacy masks; secondary drops bits already in primary. */
fun expandLegacyMasks(primary: Int, secondary: Int): Pair<Int, Int> {
    val p = expandLegacyMask(primary)
    return p to (expandLegacyMask(secondary) and p.inv())
}

fun muscleMaskOf(vararg groups: MuscleGroup): Int {
    var mask = 0
    for (group in groups) {
        mask = mask or (1 shl group.bit)
    }
    return mask
}

fun musclesFromMask(mask: Int): Set<MuscleGroup> {
    if (mask == 0) return emptySet()
    val result = LinkedHashSet<MuscleGroup>()
    for (group in MuscleGroup.entries) {
        if ((mask and (1 shl group.bit)) != 0) {
            result += group
        }
    }
    return result
}

enum class MuscleActivation {
    NONE,
    SECONDARY,
    PRIMARY,
}

/**
 * Aggregates primary and secondary muscle masks across a day's strength items.
 * Primary activation overrides secondary activation for the same muscle; uninvolved muscles are omitted.
 */
fun computeDayMuscleHighlights(items: List<Pair<Int, Int>>): Map<MuscleGroup, MuscleActivation> {
    if (items.isEmpty()) return emptyMap()
    var primaryAll = 0
    var secondaryAll = 0
    for ((primaryMask, secondaryMask) in items) {
        primaryAll = primaryAll or primaryMask
        secondaryAll = secondaryAll or secondaryMask
    }
    val highlights = LinkedHashMap<MuscleGroup, MuscleActivation>()
    for (muscle in MuscleGroup.entries) {
        val bitMask = 1 shl muscle.bit
        when {
            (primaryAll and bitMask) != 0 -> highlights[muscle] = MuscleActivation.PRIMARY
            (secondaryAll and bitMask) != 0 -> highlights[muscle] = MuscleActivation.SECONDARY
        }
    }
    return highlights
}

/**
 * Recommends the next workout plan in a cyclic list after [lastUsedPlanId].
 * Returns the first plan when [lastUsedPlanId] is null or missing from [orderedPlanIds],
 * or null when [orderedPlanIds] is empty.
 */
fun recommendNextPlanId(orderedPlanIds: List<Long>, lastUsedPlanId: Long?): Long? {
    if (orderedPlanIds.isEmpty()) return null
    if (lastUsedPlanId == null) return orderedPlanIds.first()
    val lastIndex = orderedPlanIds.indexOf(lastUsedPlanId)
    if (lastIndex < 0) return orderedPlanIds.first()
    return orderedPlanIds[(lastIndex + 1) % orderedPlanIds.size]
}

private val MIN_WEIGHT_KG = 0.5.toBigDecimal()
private val MAX_WEIGHT_KG = 500.0.toBigDecimal()

fun parseWeightKg(raw: String): Float? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val decimal = trimmed.toBigDecimalOrNull() ?: return null
    if (decimal < MIN_WEIGHT_KG || decimal > MAX_WEIGHT_KG) return null
    val rounded = decimal.setScale(1, RoundingMode.HALF_UP)
    if (rounded < MIN_WEIGHT_KG || rounded > MAX_WEIGHT_KG) return null
    return rounded.toFloat()
}

fun formatWeightKg(kg: Float): String {
    val tenths = (kg * 10f).roundToInt()
    return if (tenths % 10 == 0) {
        (tenths / 10).toString()
    } else {
        String.format(Locale.US, "%.1f", tenths / 10.0)
    }
}

data class BuiltinExerciseSeed(
    val builtinKey: String,
    val nameZh: String,
    val nameEn: String,
    val region: BodyRegion,
    val primaryMuscleMask: Int,
    val secondaryMuscleMask: Int,
    val defaultSets: Int = 4,
    val defaultReps: Int = 10,
    val isTimed: Boolean = false,
)

data class BuiltinPlanItemSeed(
    val exerciseKey: String,
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultWeightKg: Float? = null,
)

data class BuiltinPlanSeed(
    val builtinKey: String,
    val items: List<BuiltinPlanItemSeed>,
)

object BuiltinStrengthCatalog {
    val exercises: List<BuiltinExerciseSeed> = listOf(
        // Chest (18)
        BuiltinExerciseSeed(
            builtinKey = "barbell_bench_press",
            nameZh = "杠铃平板卧推",
            nameEn = "Barbell Bench Press",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "incline_barbell_bench_press",
            nameZh = "上斜杠铃卧推",
            nameEn = "Incline Barbell Bench Press",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "decline_barbell_bench_press",
            nameZh = "下斜杠铃卧推",
            nameEn = "Decline Barbell Bench Press",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_bench_press",
            nameZh = "哑铃平板卧推",
            nameEn = "Dumbbell Bench Press",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "incline_dumbbell_press",
            nameZh = "上斜哑铃卧推",
            nameEn = "Incline Dumbbell Press",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_fly",
            nameZh = "哑铃飞鸟",
            nameEn = "Dumbbell Fly",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "incline_dumbbell_fly",
            nameZh = "上斜哑铃飞鸟",
            nameEn = "Incline Dumbbell Fly",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "cable_crossover",
            nameZh = "龙门架绳索夹胸",
            nameEn = "Cable Crossover",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "pec_deck_fly",
            nameZh = "蝴蝶机夹胸",
            nameEn = "Pec Deck Fly",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "machine_chest_press",
            nameZh = "坐姿推胸机",
            nameEn = "Machine Chest Press",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "push_up",
            nameZh = "俯卧撑",
            nameEn = "Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "chest_dip",
            nameZh = "双杠臂屈伸",
            nameEn = "Chest Dip",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_CHEST, MuscleGroup.TRICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "wide_push_up",
            nameZh = "宽距俯卧撑",
            nameEn = "Wide Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 10,
        ),
        BuiltinExerciseSeed(
            builtinKey = "incline_push_up",
            nameZh = "上斜俯卧撑",
            nameEn = "Incline Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "decline_push_up",
            nameZh = "下斜俯卧撑",
            nameEn = "Decline Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 10,
        ),
        BuiltinExerciseSeed(
            builtinKey = "knee_push_up",
            nameZh = "跪姿俯卧撑",
            nameEn = "Knee Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "archer_push_up",
            nameZh = "射手俯卧撑",
            nameEn = "Archer Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "clap_push_up",
            nameZh = "击掌俯卧撑",
            nameEn = "Clap Push-Up",
            region = BodyRegion.CHEST,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 8,
        ),

        // Back (21)
        BuiltinExerciseSeed(
            builtinKey = "pull_up",
            nameZh = "引体向上",
            nameEn = "Pull-Up",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.BICEPS, MuscleGroup.UPPER_TRAPS),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "chin_up",
            nameZh = "反手引体向上",
            nameEn = "Chin-Up",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LATS, MuscleGroup.BICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.UPPER_TRAPS),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "lat_pulldown",
            nameZh = "高位下拉",
            nameEn = "Lat Pulldown",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.BICEPS, MuscleGroup.UPPER_TRAPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "close_grip_lat_pulldown",
            nameZh = "窄距高位下拉",
            nameEn = "Close-Grip Lat Pulldown",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.BICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "straight_arm_pulldown",
            nameZh = "直臂下压",
            nameEn = "Straight-Arm Pulldown",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "barbell_row",
            nameZh = "杠铃俯身划船",
            nameEn = "Barbell Bent-Over Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS, MuscleGroup.LOWER_BACK),
        ),
        BuiltinExerciseSeed(
            builtinKey = "pendlay_row",
            nameZh = "潘德雷划船",
            nameEn = "Pendlay Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "one_arm_dumbbell_row",
            nameZh = "单臂哑铃划船",
            nameEn = "One-Arm Dumbbell Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "seated_cable_row",
            nameZh = "坐姿绳索划船",
            nameEn = "Seated Cable Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "t_bar_row",
            nameZh = "T杆划船",
            nameEn = "T-Bar Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "chest_supported_row",
            nameZh = "俯卧支撑划船",
            nameEn = "Chest-Supported Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LATS, MuscleGroup.REAR_DELTS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "barbell_shrug",
            nameZh = "杠铃耸肩",
            nameEn = "Barbell Shrug",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_TRAPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_shrug",
            nameZh = "哑铃耸肩",
            nameEn = "Dumbbell Shrug",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_TRAPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "back_extension",
            nameZh = "山羊挺身",
            nameEn = "Back Extension",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "barbell_deadlift",
            nameZh = "传统硬拉",
            nameEn = "Conventional Deadlift",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS, MuscleGroup.UPPER_TRAPS, MuscleGroup.MID_BACK),
            defaultReps = 6,
        ),
        BuiltinExerciseSeed(
            builtinKey = "towel_doorway_row",
            nameZh = "毛巾门框/桌腿划船",
            nameEn = "Towel Doorway Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
            defaultSets = 4,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "prone_towel_lat_pulldown",
            nameZh = "毛巾俯卧下拉",
            nameEn = "Prone Towel Lat Pulldown",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.REAR_DELTS),
            defaultSets = 4,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "prone_ytw_raise",
            nameZh = "贴地 Y-T-W 伸展",
            nameEn = "Prone Y-T-W Raise",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.REAR_DELTS, MuscleGroup.LOWER_BACK, MuscleGroup.UPPER_TRAPS),
            defaultSets = 3,
            defaultReps = 10,
        ),
        BuiltinExerciseSeed(
            builtinKey = "inverted_row",
            nameZh = "澳式引体向上",
            nameEn = "Inverted Row",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS),
            defaultSets = 4,
            defaultReps = 10,
        ),
        BuiltinExerciseSeed(
            builtinKey = "superman_extension",
            nameZh = "超人式背伸展",
            nameEn = "Superman Extension",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "scapular_pull_up",
            nameZh = "肩胛引体向上",
            nameEn = "Scapular Pull-Up",
            region = BodyRegion.BACK,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_BACK, MuscleGroup.LATS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            defaultSets = 3,
            defaultReps = 12,
        ),

        // Shoulders (16)
        BuiltinExerciseSeed(
            builtinKey = "overhead_barbell_press",
            nameZh = "站姿杠铃推举",
            nameEn = "Overhead Barbell Press",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "seated_barbell_shoulder_press",
            nameZh = "坐姿杠铃推举",
            nameEn = "Seated Barbell Shoulder Press",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_shoulder_press",
            nameZh = "坐姿哑铃推举",
            nameEn = "Dumbbell Shoulder Press",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "arnold_press",
            nameZh = "阿诺德推举",
            nameEn = "Arnold Press",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "machine_shoulder_press",
            nameZh = "器械推肩",
            nameEn = "Machine Shoulder Press",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_lateral_raise",
            nameZh = "哑铃侧平举",
            nameEn = "Dumbbell Lateral Raise",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "cable_lateral_raise",
            nameZh = "绳索侧平举",
            nameEn = "Cable Lateral Raise",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_front_raise",
            nameZh = "哑铃前平举",
            nameEn = "Dumbbell Front Raise",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "upright_row",
            nameZh = "杠铃直立划船",
            nameEn = "Upright Row",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.UPPER_TRAPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS, MuscleGroup.BICEPS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "reverse_pec_deck",
            nameZh = "反向蝴蝶机飞鸟",
            nameEn = "Reverse Pec Deck Fly",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.REAR_DELTS, MuscleGroup.MID_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_TRAPS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "bent_over_rear_delt_raise",
            nameZh = "俯身哑铃反向飞鸟",
            nameEn = "Bent-Over Rear Delt Raise",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.REAR_DELTS, MuscleGroup.MID_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_TRAPS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "cable_face_pull",
            nameZh = "绳索面拉",
            nameEn = "Cable Face Pull",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.REAR_DELTS, MuscleGroup.MID_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_TRAPS),
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "pike_push_up",
            nameZh = "派克俯卧撑（折刀）",
            nameEn = "Pike Push-Up",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "wall_handstand_push_up",
            nameZh = "靠墙倒立撑",
            nameEn = "Wall Handstand Push-Up",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS),
            defaultSets = 3,
            defaultReps = 6,
        ),
        BuiltinExerciseSeed(
            builtinKey = "wall_angel",
            nameZh = "靠墙天使",
            nameEn = "Wall Angel",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.REAR_DELTS, MuscleGroup.MID_BACK),
            secondaryMuscleMask = 0,
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "prone_reverse_fly",
            nameZh = "俯卧徒手反向飞鸟",
            nameEn = "Prone Bodyweight Reverse Fly",
            region = BodyRegion.SHOULDERS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.REAR_DELTS, MuscleGroup.MID_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_TRAPS),
            defaultSets = 3,
            defaultReps = 15,
        ),

        // Arms (20)
        BuiltinExerciseSeed(
            builtinKey = "barbell_bicep_curl",
            nameZh = "杠铃弯举",
            nameEn = "Barbell Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "ez_bar_curl",
            nameZh = "曲杆弯举",
            nameEn = "EZ-Bar Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_bicep_curl",
            nameZh = "哑铃交替弯举",
            nameEn = "Dumbbell Bicep Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "hammer_curl",
            nameZh = "哑铃锤式弯举",
            nameEn = "Hammer Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
            secondaryMuscleMask = 0,
        ),
        BuiltinExerciseSeed(
            builtinKey = "incline_dumbbell_curl",
            nameZh = "上斜哑铃弯举",
            nameEn = "Incline Dumbbell Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = 0,
        ),
        BuiltinExerciseSeed(
            builtinKey = "preacher_curl",
            nameZh = "牧师凳弯举",
            nameEn = "Preacher Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = 0,
        ),
        BuiltinExerciseSeed(
            builtinKey = "cable_bicep_curl",
            nameZh = "绳索弯举",
            nameEn = "Cable Bicep Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "concentration_curl",
            nameZh = "集中弯举",
            nameEn = "Concentration Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "triceps_rope_pushdown",
            nameZh = "绳索三头下压",
            nameEn = "Triceps Rope Pushdown",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "ez_bar_skull_crusher",
            nameZh = "仰卧曲杆臂屈伸",
            nameEn = "Skull Crusher",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = 0,
        ),
        BuiltinExerciseSeed(
            builtinKey = "overhead_dumbbell_triceps_extension",
            nameZh = "颈后哑铃臂屈伸",
            nameEn = "Overhead Dumbbell Triceps Extension",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "overhead_cable_triceps_extension",
            nameZh = "绳索过顶臂屈伸",
            nameEn = "Overhead Cable Triceps Extension",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "close_grip_bench_press",
            nameZh = "窄距杠铃卧推",
            nameEn = "Close-Grip Bench Press",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "bench_dip",
            nameZh = "凳上臂屈伸",
            nameEn = "Bench Dip",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FRONT_DELTS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "barbell_wrist_curl",
            nameZh = "杠铃腕弯举",
            nameEn = "Barbell Wrist Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            secondaryMuscleMask = 0,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "reverse_barbell_curl",
            nameZh = "杠铃反握弯举",
            nameEn = "Reverse Barbell Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "diamond_push_up",
            nameZh = "钻石俯卧撑（窄距）",
            nameEn = "Diamond Push-Up",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS),
            defaultSets = 3,
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "towel_self_resistance_curl",
            nameZh = "毛巾自身对抗弯举",
            nameEn = "Towel Self-Resistance Curl",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.BICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "bodyweight_triceps_extension",
            nameZh = "徒手三头臂屈伸",
            nameEn = "Bodyweight Triceps Extension",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.TRICEPS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "dead_hang",
            nameZh = "单杠静力悬垂",
            nameEn = "Dead Hang",
            region = BodyRegion.ARMS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.FOREARMS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LATS, MuscleGroup.UPPER_TRAPS),
            defaultSets = 3,
            defaultReps = 30,
            isTimed = true,
        ),

        // Legs (26)
        BuiltinExerciseSeed(
            builtinKey = "barbell_back_squat",
            nameZh = "杠铃深蹲",
            nameEn = "Barbell Back Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "barbell_front_squat",
            nameZh = "杠铃前蹲",
            nameEn = "Barbell Front Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES, MuscleGroup.UPPER_ABS),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "goblet_squat",
            nameZh = "高脚杯深蹲",
            nameEn = "Goblet Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "hack_squat",
            nameZh = "哈克深蹲",
            nameEn = "Hack Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
        ),
        BuiltinExerciseSeed(
            builtinKey = "leg_press",
            nameZh = "倒蹬腿举",
            nameEn = "Leg Press",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "bulgarian_split_squat",
            nameZh = "保加利亚分腿蹲",
            nameEn = "Bulgarian Split Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "dumbbell_lunge",
            nameZh = "哑铃箭步蹲",
            nameEn = "Dumbbell Lunge",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "leg_extension",
            nameZh = "坐姿腿屈伸",
            nameEn = "Leg Extension",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "romanian_deadlift",
            nameZh = "罗马尼亚硬拉",
            nameEn = "Romanian Deadlift",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            defaultReps = 8,
        ),
        BuiltinExerciseSeed(
            builtinKey = "stiff_leg_deadlift",
            nameZh = "直腿硬拉",
            nameEn = "Stiff-Leg Deadlift",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES, MuscleGroup.LOWER_BACK),
        ),
        BuiltinExerciseSeed(
            builtinKey = "lying_leg_curl",
            nameZh = "俯卧腿弯举",
            nameEn = "Lying Leg Curl",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "seated_leg_curl",
            nameZh = "坐姿腿弯举",
            nameEn = "Seated Leg Curl",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "barbell_hip_thrust",
            nameZh = "杠铃臀推",
            nameEn = "Barbell Hip Thrust",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
        ),
        BuiltinExerciseSeed(
            builtinKey = "cable_glute_kickback",
            nameZh = "绳索后踢腿",
            nameEn = "Cable Glute Kickback",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            secondaryMuscleMask = 0,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "hip_abduction",
            nameZh = "坐姿髋外展",
            nameEn = "Hip Abduction Machine",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            secondaryMuscleMask = 0,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "standing_calf_raise",
            nameZh = "站姿提踵",
            nameEn = "Standing Calf Raise",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.CALVES),
            secondaryMuscleMask = 0,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "seated_calf_raise",
            nameZh = "坐姿提踵",
            nameEn = "Seated Calf Raise",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.CALVES),
            secondaryMuscleMask = 0,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "bodyweight_squat",
            nameZh = "徒手深蹲",
            nameEn = "Bodyweight Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            defaultSets = 4,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "pause_bodyweight_squat",
            nameZh = "底部停顿深蹲",
            nameEn = "Pause Bodyweight Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            defaultSets = 4,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "alternating_reverse_lunge",
            nameZh = "交替后撤箭步蹲",
            nameEn = "Alternating Reverse Lunge",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "single_leg_glute_bridge",
            nameZh = "单腿臀桥",
            nameEn = "Single-Leg Glute Bridge",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS, MuscleGroup.LOWER_BACK),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "single_leg_calf_raise",
            nameZh = "单腿站姿提踵",
            nameEn = "Single-Leg Calf Raise",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.CALVES),
            secondaryMuscleMask = 0,
            defaultSets = 3,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "glute_bridge",
            nameZh = "双腿臀桥",
            nameEn = "Glute Bridge",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS, MuscleGroup.LOWER_BACK),
            defaultSets = 3,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "jump_squat",
            nameZh = "深蹲跳",
            nameEn = "Jump Squat",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.CALVES),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "wall_sit",
            nameZh = "靠墙静蹲",
            nameEn = "Wall Sit",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            defaultSets = 3,
            defaultReps = 45,
            isTimed = true,
        ),
        BuiltinExerciseSeed(
            builtinKey = "side_lunge",
            nameZh = "侧弓步蹲",
            nameEn = "Side Lunge",
            region = BodyRegion.LEGS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.HAMSTRINGS),
            defaultSets = 3,
            defaultReps = 12,
        ),

        // Abs (17)
        BuiltinExerciseSeed(
            builtinKey = "crunch",
            nameZh = "卷腹",
            nameEn = "Crunch",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            secondaryMuscleMask = 0,
            defaultSets = 3,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "cable_crunch",
            nameZh = "跪姿绳索卷腹",
            nameEn = "Cable Crunch",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            secondaryMuscleMask = 0,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "hanging_leg_raise",
            nameZh = "悬垂举腿",
            nameEn = "Hanging Leg Raise",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.FOREARMS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "captains_chair_leg_raise",
            nameZh = "罗马椅举腿",
            nameEn = "Captain's Chair Leg Raise",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "decline_sit_up",
            nameZh = "下斜仰卧起坐",
            nameEn = "Decline Sit-Up",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            secondaryMuscleMask = 0,
            defaultSets = 3,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "russian_twist",
            nameZh = "俄罗斯转体",
            nameEn = "Russian Twist",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.OBLIQUES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            defaultSets = 3,
            defaultReps = 20,
        ),
        BuiltinExerciseSeed(
            builtinKey = "ab_wheel_rollout",
            nameZh = "健腹轮滚动",
            nameEn = "Ab Wheel Rollout",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            defaultSets = 3,
            defaultReps = 10,
        ),
        BuiltinExerciseSeed(
            builtinKey = "plank",
            nameZh = "平板支撑",
            nameEn = "Plank",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.OBLIQUES, MuscleGroup.LOWER_BACK),
            defaultSets = 3,
            defaultReps = 1,
            isTimed = true,
        ),
        BuiltinExerciseSeed(
            builtinKey = "dead_bug",
            nameZh = "死虫式",
            nameEn = "Dead Bug",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            defaultSets = 2,
            defaultReps = 16,
        ),
        BuiltinExerciseSeed(
            builtinKey = "bird_dog",
            nameZh = "鸟狗式",
            nameEn = "Bird Dog",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_BACK),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.GLUTES),
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "side_plank",
            nameZh = "侧平板支撑",
            nameEn = "Side Plank",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.OBLIQUES),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_BACK),
            defaultSets = 3,
            defaultReps = 30,
            isTimed = true,
        ),
        BuiltinExerciseSeed(
            builtinKey = "mountain_climber",
            nameZh = "登山跑",
            nameEn = "Mountain Climber",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.FRONT_DELTS),
            defaultSets = 3,
            defaultReps = 20,
        ),
        BuiltinExerciseSeed(
            builtinKey = "bicycle_crunch",
            nameZh = "空中蹬车",
            nameEn = "Bicycle Crunch",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.OBLIQUES),
            secondaryMuscleMask = 0,
            defaultSets = 3,
            defaultReps = 20,
        ),
        BuiltinExerciseSeed(
            builtinKey = "lying_leg_raise",
            nameZh = "仰卧举腿",
            nameEn = "Lying Leg Raise",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS),
            defaultSets = 3,
            defaultReps = 15,
        ),
        BuiltinExerciseSeed(
            builtinKey = "v_up",
            nameZh = "V 字两头起",
            nameEn = "V-Up",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = 0,
            defaultSets = 3,
            defaultReps = 12,
        ),
        BuiltinExerciseSeed(
            builtinKey = "hollow_body_hold",
            nameZh = "空心支撑",
            nameEn = "Hollow Body Hold",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.UPPER_ABS, MuscleGroup.LOWER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.LOWER_BACK),
            defaultSets = 3,
            defaultReps = 30,
            isTimed = true,
        ),
        BuiltinExerciseSeed(
            builtinKey = "burpee",
            nameZh = "波比跳",
            nameEn = "Burpee",
            region = BodyRegion.ABS,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.UPPER_ABS),
            secondaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FRONT_DELTS),
            defaultSets = 3,
            defaultReps = 10,
        ),
    )

    val plans: List<BuiltinPlanSeed> = listOf(
        BuiltinPlanSeed(
            builtinKey = "push",
            items = listOf(
                BuiltinPlanItemSeed("barbell_bench_press", defaultSets = 4, defaultReps = 10),
                BuiltinPlanItemSeed("incline_dumbbell_press", defaultSets = 4, defaultReps = 10),
                BuiltinPlanItemSeed("dumbbell_shoulder_press", defaultSets = 4, defaultReps = 10),
                BuiltinPlanItemSeed("dumbbell_lateral_raise", defaultSets = 3, defaultReps = 12),
                BuiltinPlanItemSeed("triceps_rope_pushdown", defaultSets = 3, defaultReps = 12),
            ),
        ),
        BuiltinPlanSeed(
            builtinKey = "pull",
            items = listOf(
                BuiltinPlanItemSeed("lat_pulldown", defaultSets = 4, defaultReps = 10),
                BuiltinPlanItemSeed("barbell_row", defaultSets = 4, defaultReps = 10),
                BuiltinPlanItemSeed("seated_cable_row", defaultSets = 3, defaultReps = 12),
                BuiltinPlanItemSeed("cable_face_pull", defaultSets = 3, defaultReps = 15),
                BuiltinPlanItemSeed("dumbbell_bicep_curl", defaultSets = 3, defaultReps = 12),
            ),
        ),
        BuiltinPlanSeed(
            builtinKey = "legs",
            items = listOf(
                BuiltinPlanItemSeed("barbell_back_squat", defaultSets = 4, defaultReps = 8),
                BuiltinPlanItemSeed("romanian_deadlift", defaultSets = 4, defaultReps = 8),
                BuiltinPlanItemSeed("leg_press", defaultSets = 3, defaultReps = 10),
                BuiltinPlanItemSeed("standing_calf_raise", defaultSets = 4, defaultReps = 15),
                BuiltinPlanItemSeed("crunch", defaultSets = 3, defaultReps = 15),
            ),
        ),
    )
}
