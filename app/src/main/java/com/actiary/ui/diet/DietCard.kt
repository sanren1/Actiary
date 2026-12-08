package com.actiary.ui.diet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.actiary.R
import com.actiary.data.appearance.UiStyle
import com.actiary.data.db.DietEntryEntity
import com.actiary.domain.DIET_UNIT_SERVING
import com.actiary.p5.P5ShapeVariant
import com.actiary.p5.p5Surface
import com.actiary.theme.LocalP5Tokens
import com.actiary.theme.LocalThemeTokens
import com.actiary.theme.LocalUiStyle
import com.actiary.theme.asColor
import java.text.NumberFormat
import java.util.Locale

internal data class DietCardSummary(val total: Int, val lines: List<DietEntryEntity>, val more: Int)

internal fun dietCardSummary(entries: List<DietEntryEntity>, maxLines: Int = 4): DietCardSummary =
    DietCardSummary(entries.sumOf { it.calories }, entries.take(maxLines), (entries.size - maxLines).coerceAtLeast(0))

internal fun formatKcal(value: Int, locale: Locale): String = NumberFormat.getIntegerInstance(locale).format(value)

internal fun formatAmount(amount: Float): String {
    val r = Math.round(amount * 10) / 10f
    return if (r % 1f == 0f) r.toInt().toString() else r.toString()
}

/** "150g" / "1.5 份"; null when the entry has no portion. */
@Composable
internal fun portionLabel(amount: Float?, unit: String?): String? {
    if (amount == null || unit == null) return null
    val a = formatAmount(amount)
    return if (unit == DIET_UNIT_SERVING) "$a ${stringResource(R.string.diet_unit_serving)}" else "$a$unit"
}

@Composable
internal fun DietCard(
    entries: List<DietEntryEntity>,
    goal: Int?,
    locale: Locale,
    modifier: Modifier = Modifier,
    onClickModifier: Modifier = Modifier,
) {
    val t = LocalThemeTokens.current
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current
    val primary = t.neutrals.textPrimary.asColor()
    val secondary = t.neutrals.textSecondary.asColor()
    val summary = dietCardSummary(entries)
    val unit = stringResource(R.string.diet_kcal_unit)
    // An empty day shows no total: 0 would read as a logged value.
    val total = when {
        entries.isEmpty() -> null
        goal != null -> "${formatKcal(summary.total, locale)} / ${formatKcal(goal, locale)} $unit"
        else -> "${formatKcal(summary.total, locale)} $unit"
    }
    val p5Stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
    val p5SubSurface = if (t.dark) p5.canvas.asColor() else t.neutrals.surfaceMuted.asColor()
    val p5SubStroke = if (t.dark) p5.strokeLight.asColor().copy(alpha = 0.45f) else p5.strokeDark.asColor()
    val containerModifier = if (isP5) {
        modifier
            .fillMaxWidth()
            .p5Surface(
                variant = P5ShapeVariant.CARD,
                fillColor = p5SubSurface,
                strokeColor = p5SubStroke,
                shadowColor = Color.Transparent,
                strokeWidth = 1.5.dp,
                shadowOffset = DpOffset.Zero,
            )
            .then(onClickModifier)
            .padding(12.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(t.neutrals.surface.asColor().copy(alpha = 0.72f))
            .then(onClickModifier)
            .padding(12.dp)
    }
    Column(containerModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isP5) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .p5Surface(
                            variant = P5ShapeVariant.BADGE,
                            fillColor = p5.brandFill.asColor(),
                            strokeColor = p5Stroke,
                            shadowColor = p5.strokeDark.asColor(),
                            strokeWidth = 1.5.dp,
                            shadowOffset = DpOffset(2.dp, 2.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Restaurant, null, Modifier.size(16.dp), tint = p5.onBrandFill.asColor())
                    BasicText(
                        stringResource(R.string.diet_title),
                        Modifier.semantics { heading() },
                        style = TextStyle(p5.onBrandFill.asColor(), 14.sp, FontWeight.Black),
                    )
                }
                if (total != null) BasicText(total, style = TextStyle(primary, 14.sp, FontWeight.Black))
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Restaurant, null, Modifier.size(18.dp), tint = primary)
                BasicText(
                    stringResource(R.string.diet_title),
                    Modifier.weight(1f).semantics { heading() },
                    style = TextStyle(primary, 15.sp, FontWeight.SemiBold),
                )
                if (total != null) BasicText(total, style = TextStyle(primary, 15.sp, FontWeight.Medium))
            }
        }
        if (entries.isEmpty()) {
            BasicText(stringResource(R.string.records_none), style = TextStyle(secondary, 14.sp))
        } else {
            summary.lines.forEach { e ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(
                        e.foodName, Modifier.weight(1f),
                        style = TextStyle(primary, 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        listOfNotNull(portionLabel(e.amount, e.unit), "${formatKcal(e.calories, locale)} $unit").joinToString(" · "),
                        style = TextStyle(secondary, 14.sp), maxLines = 1,
                    )
                }
            }
            if (summary.more > 0) {
                BasicText(stringResource(R.string.diet_more_items, summary.more), style = TextStyle(secondary, 13.sp))
            }
        }
    }
}
