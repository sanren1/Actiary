package com.actiary.ui.common

import com.actiary.data.db.StrengthExerciseEntity
import com.actiary.domain.BodyRegion
import com.actiary.domain.MuscleGroup
import com.actiary.domain.muscleMaskOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnatomyBodyMapTest {

    private fun interiorPoints(region: HitRegion, n: Int = 20): List<Pair<Float, Float>> = buildList {
        for (part in region.parts) for (i in 0..n) for (j in 0..n) {
            val x = part.minX + (part.maxX - part.minX) * i / n
            val y = part.minY + (part.maxY - part.minY) * j / n
            if (part.contains(x, y)) add(x to y)
        }
    }

    @Test
    fun allMuscleGroupsHaveRegionsOnExpectedSides() {
        for (side in BodySide.entries) {
            val present = HIT_REGIONS.getValue(side).map { it.muscle }
            assertEquals("duplicate region on $side", present.size, present.toSet().size)
            for (muscle in MuscleGroup.entries) {
                val expected = if (side == BodySide.FRONT) muscle.onFront else muscle.onBack
                assertEquals("$muscle on $side", expected, muscle in present)
            }
        }
    }

    @Test
    fun interiorPointsHitTheirOwnRegion() {
        for (side in BodySide.entries) for (region in HIT_REGIONS.getValue(side)) {
            val points = interiorPoints(region)
            assertTrue("${region.muscle} on $side has no interior", points.isNotEmpty())
            for ((x, y) in points) {
                val n = refToNorm(side, x, y)
                assertEquals("${region.muscle} on $side at $x,$y", region.muscle, hitTestMuscle(side, n.x, n.y))
            }
        }
    }

    @Test
    fun hitTestBoundsAndEmptyCorners() {
        assertNull(hitTestMuscle(BodySide.FRONT, 0.01f, 0.01f))
        assertNull(hitTestMuscle(BodySide.FRONT, 0.99f, 0.99f))
        assertNull(hitTestMuscle(BodySide.BACK, 0.01f, 0.01f))
        assertNull(hitTestMuscle(BodySide.BACK, 0.99f, 0.99f))
        assertNull(hitTestMuscle(BodySide.FRONT, -0.1f, 0.5f))
        assertNull(hitTestMuscle(BodySide.BACK, 1.1f, 0.5f))
    }

    @Test
    fun hitTestFrontNeverReturnsBackOnly() {
        for (xi in 0..100) for (yi in 0..200) {
            val hit = hitTestMuscle(BodySide.FRONT, xi / 100f, yi / 200f) ?: continue
            assertTrue("$hit is back-only", hit.onFront)
        }
        for (xi in 0..100) for (yi in 0..200) {
            val hit = hitTestMuscle(BodySide.BACK, xi / 100f, yi / 200f) ?: continue
            assertTrue("$hit is front-only", hit.onBack)
        }
    }

    @Test
    fun pairedRegionsAreMirrored() {
        // Visible bounding boxes of the left and right halves mirror about the centre within 1% of the crop width.
        val tolerance = ANATOMY_CROP_W * 0.01f
        for (side in BodySide.entries) for (region in HIT_REGIONS.getValue(side)) {
            val (left, right) = interiorPoints(region, 60).partition { it.first < side.centerX }
            if (left.isEmpty() || right.isEmpty()) continue
            val step = ANATOMY_CROP_W / 60f
            assertEquals("${region.muscle} $side minX", left.minOf { it.first }, 2 * side.centerX - right.maxOf { it.first }, tolerance + step)
            assertEquals("${region.muscle} $side maxX", left.maxOf { it.first }, 2 * side.centerX - right.minOf { it.first }, tolerance + step)
            assertEquals("${region.muscle} $side minY", left.minOf { it.second }, right.minOf { it.second }, tolerance + step)
            assertEquals("${region.muscle} $side maxY", left.maxOf { it.second }, right.maxOf { it.second }, tolerance + step)
        }
    }

    @Test
    fun taps_justOutsideARegionStillSelectIt() {
        // 4dp on the ~160dp figure is 32 units of the 1280-unit crop height; probe 28 units outward from the outer edge.
        for ((side, muscle) in listOf(
            BodySide.FRONT to MuscleGroup.QUADS,
            BodySide.FRONT to MuscleGroup.CALVES,
            BodySide.BACK to MuscleGroup.HAMSTRINGS,
            BodySide.BACK to MuscleGroup.CALVES,
        )) {
            val region = HIT_REGIONS.getValue(side).first { it.muscle == muscle }
            val edge = interiorPoints(region, 60).filter { it.first < side.centerX }.minBy { it.first }
            val n = refToNorm(side, edge.first - 28f, edge.second)
            assertEquals("$muscle on $side", muscle, hitTestMuscle(side, n.x, n.y))
        }
    }

    @Test
    fun heatmapLevelBuckets() {
        assertEquals(0, heatmapLevel(sets = 0, maxSets = 10))
        assertEquals(0, heatmapLevel(sets = 10, maxSets = 0))
        assertEquals(0, heatmapLevel(sets = -2, maxSets = 10))
        assertEquals(1, heatmapLevel(sets = 3, maxSets = 10))
        assertEquals(2, heatmapLevel(sets = 4, maxSets = 10))
        assertEquals(2, heatmapLevel(sets = 6, maxSets = 10))
        assertEquals(3, heatmapLevel(sets = 7, maxSets = 10))
        assertEquals(3, heatmapLevel(sets = 10, maxSets = 10))
    }

    @Test
    fun summarizeStrengthMusclesOrdersByFrequencyAndCaps() {
        val masks = listOf(
            muscleMaskOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            muscleMaskOf(MuscleGroup.MID_CHEST),
            muscleMaskOf(MuscleGroup.MID_CHEST, MuscleGroup.TRICEPS),
            muscleMaskOf(MuscleGroup.MID_CHEST),
            muscleMaskOf(MuscleGroup.GLUTES),
            muscleMaskOf(MuscleGroup.UPPER_ABS),
        )
        // Counts: PECTORALS=3, GLUTES=2, TRICEPS=1 (ord 7), ABS=1 (ord 9), QUADS=1 (ord 10)
        assertEquals(
            listOf(MuscleGroup.MID_CHEST, MuscleGroup.GLUTES, MuscleGroup.TRICEPS),
            summarizeStrengthMuscles(masks, maxMuscles = 3),
        )
        assertEquals(
            listOf(MuscleGroup.MID_CHEST, MuscleGroup.GLUTES),
            summarizeStrengthMuscles(masks, maxMuscles = 2),
        )
        assertEquals(emptyList<MuscleGroup>(), summarizeStrengthMuscles(emptyList()))
    }

    @Test
    fun strengthUiFormattingAndDisplayNameHelpers() {
        val exercise = StrengthExerciseEntity(
            id = 1L,
            builtinKey = "barbell_bench_press",
            nameZh = "杠铃平板卧推",
            nameEn = "Barbell Bench Press",
            bodyRegion = BodyRegion.CHEST.key,
            primaryMuscleMask = muscleMaskOf(MuscleGroup.MID_CHEST),
            secondaryMuscleMask = 0,
            defaultSets = 4,
            defaultReps = 10,
        )
        assertEquals("杠铃平板卧推", exerciseDisplayName(exercise, isChinese = true))
        assertEquals("Barbell Bench Press", exerciseDisplayName(exercise, isChinese = false))

        val noWeight = formatStrengthItemMetrics(
            sets = 3,
            reps = 15,
            weightKg = null,
            noWeightFmt = { s, r -> "$s × $r" },
            weightFmt = { s, r, w -> "$s × $r · $w kg" },
        )
        assertEquals("3 × 15", noWeight)

        val withWeight = formatStrengthItemMetrics(
            sets = 4,
            reps = 10,
            weightKg = 62.5f,
            noWeightFmt = { s, r -> "$s × $r" },
            weightFmt = { s, r, w -> "$s × $r · $w kg" },
        )
        assertEquals("4 × 10 · 62.5 kg", withWeight)
    }
}
