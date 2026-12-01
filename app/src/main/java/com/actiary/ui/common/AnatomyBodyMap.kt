package com.actiary.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.actiary.R
import com.actiary.data.appearance.UiStyle
import com.actiary.domain.MuscleActivation
import com.actiary.domain.MuscleGroup
import com.actiary.p5.P5Tokens
import com.actiary.theme.LocalP5Tokens
import com.actiary.theme.LocalThemeTokens
import com.actiary.theme.LocalUiStyle
import com.actiary.theme.ThemeTokens
import com.actiary.theme.asColor
import com.actiary.ui.motion.Motion
import com.actiary.ui.motion.rememberMotionReduced

enum class BodySide { FRONT, BACK }

sealed interface BodyMapStyle {
    data class Highlight(val activations: Map<MuscleGroup, MuscleActivation>) : BodyMapStyle
    data class Heatmap(val levels: Map<MuscleGroup, Int>, val selected: MuscleGroup? = null) : BodyMapStyle
}

/**
 * Maps a muscle's set count relative to [maxSets] into 4 heatmap intensity levels (0..3):
 * 0 = unworked, 1 = <=33%, 2 = <=66%, 3 = >66%.
 */
fun heatmapLevel(sets: Int, maxSets: Int): Int {
    if (sets <= 0 || maxSets <= 0) return 0
    val ratio = sets.toFloat() / maxSets.toFloat()
    return when {
        ratio <= 0.33f -> 1
        ratio <= 0.66f -> 2
        else -> 3
    }
}

private data class FigureRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/** Largest centred rect with the crop box's aspect ratio inside the canvas. */
private fun computeFigureRect(canvasWidth: Float, canvasHeight: Float): FigureRect {
    if (canvasWidth <= 0f || canvasHeight <= 0f) return FigureRect(0f, 0f, 0f, 0f)
    val figureHeight = minOf(canvasHeight, canvasWidth * ANATOMY_CROP_H / ANATOMY_CROP_W)
    val figureWidth = figureHeight * ANATOMY_CROP_W / ANATOMY_CROP_H
    return FigureRect(
        left = (canvasWidth - figureWidth) * 0.5f,
        top = (canvasHeight - figureHeight) * 0.5f,
        width = figureWidth,
        height = figureHeight,
    )
}

internal data class GlassHeatmapColors(
    val unworked: Color,
    val level1: Color,
    val level2: Color,
    val level3: Color,
)

private val P5MuscleUnworked = Color(0xFF25272C)
private val P5MuscleLight = Color(0xFF7A141A)
private val P5BodySilhouetteFill = Color(0xFF1A1B1F)
private val P5DecorFill = Color(0xFF2A2C32)

internal fun glassHeatmapColors(dark: Boolean): GlassHeatmapColors = if (dark) {
    GlassHeatmapColors(
        unworked = Color(0xFF282B32),
        level1 = Color(0xFF842D34),
        level2 = Color(0xFFD93B43),
        level3 = Color(0xFFF2CC4B),
    )
} else {
    GlassHeatmapColors(
        unworked = Color(0xFFDBDCE0),
        level1 = Color(0xFFD93B43).copy(alpha = 0.40f),
        level2 = Color(0xFFD63840),
        level3 = Color(0xFFEAB928),
    )
}

@Composable
fun AnatomyBodyMap(
    style: BodyMapStyle,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    onMuscleClick: ((MuscleGroup) -> Unit)? = null,
) {
    val tokens = LocalThemeTokens.current
    val p5 = if (LocalUiStyle.current == UiStyle.PERSONA_5) LocalP5Tokens.current else null
    val reduced = rememberMotionReduced()
    val musclePaints = rememberAnimatedMusclePaints(style = style, tokens = tokens, p5 = p5, reduced = reduced)
    val selectedMuscle = (style as? BodyMapStyle.Heatmap)?.selected
    BoxWithConstraints(modifier = modifier) {
        val hasBoundedHeight = constraints.hasBoundedHeight
        Row(
            modifier = if (hasBoundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnatomyFigureColumn(
                side = BodySide.FRONT,
                label = if (showLabels) stringResource(R.string.strength_body_front) else null,
                musclePaints = musclePaints,
                selectedMuscle = selectedMuscle,
                tokens = tokens,
                p5 = p5,
                hasBoundedHeight = hasBoundedHeight,
                onMuscleClick = onMuscleClick,
                modifier = if (hasBoundedHeight) Modifier.weight(1f).fillMaxHeight() else Modifier.weight(1f),
            )
            AnatomyFigureColumn(
                side = BodySide.BACK,
                label = if (showLabels) stringResource(R.string.strength_body_back) else null,
                musclePaints = musclePaints,
                selectedMuscle = selectedMuscle,
                tokens = tokens,
                p5 = p5,
                hasBoundedHeight = hasBoundedHeight,
                onMuscleClick = onMuscleClick,
                modifier = if (hasBoundedHeight) Modifier.weight(1f).fillMaxHeight() else Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun rememberAnimatedMusclePaints(
    style: BodyMapStyle,
    tokens: ThemeTokens,
    p5: P5Tokens?,
    reduced: Boolean,
): Map<MuscleGroup, MusclePaint> {
    val spec = if (reduced) snap() else tween<Color>(Motion.FADE_IN_MS)
    return MuscleGroup.entries.associateWith { muscle ->
        val target = resolveMusclePaint(muscle, style, tokens, p5)
        val fill by animateColorAsState(
            targetValue = target.fill,
            animationSpec = spec,
            label = "muscleFill_${muscle.key}",
        )
        val stroke by animateColorAsState(
            targetValue = target.stroke,
            animationSpec = spec,
            label = "muscleStroke_${muscle.key}",
        )
        target.copy(fill = fill, stroke = stroke)
    }
}

@Composable
private fun AnatomyFigureColumn(
    side: BodySide,
    label: String?,
    musclePaints: Map<MuscleGroup, MusclePaint>,
    selectedMuscle: MuscleGroup?,
    tokens: ThemeTokens,
    p5: P5Tokens?,
    hasBoundedHeight: Boolean,
    onMuscleClick: ((MuscleGroup) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val latestOnClick by rememberUpdatedState(onMuscleClick)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val canvasBaseModifier = if (hasBoundedHeight) {
            Modifier.weight(1f).fillMaxWidth()
        } else {
            Modifier.height(168.dp).fillMaxWidth()
        }
        val tapModifier = if (onMuscleClick != null) {
            Modifier.pointerInput(side) {
                detectTapGestures { offset ->
                    val rect = computeFigureRect(size.width.toFloat(), size.height.toFloat())
                    if (rect.width > 0f && rect.height > 0f) {
                        val normX = (offset.x - rect.left) / rect.width
                        val normY = (offset.y - rect.top) / rect.height
                        hitTestMuscle(side, normX, normY)?.let { muscle ->
                            latestOnClick?.invoke(muscle)
                        }
                    }
                }
            }
        } else {
            Modifier
        }

        Canvas(modifier = canvasBaseModifier.then(tapModifier)) {
            val rect = computeFigureRect(size.width, size.height)
            if (rect.width <= 0f || rect.height <= 0f) return@Canvas
            drawAnatomicalFigure(
                side = side,
                musclePaints = musclePaints,
                selectedMuscle = selectedMuscle,
                tokens = tokens,
                p5 = p5,
                rect = rect,
            )
        }

        if (label != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (p5 != null) FontWeight.Bold else FontWeight.Normal,
                color = tokens.neutrals.textSecondary.asColor(),
            )
        }
    }
}

private data class MusclePaint(
    val fill: Color,
    val stroke: Color,
    val strokeWidthDp: Float,
)

private fun resolveMusclePaint(
    muscle: MuscleGroup,
    style: BodyMapStyle,
    tokens: ThemeTokens,
    p5: P5Tokens?,
): MusclePaint {
    if (p5 != null) {
        val isLight = !tokens.dark
        val strokeLight = p5.strokeLight.asColor()
        val strokeDark = p5.strokeDark.asColor()
        val baseOutline = if (isLight) strokeDark else strokeLight
        val unworkedFill = if (isLight) Color(0xFFD8D6CE) else P5MuscleUnworked
        val brand = p5.brandFill.asColor()
        val secondaryFill = if (isLight) brand.copy(alpha = 0.42f) else P5MuscleLight
        val highlight = p5.highlightBadge.asColor()
        return when (style) {
            is BodyMapStyle.Highlight -> {
                when (style.activations[muscle] ?: MuscleActivation.NONE) {
                    MuscleActivation.PRIMARY -> MusclePaint(
                        fill = brand,
                        stroke = baseOutline,
                        strokeWidthDp = 1.4f,
                                    )
                    MuscleActivation.SECONDARY -> MusclePaint(
                        fill = secondaryFill,
                        stroke = baseOutline.copy(alpha = if (isLight) 0.85f else 0.78f),
                        strokeWidthDp = 1.1f,
                                    )
                    MuscleActivation.NONE -> MusclePaint(
                        fill = unworkedFill,
                        stroke = baseOutline.copy(alpha = if (isLight) 0.70f else 0.42f),
                        strokeWidthDp = 0.85f,
                                    )
                }
            }
            is BodyMapStyle.Heatmap -> {
                val level = (style.levels[muscle] ?: 0).coerceIn(0, 3)
                val isSelected = style.selected == muscle
                val fill = when (level) {
                    1 -> secondaryFill
                    2 -> brand
                    3 -> highlight
                    else -> unworkedFill
                }
                val baseStroke = when (level) {
                    1 -> baseOutline.copy(alpha = if (isLight) 0.85f else 0.75f)
                    2 -> baseOutline
                    3 -> strokeDark
                    else -> baseOutline.copy(alpha = if (isLight) 0.70f else 0.42f)
                }
                val stroke = if (isSelected) baseOutline else baseStroke
                val strokeWidth = if (isSelected) 2.2f else if (level > 0) 1.35f else 0.9f
                MusclePaint(fill = fill, stroke = stroke, strokeWidthDp = strokeWidth)
            }
        }
    }

    val hm = glassHeatmapColors(tokens.dark)
    val neutralText = tokens.neutrals.textSecondary.asColor()
    val neutralStroke = neutralText.copy(alpha = if (tokens.dark) 0.24f else 0.20f)

    return when (style) {
        is BodyMapStyle.Highlight -> {
            when (style.activations[muscle] ?: MuscleActivation.NONE) {
                MuscleActivation.PRIMARY -> MusclePaint(
                    fill = hm.level2,
                    stroke = hm.level2,
                    strokeWidthDp = 1.15f,
                )
                MuscleActivation.SECONDARY -> MusclePaint(
                    fill = hm.level1,
                    stroke = hm.level1.copy(alpha = if (tokens.dark) 0.92f else 0.85f),
                    strokeWidthDp = 0.9f,
                )
                MuscleActivation.NONE -> MusclePaint(
                    fill = hm.unworked,
                    stroke = neutralStroke,
                    strokeWidthDp = 0.65f,
                )
            }
        }
        is BodyMapStyle.Heatmap -> {
            val level = (style.levels[muscle] ?: 0).coerceIn(0, 3)
            val isSelected = style.selected == muscle
            val fill = when (level) {
                1 -> hm.level1
                2 -> hm.level2
                3 -> hm.level3
                else -> hm.unworked
            }
            val baseStroke = when (level) {
                1 -> hm.level1.copy(alpha = if (tokens.dark) 0.92f else 0.85f)
                2 -> hm.level2
                3 -> hm.level3
                else -> neutralStroke
            }
            val stroke = if (isSelected) tokens.neutrals.textPrimary.asColor() else baseStroke
            val strokeWidth = if (isSelected) 1.75f else if (level > 0) 0.95f else 0.65f
            MusclePaint(fill = fill, stroke = stroke, strokeWidthDp = strokeWidth)
        }
    }
}

/** Volume lighting for one region, from the top centre; cached per region and theme brightness. */
private class RegionLook(bounds: Rect, dark: Boolean) {
    val volume: Brush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = if (dark) 0.28f else 0.45f), Color.Transparent),
        center = Offset(bounds.center.x, bounds.top + bounds.height * 0.3f),
        radius = 0.75f * maxOf(bounds.width, bounds.height),
    )
    val shade: Brush = Brush.verticalGradient(
        colorStops = arrayOf(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = if (dark) 0.14f else 0.10f)),
        startY = bounds.top,
        endY = bounds.bottom,
    )
}

private class RegionShape(val muscle: MuscleGroup, val path: Path) {
    val bounds: Rect = path.getBounds()
    private val light by lazy { RegionLook(bounds, dark = false) }
    private val dark by lazy { RegionLook(bounds, dark = true) }
    fun look(isDark: Boolean) = if (isDark) dark else light
}

/** All paths of one side in 0-based reference units, built once (parsing + cutter intersection). */
private class FigureShapes(
    val body: Path,
    val decor: Path,
    val regions: List<RegionShape>,
)

private fun parsePath(d: String, side: BodySide): Path =
    PathParser().parsePathString(d).toPath().apply { translate(Offset(-side.xShift, 0f)) }

private fun cutterPath(polygons: List<String>, side: BodySide): Path = Path().apply {
    for (s in polygons) {
        val pts = parsePolygon(s, side.xShift)
        moveTo(pts[0], pts[1])
        for (i in 1 until pts.size / 2) lineTo(pts[2 * i], pts[2 * i + 1])
        close()
    }
}

private fun buildFigureShapes(side: BodySide): FigureShapes {
    val fig = ANATOMY_FIGURES.getValue(side)
    val regions = ANATOMY_REGIONS.filter { it.side == side }.map { spec ->
        val cutter = spec.cutter?.let { cutterPath(it, side) }
        val path = Path()
        for (d in spec.paths) {
            val part = parsePath(d, side)
            path.addPath(if (cutter != null) Path.combine(PathOperation.Intersect, part, cutter) else part)
        }
        for (d in spec.uncutPaths) path.addPath(parsePath(d, side))
        RegionShape(spec.muscle, path)
    }
    val decor = Path().apply {
        for (spec in ANATOMY_DECOR) if (spec.side == side) for (d in spec.paths) addPath(parsePath(d, side))
    }
    return FigureShapes(
        body = parsePath(fig.outline, side),
        decor = decor,
        regions = regions,
    )
}

private val FRONT_SHAPES by lazy { buildFigureShapes(BodySide.FRONT) }
private val BACK_SHAPES by lazy { buildFigureShapes(BodySide.BACK) }

private fun DrawScope.drawAnatomicalFigure(
    side: BodySide,
    musclePaints: Map<MuscleGroup, MusclePaint>,
    selectedMuscle: MuscleGroup?,
    tokens: ThemeTokens,
    p5: P5Tokens?,
    rect: FigureRect,
) {
    val shapes = if (side == BodySide.FRONT) FRONT_SHAPES else BACK_SHAPES
    val neutralText = tokens.neutrals.textSecondary.asColor()
    val dark = tokens.dark
    val isLightP5 = p5 != null && !dark
    val bodyFill = if (p5 != null) {
        if (isLightP5) Color(0xFFEAE8E1) else P5BodySilhouetteFill
    } else {
        neutralText.copy(alpha = if (dark) 0.12f else 0.07f)
    }
    val decorFill = if (p5 != null) {
        if (isLightP5) Color(0xFFE4E0D6) else P5DecorFill
    } else {
        neutralText.copy(alpha = if (dark) 0.18f else 0.12f)
    }
    val bodyOutline = if (p5 != null) {
        if (isLightP5) p5.strokeDark.asColor() else p5.strokeLight.asColor().copy(alpha = 0.85f)
    } else if (dark) {
        Color(0xFF9AA8C0).copy(alpha = 0.80f)
    } else {
        Color(0xFF4A5468).copy(alpha = 0.85f)
    }
    val edgeColor = if (dark) Color.Black.copy(alpha = 0.45f) else Color(0xFF3A4457).copy(alpha = 0.30f)
    val detailLine = if (p5 != null) {
        if (isLightP5) p5.strokeDark.asColor().copy(alpha = 0.38f) else p5.strokeLight.asColor().copy(alpha = 0.38f)
    } else {
        neutralText.copy(alpha = if (dark) 0.24f else 0.20f)
    }
    val unit = rect.width / ANATOMY_CROP_W // canvas px per reference unit
    // Stroke widths are fractions of the figure height (1253 reference units) so they scale with it.
    val outlineStroke = Stroke(
        width = if (p5 != null) 5.5f else 5f,
        cap = if (p5 != null) StrokeCap.Square else StrokeCap.Round,
        join = if (p5 != null) StrokeJoin.Miter else StrokeJoin.Round,
    )
    val silhouetteLight = if (p5 == null) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = if (dark) 0.06f else 0.35f),
                0.5f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.14f),
            ),
            startY = 100f,
            endY = 1360f,
        )
    } else {
        null
    }

    withTransform({
        translate(rect.left, rect.top)
        scale(unit, unit, Offset.Zero)
        translate(-side.cropLeft, -ANATOMY_CROP_TOP)
    }) {
        // 1. Silhouette as the body base, so gaps between muscles show body fill
        drawPath(shapes.body, bodyFill)
        if (silhouetteLight != null) drawPath(shapes.body, silhouetteLight)

        // 2. Decor (non-interactive neutral muscles), then interactive regions; selected region last
        drawPath(shapes.decor, decorFill)
        drawPath(shapes.decor, detailLine, style = Stroke(width = 0.9f, join = StrokeJoin.Round))
        for (region in shapes.regions) {
            if (region.muscle == selectedMuscle) continue
            musclePaints[region.muscle]?.let { drawRegion(region, it, p5 != null, dark, edgeColor, region.muscle == selectedMuscle) }
        }
        shapes.regions.firstOrNull { it.muscle == selectedMuscle }?.let { region ->
            musclePaints[region.muscle]?.let { drawRegion(region, it, p5 != null, dark, edgeColor, region.muscle == selectedMuscle) }
        }

        // 3. Silhouette outline on top
        drawPath(shapes.body, bodyOutline, style = outlineStroke)
    }
}

/** Fill, then (liquid glass only) volume light + inner-edge darkening, then the edge stroke. */
private fun DrawScope.drawRegion(
    region: RegionShape,
    paint: MusclePaint,
    flat: Boolean,
    dark: Boolean,
    edgeColor: Color,
    selected: Boolean,
) {
    drawPath(region.path, paint.fill)
    if (!flat) {
        val look = region.look(dark)
        val inner = Color.Black.copy(alpha = if (dark) 0.07f else 0.05f)
        clipPath(region.path) {
            drawRect(look.volume, region.bounds.topLeft, region.bounds.size)
            drawRect(look.shade, region.bounds.topLeft, region.bounds.size)
            // Three widening strokes approximate a soft edge falloff without a blur
            for (w in INNER_EDGE_UNITS) drawPath(region.path, inner, style = Stroke(width = w))
        }
    }
    // Glass: light neutral edge, heat colour only when selected; P5: its own outline colour, thicker.
    val width = if (selected) paint.strokeWidthDp * SELECTED_EDGE_UNITS_PER_DP else if (flat) 3.2f else 0.9f
    drawPath(
        region.path,
        if (flat || selected) paint.stroke else edgeColor,
        style = Stroke(
            width = width,
            cap = if (flat) StrokeCap.Square else StrokeCap.Round,
            join = if (flat) StrokeJoin.Miter else StrokeJoin.Round,
        ),
    )
}

// About 1dp on the ~160dp figure (1253 units tall)
private const val SELECTED_EDGE_UNITS_PER_DP = 7.8f
private val INNER_EDGE_UNITS = floatArrayOf(4f, 10f, 18f)
