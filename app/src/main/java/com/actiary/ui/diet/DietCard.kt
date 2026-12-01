package com.actiary.ui.diet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.actiary.R
import com.actiary.data.appearance.UiStyle
import com.actiary.data.db.DietEntryEntity
import com.actiary.domain.DIET_UNIT_SERVING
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
internal fun DietCard(entries: List<DietEntryEntity>, goal: Int?, locale: Locale, modifier: Modifier = Modifier) {
    val t = LocalThemeTokens.current
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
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
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(
                stringResource(R.string.diet_title),
                Modifier.weight(1f).semantics { heading() },
                style = TextStyle(primary, 16.sp, if (isP5) FontWeight.Black else FontWeight.SemiBold),
            )
            if (total != null) BasicText(total, style = TextStyle(primary, 15.sp, FontWeight.Medium))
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
