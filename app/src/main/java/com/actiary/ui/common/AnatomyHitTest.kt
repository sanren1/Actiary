package com.actiary.ui.common

import com.actiary.domain.MuscleGroup
import kotlin.math.hypot

// Figure crop in reference units; normalized figure coordinates (0..1) span this box, centred on the figure.
internal const val ANATOMY_CROP_W = 650f
internal const val ANATOMY_CROP_H = 1280f
internal const val ANATOMY_CROP_TOP = 85f

// Back paths keep the reference's +724 x offset.
internal val BodySide.xShift: Float get() = if (this == BodySide.BACK) 724f else 0f

/** Figure centre x in shifted (0-based) reference units. */
internal val BodySide.centerX: Float get() = ANATOMY_FIGURES.getValue(this).centerX - xShift

/** Left edge of the crop box in shifted reference units. */
internal val BodySide.cropLeft: Float get() = centerX - ANATOMY_CROP_W / 2f

// About 8dp on the ~160dp-tall figure (1280 units tall); taps this close to a region still select it.
private const val TAP_TOLERANCE_UNITS = 64f

private val TOKEN = Regex("[MmLlHhVvCcQqAaZz]|-?\\d*\\.?\\d+(?:e-?\\d+)?")

/** Flattens an SVG path (M L H V C Q A Z; arcs become straight lines, they are tiny) into polylines of x,y pairs. */
internal fun flattenPath(d: String, xShift: Float, steps: Int = 6): List<FloatArray> {
    val raw = TOKEN.findAll(d).map { it.value }.toList()
    // Arc flags may be glued to the next number ("01319.87"): peel the two flag digits off.
    val toks = ArrayList<String>(raw.size)
    var cmd = ' '
    var ai = 0
    for (t0 in raw) {
        var t = t0
        if (t[0].isLetter()) { cmd = t[0]; ai = 0; toks.add(t); continue }
        if (cmd == 'a' || cmd == 'A') {
            while (ai % 7 in 3..4 && t.isNotEmpty()) { toks.add(t.substring(0, 1)); ai++; t = t.substring(1) }
            if (t.isNotEmpty()) { toks.add(t); ai++ }
        } else {
            toks.add(t)
        }
    }
    val subs = ArrayList<FloatArray>()
    var cur = ArrayList<Float>()
    var i = 0
    var x = 0f
    var y = 0f
    var sx = 0f
    var sy = 0f
    cmd = ' '
    fun num() = toks[i++].toFloat()
    fun add(px: Float, py: Float) { cur.add(px - xShift); cur.add(py) }
    fun flush() { if (cur.size >= 6) subs.add(cur.toFloatArray()); cur = ArrayList() }
    while (i < toks.size) {
        if (toks[i][0].isLetter()) cmd = toks[i++][0]
        val rel = cmd.isLowerCase()
        when (cmd.uppercaseChar()) {
            'Z' -> { flush(); x = sx; y = sy }
            'M' -> {
                flush()
                val a = num(); val b = num()
                x = if (rel) x + a else a; y = if (rel) y + b else b
                sx = x; sy = y; add(x, y)
                cmd = if (rel) 'l' else 'L'
            }
            'L' -> { val a = num(); val b = num(); x = if (rel) x + a else a; y = if (rel) y + b else b; add(x, y) }
            'H' -> { val a = num(); x = if (rel) x + a else a; add(x, y) }
            'V' -> { val a = num(); y = if (rel) y + a else a; add(x, y) }
            'Q' -> {
                var a = num(); var b = num(); var e = num(); var f = num()
                if (rel) { a += x; b += y; e += x; f += y }
                for (k in 1..steps) {
                    val t = k / steps.toFloat(); val u = 1 - t
                    add(u * u * x + 2 * u * t * a + t * t * e, u * u * y + 2 * u * t * b + t * t * f)
                }
                x = e; y = f
            }
            'C' -> {
                val p = FloatArray(6) { num() }
                if (rel) for (j in 0 until 6) p[j] += if (j % 2 == 0) x else y
                for (k in 1..steps) {
                    val t = k / steps.toFloat(); val u = 1 - t
                    add(
                        u * u * u * x + 3 * u * u * t * p[0] + 3 * u * t * t * p[2] + t * t * t * p[4],
                        u * u * u * y + 3 * u * u * t * p[1] + 3 * u * t * t * p[3] + t * t * t * p[5],
                    )
                }
                x = p[4]; y = p[5]
            }
            'A' -> {
                repeat(5) { num() }
                val e = num(); val f = num()
                x = if (rel) x + e else e; y = if (rel) y + f else f; add(x, y)
            }
            else -> error("Unsupported path command $cmd")
        }
    }
    flush()
    return subs
}

/** Parses a cutter polygon string "x,y x,y ..." into x,y pairs (shifted like path data). */
internal fun parsePolygon(s: String, xShift: Float): FloatArray {
    val pts = s.split(' ')
    val out = FloatArray(pts.size * 2)
    for ((k, p) in pts.withIndex()) {
        val c = p.indexOf(',')
        out[2 * k] = p.substring(0, c).toFloat() - xShift
        out[2 * k + 1] = p.substring(c + 1).toFloat()
    }
    return out
}

private fun inPolygon(poly: FloatArray, x: Float, y: Float): Boolean {
    var c = false
    val n = poly.size / 2
    var j = n - 1
    for (i in 0 until n) {
        val xi = poly[2 * i]; val yi = poly[2 * i + 1]; val xj = poly[2 * j]; val yj = poly[2 * j + 1]
        if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) c = !c
        j = i
    }
    return c
}

private fun windingInside(subs: List<FloatArray>, x: Float, y: Float): Boolean {
    var w = 0
    for (s in subs) {
        val n = s.size / 2
        for (i in 0 until n) {
            val x1 = s[2 * i]; val y1 = s[2 * i + 1]
            val k = (i + 1) % n
            val x2 = s[2 * k]; val y2 = s[2 * k + 1]
            if ((y1 <= y) != (y2 <= y)) {
                val t = (y - y1) / (y2 - y1)
                if (x1 + (x2 - x1) * t > x) w += if (y2 > y1) 1 else -1
            }
        }
    }
    return w != 0
}

/** Closest distance from (x, y) to a polyline edge whose closest point passes [valid]; MAX_VALUE if none. */
private fun edgeDistance(poly: FloatArray, x: Float, y: Float, valid: (Float, Float) -> Boolean): Float {
    var best = Float.MAX_VALUE
    val n = poly.size / 2
    for (i in 0 until n) {
        val ax = poly[2 * i]; val ay = poly[2 * i + 1]
        val k = (i + 1) % n
        val dx = poly[2 * k] - ax; val dy = poly[2 * k + 1] - ay
        val len2 = dx * dx + dy * dy
        val t = if (len2 == 0f) 0f else (((x - ax) * dx + (y - ay) * dy) / len2).coerceIn(0f, 1f)
        val qx = ax + t * dx; val qy = ay + t * dy
        val d = hypot(x - qx, y - qy)
        if (d < best && valid(qx, qy)) best = d
    }
    return best
}

/** One reference path, optionally intersected with the union of [cutters]. */
internal class HitPart(val subs: List<FloatArray>, val cutters: List<FloatArray>?) {
    val minX: Float; val maxX: Float; val minY: Float; val maxY: Float

    init {
        var a = Float.MAX_VALUE; var b = -Float.MAX_VALUE; var c = Float.MAX_VALUE; var d = -Float.MAX_VALUE
        for (s in subs) for (i in 0 until s.size / 2) {
            a = minOf(a, s[2 * i]); b = maxOf(b, s[2 * i]); c = minOf(c, s[2 * i + 1]); d = maxOf(d, s[2 * i + 1])
        }
        minX = a; maxX = b; minY = c; maxY = d
    }

    private fun inCutters(x: Float, y: Float) = cutters == null || cutters.any { inPolygon(it, x, y) }

    fun contains(x: Float, y: Float) =
        x in minX..maxX && y in minY..maxY && windingInside(subs, x, y) && inCutters(x, y)

    fun distance(x: Float, y: Float, within: Float): Float {
        if (x < minX - within || x > maxX + within || y < minY - within || y > maxY + within) return Float.MAX_VALUE
        var best = Float.MAX_VALUE
        for (s in subs) best = minOf(best, edgeDistance(s, x, y) { qx, qy -> inCutters(qx, qy) })
        cutters?.forEach { c -> best = minOf(best, edgeDistance(c, x, y) { qx, qy -> windingInside(subs, qx, qy) }) }
        return best
    }
}

internal class HitRegion(val muscle: MuscleGroup, val parts: List<HitPart>) {
    fun contains(x: Float, y: Float) = parts.any { it.contains(x, y) }
    fun distance(x: Float, y: Float, within: Float) = parts.minOf { it.distance(x, y, within) }
}

internal val HIT_REGIONS: Map<BodySide, List<HitRegion>> by lazy {
    BodySide.entries.associateWith { side ->
        ANATOMY_REGIONS.filter { it.side == side }.map { spec ->
            val cutters = spec.cutter?.map { parsePolygon(it, side.xShift) }
            val parts = spec.paths.map { HitPart(flattenPath(it, side.xShift), cutters) } +
                spec.uncutPaths.map { HitPart(flattenPath(it, side.xShift), null) }
            HitRegion(spec.muscle, parts)
        }
    }
}

internal fun normToRef(side: BodySide, normX: Float, normY: Float) =
    NormPoint(side.cropLeft + normX * ANATOMY_CROP_W, ANATOMY_CROP_TOP + normY * ANATOMY_CROP_H)

internal fun refToNorm(side: BodySide, x: Float, y: Float) =
    NormPoint((x - side.cropLeft) / ANATOMY_CROP_W, (y - ANATOMY_CROP_TOP) / ANATOMY_CROP_H)

internal data class NormPoint(val x: Float, val y: Float)

/**
 * Muscle under the normalized figure point `(normX, normY)` (0..1 over the crop box) on [side]:
 * the region containing it, else the nearest region within about 8dp, else `null`.
 */
internal fun hitTestMuscle(side: BodySide, normX: Float, normY: Float): MuscleGroup? {
    if (normX !in 0f..1f || normY !in 0f..1f) return null
    val (x, y) = normToRef(side, normX, normY)
    val regions = HIT_REGIONS.getValue(side)
    regions.firstOrNull { it.contains(x, y) }?.let { return it.muscle }
    val (nearest, d) = regions.map { it to it.distance(x, y, TAP_TOLERANCE_UNITS) }.minBy { it.second }
    return nearest.muscle.takeIf { d <= TAP_TOLERANCE_UNITS }
}
