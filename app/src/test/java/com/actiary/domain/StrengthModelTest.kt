package com.actiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthModelTest {

    @Test
    fun builtinCatalogCoversAll14MusclesAndUniqueKeys() {
        val exercises = BuiltinStrengthCatalog.exercises
        assertTrue("Expected at least 118 built-in exercises, got ${exercises.size}", exercises.size >= 118)

        val expectedBodyweightKeys = listOf(
            "wide_push_up", "incline_push_up", "decline_push_up", "knee_push_up", "archer_push_up", "clap_push_up",
            "towel_doorway_row", "prone_towel_lat_pulldown", "prone_ytw_raise", "inverted_row", "superman_extension", "scapular_pull_up",
            "pike_push_up", "wall_handstand_push_up", "wall_angel", "prone_reverse_fly",
            "diamond_push_up", "towel_self_resistance_curl", "bodyweight_triceps_extension", "dead_hang",
            "bodyweight_squat", "pause_bodyweight_squat", "alternating_reverse_lunge", "single_leg_glute_bridge",
            "single_leg_calf_raise", "glute_bridge", "jump_squat", "wall_sit", "side_lunge",
            "dead_bug", "bird_dog", "side_plank", "mountain_climber", "bicycle_crunch",
            "lying_leg_raise", "v_up", "hollow_body_hold", "burpee",
        )
        val keys = exercises.map { it.builtinKey }
        assertEquals("Builtin exercise keys must be unique", keys.size, keys.toSet().size)
        val keySet = keys.toSet()
        for (expectedKey in expectedBodyweightKeys) {
            assertTrue("Missing expected bodyweight exercise key: $expectedKey", expectedKey in keySet)
        }

        val coveredPrimaryMuscles = mutableSetOf<MuscleGroup>()
        val coveredRegions = mutableSetOf<BodyRegion>()

        for (exercise in exercises) {
            assertTrue("builtinKey must not be blank", exercise.builtinKey.isNotBlank())
            assertTrue("nameZh must not be blank for ${exercise.builtinKey}", exercise.nameZh.isNotBlank())
            assertTrue("nameEn must not be blank for ${exercise.builtinKey}", exercise.nameEn.isNotBlank())
            assertTrue("primaryMuscleMask must be non-zero for ${exercise.builtinKey}", exercise.primaryMuscleMask != 0)
            assertEquals(
                "primary and secondary masks must not overlap for ${exercise.builtinKey}",
                0,
                exercise.primaryMuscleMask and exercise.secondaryMuscleMask,
            )
            assertEquals(
                "primaryMuscleMask out of bounds for ${exercise.builtinKey}",
                exercise.primaryMuscleMask,
                exercise.primaryMuscleMask and ALL_MUSCLE_MASK,
            )
            assertEquals(
                "secondaryMuscleMask out of bounds for ${exercise.builtinKey}",
                exercise.secondaryMuscleMask,
                exercise.secondaryMuscleMask and ALL_MUSCLE_MASK,
            )
            assertTrue("defaultSets must be positive for ${exercise.builtinKey}", exercise.defaultSets > 0)
            assertTrue("defaultReps must be positive for ${exercise.builtinKey}", exercise.defaultReps > 0)

            val primaryMuscles = musclesFromMask(exercise.primaryMuscleMask)
            val secondaryMuscles = musclesFromMask(exercise.secondaryMuscleMask)
            assertTrue(
                "primary muscle count must be 1..2 for ${exercise.builtinKey}, got ${primaryMuscles.size}",
                primaryMuscles.size in 1..2,
            )
            assertTrue(
                "secondary muscle count must be 0..4 for ${exercise.builtinKey}, got ${secondaryMuscles.size}",
                secondaryMuscles.size in 0..4,
            )

            coveredPrimaryMuscles += primaryMuscles
            coveredRegions += exercise.region
        }

        assertEquals(MuscleGroup.entries.toSet(), coveredPrimaryMuscles)
        assertEquals(BodyRegion.entries.toSet(), coveredRegions)

        val expectedTimedKeys = setOf("plank", "side_plank", "wall_sit", "dead_hang", "hollow_body_hold")
        assertEquals(expectedTimedKeys, exercises.filter { it.isTimed }.map { it.builtinKey }.toSet())

        val plans = BuiltinStrengthCatalog.plans
        assertEquals(listOf("push", "pull", "legs"), plans.map { it.builtinKey })
        val exerciseByKey = exercises.associateBy { it.builtinKey }
        for (plan in plans) {
            assertEquals("Plan ${plan.builtinKey} should have 5 exercises", 5, plan.items.size)
            for (item in plan.items) {
                assertTrue(
                    "Plan ${plan.builtinKey} references unknown exerciseKey '${item.exerciseKey}'",
                    item.exerciseKey in exerciseByKey,
                )
                assertTrue(item.defaultSets > 0)
                assertTrue(item.defaultReps > 0)
            }
        }
    }

    @Test
    fun highlightPrimaryOverridesSecondary() {
        assertEquals(emptyMap<MuscleGroup, MuscleActivation>(), computeDayMuscleHighlights(emptyList()))

        val benchPress = muscleMaskOf(MuscleGroup.MID_CHEST) to muscleMaskOf(MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS)
        val ohp = muscleMaskOf(MuscleGroup.FRONT_DELTS) to muscleMaskOf(MuscleGroup.TRICEPS)

        val highlights = computeDayMuscleHighlights(listOf(benchPress, ohp))

        assertEquals(
            mapOf(
                MuscleGroup.MID_CHEST to MuscleActivation.PRIMARY,
                MuscleGroup.FRONT_DELTS to MuscleActivation.PRIMARY,
                MuscleGroup.TRICEPS to MuscleActivation.SECONDARY,
            ),
            highlights,
        )
        assertFalse(MuscleGroup.BICEPS in highlights)
    }

    @Test
    fun recommendNextPlanWrapsAroundAndHandlesDeleted() {
        val ordered = listOf(1L, 2L, 3L)
        assertEquals(2L, recommendNextPlanId(ordered, 1L))
        assertEquals(3L, recommendNextPlanId(ordered, 2L))
        assertEquals(1L, recommendNextPlanId(ordered, 3L))
        assertEquals(1L, recommendNextPlanId(ordered, 99L))
        assertEquals(1L, recommendNextPlanId(ordered, null))
        assertNull(recommendNextPlanId(emptyList(), 1L))
        assertNull(recommendNextPlanId(emptyList(), null))
        assertEquals(42L, recommendNextPlanId(listOf(42L), 42L))
    }

    @Test
    fun parseAndFormatWeightKgHandlesEdgeCases() {
        val invalidInputs = listOf("", "   ", "0", "-5", "abc", "500.1", "0.4", "NaN", "Infinity")
        for (raw in invalidInputs) {
            assertNull("Expected null for '$raw'", parseWeightKg(raw))
        }

        assertEquals(0.5f, parseWeightKg("0.5"))
        assertEquals(500f, parseWeightKg("500"))
        assertEquals(60f, parseWeightKg("60"))
        assertEquals(60f, parseWeightKg(" 60.0 "))
        assertEquals(22.5f, parseWeightKg("22.5"))
        assertEquals(22.6f, parseWeightKg("22.56"))

        assertEquals("60", formatWeightKg(60f))
        assertEquals("22.5", formatWeightKg(22.5f))
        assertEquals("22.6", formatWeightKg(22.6f))
        assertEquals("0.5", formatWeightKg(0.5f))
    }

    @Test
    fun muscleMaskRoundTripAndMetadata() {
        assertEquals(20, MuscleGroup.entries.size)
        assertEquals((1 shl MuscleGroup.entries.size) - 1, ALL_MUSCLE_MASK)
        assertEquals(
            setOf(MuscleGroup.MID_CHEST, MuscleGroup.FOREARMS, MuscleGroup.CALVES),
            musclesFromMask(muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.FOREARMS, MuscleGroup.CALVES)),
        )
        assertEquals(emptySet<MuscleGroup>(), musclesFromMask(0))
        assertEquals(MuscleGroup.entries.toSet(), musclesFromMask(ALL_MUSCLE_MASK))
    }

    @Test
    fun expandLegacyMask_expandsSplitBits() {
        assertEquals((1 shl 0) or (1 shl 14) or (1 shl 15), expandLegacyMask(1 shl 0))
        assertEquals((1 shl 9) or (1 shl 16) or (1 shl 17), expandLegacyMask(1 shl 9))
        assertEquals((1 shl 1) or (1 shl 18), expandLegacyMask(1 shl 1))
        assertEquals((1 shl 4) or (1 shl 19), expandLegacyMask(1 shl 4))
        assertEquals(1 shl 10, expandLegacyMask(1 shl 10))
    }

    @Test
    fun expandLegacyMasks_removesOverlap() {
        val (primary, secondary) = expandLegacyMasks(1 shl 0, (1 shl 0) or (1 shl 7))
        assertEquals((1 shl 0) or (1 shl 14) or (1 shl 15), primary)
        assertEquals(1 shl 7, secondary)
    }

    @Test
    fun muscleGroup_bitsUniqueAndWithin20() {
        assertEquals(20, MuscleGroup.entries.size)
        assertEquals(20, MuscleGroup.entries.map { it.bit }.toSet().size)
        assertTrue(MuscleGroup.entries.all { it.bit in 0 until 20 })
    }

    @Test
    fun catalog_subdividedMuscles() {
        val byKey = BuiltinStrengthCatalog.exercises.associateBy { it.builtinKey }
        fun primary(key: String) = musclesFromMask(byKey.getValue(key).primaryMuscleMask)
        fun secondary(key: String) = musclesFromMask(byKey.getValue(key).secondaryMuscleMask)

        assertEquals(setOf(MuscleGroup.UPPER_CHEST), primary("incline_barbell_bench_press"))
        assertTrue(MuscleGroup.LOWER_CHEST in primary("decline_barbell_bench_press"))
        assertTrue(MuscleGroup.LOWER_CHEST in primary("chest_dip"))
        assertEquals(setOf(MuscleGroup.MID_CHEST), primary("barbell_bench_press"))
        assertTrue(secondary("barbell_bench_press").containsAll(setOf(MuscleGroup.UPPER_CHEST, MuscleGroup.LOWER_CHEST)))
        for (key in listOf("crunch", "cable_crunch")) assertEquals(setOf(MuscleGroup.UPPER_ABS), primary(key))
        for (key in listOf("hanging_leg_raise", "captains_chair_leg_raise", "lying_leg_raise")) {
            assertTrue(MuscleGroup.LOWER_ABS in primary(key))
        }
        for (key in listOf("side_plank", "russian_twist")) assertTrue(MuscleGroup.OBLIQUES in primary(key))
        for (key in listOf("barbell_shrug", "dumbbell_shrug")) assertEquals(setOf(MuscleGroup.UPPER_TRAPS), primary(key))
        for (key in listOf("barbell_row", "pendlay_row", "one_arm_dumbbell_row", "seated_cable_row", "t_bar_row", "chest_supported_row", "inverted_row")) {
            assertTrue(MuscleGroup.MID_BACK in primary(key))
        }
        for (key in listOf("dumbbell_lateral_raise", "cable_lateral_raise")) assertEquals(setOf(MuscleGroup.SIDE_DELTS), primary(key))
        for (key in listOf("overhead_barbell_press", "seated_barbell_shoulder_press", "dumbbell_shoulder_press", "arnold_press", "machine_shoulder_press")) {
            assertTrue(MuscleGroup.FRONT_DELTS in primary(key))
            assertTrue(MuscleGroup.SIDE_DELTS in secondary(key))
        }
    }

    @Test
    fun catalog_tracksWeightDefaultsSeparateWeightedAndBodyweight() {
        val byKey = BuiltinStrengthCatalog.exercises.associateBy { it.builtinKey }
        for (key in listOf("barbell_bench_press", "dumbbell_fly", "lat_pulldown", "cable_crunch", "barbell_back_squat")) {
            assertTrue("Expected $key to track weight", byKey.getValue(key).tracksWeight)
            assertFalse(key in BuiltinStrengthCatalog.bodyweightExerciseKeys)
        }
        for (key in listOf("push_up", "pull_up", "plank", "crunch", "bodyweight_squat", "wall_sit", "dead_hang")) {
            assertFalse("Expected $key to be bodyweight by default", byKey.getValue(key).tracksWeight)
            assertTrue(key in BuiltinStrengthCatalog.bodyweightExerciseKeys)
        }
    }
}
