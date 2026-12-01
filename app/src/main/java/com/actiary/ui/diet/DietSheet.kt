package com.actiary.ui.diet

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.actiary.R
import com.actiary.data.DietRepository
import com.actiary.data.appearance.UiStyle
import com.actiary.data.db.DietEntryEntity
import com.actiary.data.db.DietHistoryRow
import com.actiary.data.diet.BuiltinFoodCatalog
import com.actiary.data.diet.OpenFoodFactsClient
import com.actiary.domain.DIET_UNIT_GRAM
import com.actiary.domain.DIET_UNIT_SERVING
import com.actiary.domain.FoodCandidate
import com.actiary.domain.FoodSource
import com.actiary.domain.portionCalories
import com.actiary.domain.searchLocalFoods
import com.actiary.domain.shouldSearchOnline
import com.actiary.glass.GlassSheet
import com.actiary.glass.LocalGlassProfile
import com.actiary.p5.P5ShapeVariant
import com.actiary.p5.p5Surface
import com.actiary.theme.LocalP5Tokens
import com.actiary.theme.LocalThemeTokens
import com.actiary.theme.LocalUiStyle
import com.actiary.theme.asColor
import com.actiary.ui.common.isChineseLocale
import com.actiary.ui.record.NumberField
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class OnlineState { Idle, Searching, Results, Failed }

/** Portion editor state; [entry] is the row being edited, null for a new one. Portion mode = unit and kcalPerUnit set. */
internal data class PortionDraft(
    val entry: DietEntryEntity?,
    val name: String,
    val amountText: String,
    val unit: String?,
    val kcalPerUnit: Float?,
    val servingGrams: Float?,
    val kcalText: String,
) {
    val portion get() = unit != null && kcalPerUnit != null

    /** Portion mode also needs an amount that parses to > 0, otherwise the portion would be dropped silently. */
    val canCommit get() = name.isNotBlank() && kcalText.toIntOrNull() != null &&
        (!portion || (amountText.toFloatOrNull() ?: 0f) > 0f)

    fun withAmount(text: String): PortionDraft {
        val a = text.toFloatOrNull()
        val per = kcalPerUnit
        return copy(amountText = text, kcalText = if (a != null && per != null) portionCalories(a, per).toString() else kcalText)
    }

    fun toggledUnit(): PortionDraft {
        val sg = servingGrams ?: return this
        val per = kcalPerUnit ?: return this
        return if (unit == DIET_UNIT_SERVING) copy(unit = DIET_UNIT_GRAM, kcalPerUnit = per / sg).withAmount(formatAmount(sg))
        else copy(unit = DIET_UNIT_SERVING, kcalPerUnit = per * sg).withAmount("1")
    }
}

private fun FoodCandidate.toDraft() = PortionDraft(
    null, name, amount?.let(::formatAmount).orEmpty(), unit, kcalPerUnit, servingGrams, calories.toString(),
)

private fun DietEntryEntity.toDraft() = PortionDraft(
    this, foodName, amount?.let(::formatAmount).orEmpty(), unit, kcalPerUnit, null, calories.toString(),
)

private fun DietHistoryRow.toCandidate() = FoodCandidate(foodName, calories, amount, unit, kcalPerUnit, FoodSource.HISTORY)

@Composable
private fun Modifier.dietSurface(selected: Boolean = false, radius: Dp = 12.dp): Modifier {
    val t = LocalThemeTokens.current
    val p5 = LocalP5Tokens.current
    val stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
    if (LocalUiStyle.current == UiStyle.PERSONA_5) {
        return if (selected) {
            p5Surface(P5ShapeVariant.BADGE, p5.brandFill.asColor(), stroke, p5.strokeDark.asColor(), 1.5.dp, DpOffset(2.dp, 2.dp))
        } else {
            val shape = RoundedCornerShape(2.dp)
            clip(shape).background(t.neutrals.surface.asColor())
                .border(1.5.dp, stroke.copy(alpha = if (t.dark) 0.55f else 0.85f), shape)
        }
    }
    val shape = RoundedCornerShape(radius)
    return clip(shape)
        .background(if (selected) t.accent.accentSubtle.asColor() else t.neutrals.surfaceMuted.asColor())
        .then(if (selected) Modifier.border(1.dp, t.accent.accentStroke.asColor(), shape) else Modifier)
}

@Composable
private fun contentColor(selected: Boolean): Color {
    val t = LocalThemeTokens.current
    return if (selected && LocalUiStyle.current == UiStyle.PERSONA_5) LocalP5Tokens.current.onBrandFill.asColor()
    else t.neutrals.textPrimary.asColor()
}

/** Compact pill with a 48dp touch target; [onLongClick] is optional. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Pill(
    label: String,
    selected: Boolean = false,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    Box(
        Modifier.heightIn(min = 48.dp).combinedClickable(role = Role.Button, onLongClickLabel = onLongClickLabel, onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.dietSurface(selected, radius = 18.dp).padding(horizontal = 12.dp, vertical = 7.dp)) {
            BasicText(
                label, Modifier.widthIn(max = 200.dp),
                style = TextStyle(contentColor(selected), 14.sp, if (isP5) FontWeight.Bold else FontWeight.Medium),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrimaryButton(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalThemeTokens.current
    val p5 = LocalP5Tokens.current
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    Box(
        modifier.heightIn(min = 48.dp).alpha(if (enabled) 1f else 0.5f)
            .then(
                if (isP5) {
                    Modifier.p5Surface(
                        P5ShapeVariant.PILL, p5.brandFill.asColor(),
                        if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor(),
                        p5.strokeDark.asColor(), 2.dp, DpOffset(3.dp, 3.dp),
                    )
                } else {
                    Modifier.clip(RoundedCornerShape(50)).background(t.accent.accentAction.asColor())
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label, Modifier.padding(horizontal = 16.dp),
            style = TextStyle(
                if (isP5) p5.onBrandFill.asColor() else t.accent.onAccentAction.asColor(),
                16.sp, if (isP5) FontWeight.Black else FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun IconTap(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(20.dp), tint = LocalThemeTokens.current.neutrals.textSecondary.asColor())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortionEditor(draft: PortionDraft, onChange: (PortionDraft) -> Unit, onCommit: () -> Unit, onCancel: () -> Unit) {
    val n = LocalThemeTokens.current.neutrals
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val kcalUnit = stringResource(R.string.diet_kcal_unit)
    val unitLabel = if (draft.unit == DIET_UNIT_SERVING) stringResource(R.string.diet_unit_serving) else draft.unit.orEmpty()
    Column(
        Modifier.fillMaxWidth().dietSurface().padding(start = 12.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                draft.name, Modifier.weight(1f),
                style = TextStyle(n.textPrimary.asColor(), 16.sp, if (isP5) FontWeight.Black else FontWeight.SemiBold),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            IconTap(Icons.Outlined.Close, stringResource(R.string.overlay_close), onCancel)
        }
        Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                if (draft.portion) {
                    NumberField("${stringResource(R.string.diet_amount)} ($unitLabel)", draft.amountText, Modifier.weight(1f), KeyboardType.Decimal) {
                        onChange(draft.withAmount(it.filter { c -> c.isDigit() || c == '.' }.take(6)))
                    }
                } else {
                    NumberField(stringResource(R.string.diet_name), draft.name, Modifier.weight(1f), KeyboardType.Text) {
                        onChange(draft.copy(name = it))
                    }
                }
                NumberField(kcalUnit, draft.kcalText, Modifier.weight(1f), KeyboardType.Number) {
                    onChange(draft.copy(kcalText = it.filter(Char::isDigit).take(5)))
                }
            }
            if (draft.portion) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val steps = if (draft.unit == DIET_UNIT_SERVING) listOf(0.5f, 1f, 1.5f, 2f) else listOf(50f, 100f, 150f, 200f)
                    steps.forEach { s ->
                        Pill(formatAmount(s), selected = draft.amountText.toFloatOrNull() == s) { onChange(draft.withAmount(formatAmount(s))) }
                    }
                    if (draft.servingGrams != null) {
                        Pill(if (draft.unit == DIET_UNIT_SERVING) DIET_UNIT_GRAM else stringResource(R.string.diet_unit_serving)) {
                            onChange(draft.toggledUnit())
                        }
                    }
                }
            }
            PrimaryButton(
                stringResource(if (draft.entry == null) R.string.diet_add else R.string.diet_update),
                draft.canCommit, Modifier.fillMaxWidth(), onCommit,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DietSheet(
    date: LocalDate,
    repository: DietRepository,
    builtinFoods: BuiltinFoodCatalog,
    versionName: String,
    goal: Int?,
    onDismiss: () -> Unit,
) {
    val t = LocalThemeTokens.current
    val p5 = LocalP5Tokens.current
    val profile = LocalGlassProfile.current
    val primary = t.neutrals.textPrimary.asColor()
    val secondary = t.neutrals.textSecondary.asColor()
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val locale = LocalConfiguration.current.locales[0]
    val density = LocalDensity.current
    val chinese = isChineseLocale()
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var visible by rememberSaveable { mutableStateOf(true) }
    var manualName by rememberSaveable { mutableStateOf("") }
    var manualKcal by rememberSaveable { mutableStateOf("") }
    var showSuggestions by remember { mutableStateOf(false) }
    var nameWidthPx by remember { mutableIntStateOf(0) }
    var anchorHeightPx by remember { mutableIntStateOf(0) }
    var editor by remember { mutableStateOf<PortionDraft?>(null) }
    var history by remember { mutableStateOf(emptyList<DietHistoryRow>()) }
    var online by remember { mutableStateOf(emptyList<FoodCandidate>()) }
    var onlineState by remember { mutableStateOf(OnlineState.Idle) }
    val entries by remember(repository, date) { repository.observeDay(date) }.collectAsState(emptyList())
    LaunchedEffect(entries) { history = repository.history(LocalDate.now()) }

    val q = manualName.trim()
    val local = remember(q, history, chinese) { searchLocalFoods(q, history, builtinFoods.all(), chinese) }
    // Restarts on every keystroke, which cancels a pending or running online search.
    LaunchedEffect(q, history) {
        online = emptyList()
        onlineState = OnlineState.Idle
        if (!shouldSearchOnline(q, local.size)) return@LaunchedEffect
        delay(500)
        onlineState = OnlineState.Searching
        online = OpenFoodFactsClient.search(q, versionName, chinese).getOrNull().orEmpty()
        onlineState = if (online.isEmpty()) OnlineState.Failed else OnlineState.Results
    }

    // Writes must finish even if the sheet is closed right after the tap.
    fun write(block: suspend () -> Unit) { scope.launch { withContext(NonCancellable) { block() } } }
    fun addCandidate(c: FoodCandidate) {
        write { repository.add(date, c.name, c.calories, c.amount, c.unit, c.kcalPerUnit) }
        manualName = ""
        manualKcal = ""
        showSuggestions = false
    }
    fun commit(d: PortionDraft) {
        val kcal = d.kcalText.toIntOrNull() ?: return
        val amount = if (d.portion) d.amountText.toFloatOrNull() else null
        val unit = if (amount != null) d.unit else null
        val per = if (amount != null) d.kcalPerUnit else null
        write {
            val e = d.entry
            if (e == null) repository.add(date, d.name, kcal, amount, unit, per)
            else repository.update(e.copy(foodName = d.name.trim(), calories = kcal, amount = amount, unit = unit, kcalPerUnit = per))
        }
        editor = null
        manualName = ""
        manualKcal = ""
        showSuggestions = false
    }
    fun pick(c: FoodCandidate) {
        showSuggestions = false
        if (c.source == FoodSource.HISTORY) {
            addCandidate(c)
        } else {
            editor = c.toDraft()
            manualName = ""
            manualKcal = ""
        }
    }

    val kcalUnit = stringResource(R.string.diet_kcal_unit)
    val adjustLabel = stringResource(R.string.diet_adjust_portion)
    val total = entries.sumOf { it.calories }
    // An empty day shows no total: 0 would read as a logged value.
    val totalText = when {
        entries.isEmpty() -> null
        goal != null -> "${formatKcal(total, locale)} / ${formatKcal(goal, locale)} $kcalUnit"
        else -> "${formatKcal(total, locale)} $kcalUnit"
    }

    GlassSheet(
        visible = visible,
        onRequestClose = { focus.clearFocus(); visible = false; true },
        onExited = onDismiss,
        title = stringResource(R.string.diet_title),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    BasicText(
                        date.format(DateTimeFormatter.ofPattern(stringResource(R.string.day_title_pattern), locale)),
                        Modifier.semantics { heading() },
                        style = TextStyle(primary, 17.sp, if (isP5) FontWeight.Black else FontWeight.SemiBold),
                    )
                    if (totalText != null) BasicText(totalText, style = TextStyle(secondary, 13.sp))
                }
                Box(
                    Modifier.widthIn(min = 64.dp).heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { focus.clearFocus(); visible = false }.padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(stringResource(R.string.diet_done), style = TextStyle(primary, 16.sp, if (isP5) FontWeight.Bold else FontWeight.Medium))
                }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { anchorHeightPx = it.size.height },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        NumberField(
                            stringResource(R.string.diet_name),
                            manualName,
                            Modifier
                                .weight(1f)
                                .onGloballyPositioned { nameWidthPx = it.size.width }
                                .onFocusChanged { if (!it.hasFocus) showSuggestions = false },
                            KeyboardType.Text,
                        ) {
                            manualName = it
                            showSuggestions = it.isNotBlank()
                        }
                        NumberField(kcalUnit, manualKcal, Modifier.weight(0.6f), KeyboardType.Number) {
                            manualKcal = it.filter(Char::isDigit).take(5)
                        }
                        PrimaryButton(stringResource(R.string.diet_add), manualName.isNotBlank() && manualKcal.toIntOrNull() != null) {
                            val name = manualName
                            val kcal = manualKcal.toInt()
                            write { repository.add(date, name, kcal) }
                            manualName = ""
                            manualKcal = ""
                            showSuggestions = false
                        }
                    }
                    val candidates = local + online
                    val showPopup = showSuggestions && q.isNotEmpty() &&
                        (candidates.isNotEmpty() || onlineState == OnlineState.Searching || onlineState == OnlineState.Failed)
                    if (showPopup && nameWidthPx > 0) {
                        val gapPx = with(density) { 6.dp.roundToPx() }
                        val nameWidthDp = with(density) { nameWidthPx.toDp() }
                        val popupWidth = (nameWidthDp + 48.dp).coerceIn(184.dp, 248.dp)
                        val menuShape = RoundedCornerShape(20.dp)
                        val popupSurfaceModifier = if (isP5) {
                            Modifier
                                .width(popupWidth)
                                .heightIn(max = 220.dp)
                                .p5Surface(
                                    P5ShapeVariant.CARD,
                                    fillColor = (if (!t.dark) p5.lightCard else p5.darkCard).asColor(),
                                    strokeColor = (if (!t.dark) p5.strokeDark else p5.strokeLight).asColor(),
                                    shadowColor = (if (!t.dark) p5.brandFill else p5.shadowColor).asColor(),
                                    strokeWidth = 2.dp,
                                    shadowOffset = DpOffset(4.dp, 4.dp),
                                )
                        } else {
                            Modifier
                                .width(popupWidth)
                                .heightIn(max = 220.dp)
                                .shadow(10.dp, menuShape)
                                .clip(menuShape)
                                .background(t.neutrals.surface.asColor().copy(alpha = if (profile.degraded) 0.98f else 0.88f))
                                .border(
                                    1.dp,
                                    if (t.dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f),
                                    menuShape,
                                )
                        }
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(0, anchorHeightPx + gapPx),
                            onDismissRequest = { showSuggestions = false },
                            properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
                        ) {
                            Box(Modifier.padding(end = if (isP5) 4.dp else 0.dp, bottom = 10.dp)) {
                                Column(
                                    popupSurfaceModifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 6.dp),
                                ) {
                                    candidates.forEach { c ->
                                        val per = c.kcalPerUnit
                                        val sub = if (c.source != FoodSource.HISTORY && c.unit == DIET_UNIT_GRAM && per != null) {
                                            "${formatKcal(Math.round(per * 100), locale)} $kcalUnit / 100g"
                                        } else {
                                            "${formatKcal(c.calories, locale)} $kcalUnit"
                                        }
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable(role = Role.Button) { pick(c) }
                                                .padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            BasicText(
                                                c.name,
                                                Modifier.weight(1f),
                                                style = TextStyle(primary, 15.sp, if (isP5) FontWeight.Bold else FontWeight.Normal),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            BasicText(sub, style = TextStyle(secondary, 13.sp), maxLines = 1)
                                        }
                                    }
                                    when (onlineState) {
                                        OnlineState.Searching -> BasicText(
                                            stringResource(R.string.diet_searching_online),
                                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            style = TextStyle(secondary, 14.sp),
                                        )
                                        OnlineState.Failed -> BasicText(
                                            stringResource(R.string.diet_search_failed),
                                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            style = TextStyle(secondary, 14.sp),
                                        )
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
                editor?.let { d -> PortionEditor(d, { editor = it }, { commit(d) }, { editor = null }) }
                if (history.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), maxLines = 3) {
                        history.forEach { h ->
                            Pill(
                                "${h.foodName} · ${formatKcal(h.calories, locale)}",
                                onLongClickLabel = adjustLabel,
                                onLongClick = { editor = h.toCandidate().toDraft() },
                            ) { addCandidate(h.toCandidate()) }
                        }
                    }
                }
                entries.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).dietSurface().padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button) { editor = e.toDraft() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BasicText(e.foodName, Modifier.weight(1f), style = TextStyle(primary, 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(
                                listOfNotNull(portionLabel(e.amount, e.unit), "${formatKcal(e.calories, locale)} $kcalUnit").joinToString(" · "),
                                style = TextStyle(secondary, 13.sp), maxLines = 1,
                            )
                        }
                        IconTap(Icons.Outlined.Delete, stringResource(R.string.diet_delete_item, e.foodName)) {
                            if (editor?.entry?.id == e.id) editor = null
                            write { repository.delete(e.id) }
                        }
                    }
                }
            }
            Box(Modifier.navigationBarsPadding().padding(bottom = 8.dp))
        }
    }
}
