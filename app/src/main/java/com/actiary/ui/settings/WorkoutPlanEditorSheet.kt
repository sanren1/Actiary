package com.actiary.ui.settings

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.actiary.R
import com.actiary.data.PlanItemInput
import com.actiary.data.StrengthRepository
import com.actiary.data.appearance.UiStyle
import com.actiary.data.db.StrengthExerciseEntity
import com.actiary.data.db.WorkoutPlanWithItems
import com.actiary.domain.formatWeightKg
import com.actiary.domain.parseWeightKg
import com.actiary.glass.GlassDialog
import com.actiary.glass.GlassSheet
import com.actiary.glass.overlayPresent
import com.actiary.glass.rememberOverlayVisibility
import com.actiary.theme.LocalP5Tokens
import com.actiary.theme.LocalThemeTokens
import com.actiary.theme.LocalUiStyle
import com.actiary.theme.asColor
import com.actiary.ui.common.exerciseDisplayName
import com.actiary.ui.common.isChineseLocale
import com.actiary.ui.common.workoutPlanLabel
import com.actiary.ui.record.CompactStrengthField
import com.actiary.ui.record.CompactStrengthStepperField
import com.actiary.ui.record.CustomExerciseDialog
import com.actiary.ui.record.ExerciseDetailSheet
import com.actiary.ui.record.ExerciseHistorySheet
import com.actiary.ui.record.ExercisePickerSheet
import com.actiary.ui.record.StrengthRowActionButtons
import com.actiary.ui.record.parseStrengthReps
import com.actiary.ui.record.parseStrengthSets
import com.actiary.ui.record.sanitizeStrengthReps
import com.actiary.ui.record.sanitizeStrengthSets
import com.actiary.ui.record.stepStrengthReps
import com.actiary.ui.record.stepStrengthSets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Stable
internal class WorkoutPlansOverlayState {
    var editingPlanOpen by mutableStateOf(false)
    var editingPlan by mutableStateOf<WorkoutPlanWithItems?>(null)
    var pendingPlanDelete by mutableStateOf<WorkoutPlanWithItems?>(null)
    var pickerOpen by mutableStateOf(false)
    var pickerPresent by mutableStateOf(false)
    var pickedBatch by mutableStateOf<Pair<Int, List<StrengthExerciseEntity>>?>(null)
    var customExerciseOpen by mutableStateOf(false)
    var editingExercise by mutableStateOf<StrengthExerciseEntity?>(null)
    var detailExerciseId by mutableStateOf<Long?>(null)
    var detailOpen by mutableStateOf(false)
    var detailPresent by mutableStateOf(false)
    private var pendingEditExercise by mutableStateOf<StrengthExerciseEntity?>(null)
    var historyExerciseId by mutableStateOf<Long?>(null)
    var historyOpen by mutableStateOf(false)
    var historyPresent by mutableStateOf(false)
    private var pickSeq = 0

    fun hasVisibleOverlay(
        deleteVisibility: MutableTransitionState<Boolean>,
        customExerciseVisibility: MutableTransitionState<Boolean>,
    ): Boolean =
        editingPlanOpen ||
            pendingPlanDelete != null ||
            pickerOpen ||
            pickerPresent ||
            customExerciseOpen ||
            detailOpen ||
            detailPresent ||
            historyOpen ||
            historyPresent ||
            deleteVisibility.overlayPresent ||
            customExerciseVisibility.overlayPresent

    fun openNewPlan() {
        editingPlan = null
        pickedBatch = null
        editingPlanOpen = true
    }

    fun openEditPlan(plan: WorkoutPlanWithItems) {
        editingPlan = plan
        pickedBatch = null
        editingPlanOpen = true
    }

    fun closePlanEditor() {
        editingPlanOpen = false
        editingPlan = null
        pickerOpen = false
        pickerPresent = false
        pickedBatch = null
    }

    fun requestDeletePlan(plan: WorkoutPlanWithItems) {
        pendingPlanDelete = plan
    }

    fun dismissDeletePlan() {
        pendingPlanDelete = null
    }

    fun openPicker() {
        pickerOpen = true
        pickerPresent = true
    }

    fun closePicker() {
        pickerOpen = false
    }

    fun onPickerExited() {
        if (!pickerOpen) pickerPresent = false
    }

    fun appendPickedExercises(exercises: List<StrengthExerciseEntity>) {
        pickedBatch = (++pickSeq) to exercises
        pickerOpen = false
    }

    fun consumePickedBatch() {
        pickedBatch = null
    }

    fun openNewExercise() {
        editingExercise = null
        customExerciseOpen = true
    }

    fun openEditExercise(exercise: StrengthExerciseEntity) {
        editingExercise = exercise
        customExerciseOpen = true
    }

    fun closeExerciseDialog() {
        customExerciseOpen = false
        editingExercise = null
    }

    fun openExerciseDetail(exercise: StrengthExerciseEntity) {
        pendingEditExercise = null
        detailExerciseId = exercise.id
        detailOpen = true
        detailPresent = true
    }

    fun closeExerciseDetail() {
        detailOpen = false
    }

    fun editFromExerciseDetail(exercise: StrengthExerciseEntity) {
        pendingEditExercise = exercise
        detailOpen = false
    }

    fun onExerciseDetailExited() {
        if (!detailOpen) {
            detailPresent = false
            detailExerciseId = null
            val pending = pendingEditExercise
            if (pending != null) {
                pendingEditExercise = null
                openEditExercise(pending)
            }
        }
    }

    fun openExerciseHistory(exercise: StrengthExerciseEntity) {
        historyExerciseId = exercise.id
        historyOpen = true
        historyPresent = true
    }

    fun closeExerciseHistory() {
        historyOpen = false
    }

    fun onExerciseHistoryExited() {
        if (!historyOpen) {
            historyPresent = false
            historyExerciseId = null
        }
    }
}

@Composable
internal fun WorkoutPlansOverlays(
    repository: StrengthRepository,
    state: WorkoutPlansOverlayState,
    deleteVisibility: MutableTransitionState<Boolean> = rememberOverlayVisibility(state.pendingPlanDelete != null),
    customExerciseVisibility: MutableTransitionState<Boolean> = rememberOverlayVisibility(state.customExerciseOpen),
) {
    val scope = rememberCoroutineScope()
    val isChinese = isChineseLocale()
    val activeExercises by repository.activeExercises.collectAsStateWithLifecycle(emptyList())
    val allExercises by repository.allExercises.collectAsStateWithLifecycle(emptyList())
    val liveDetailExercise = remember(allExercises, state.detailExerciseId) {
        state.detailExerciseId?.let { id -> allExercises.firstOrNull { it.id == id } }
    }
    val liveHistoryExercise = remember(allExercises, state.historyExerciseId) {
        state.historyExerciseId?.let { id -> allExercises.firstOrNull { it.id == id } }
    }

    if (state.editingPlanOpen) {
        PlanEditorSheet(
            editingPlan = state.editingPlan,
            allExercises = allExercises,
            repository = repository,
            covered = state.pickerOpen || state.pickerPresent,
            pickedBatch = state.pickedBatch,
            onConsumePickedBatch = state::consumePickedBatch,
            onRequestPickExercises = state::openPicker,
            onDismiss = state::closePlanEditor,
        )
    }

    ExercisePickerSheet(
        visible = state.pickerOpen,
        exercises = activeExercises,
        onCreateCustomExercise = { name, region, primaryMask, secondaryMask, defaultSets, defaultReps, isTimed, tracksWeight ->
            repository.addCustomExercise(
                name = name,
                region = region,
                primaryMuscleMask = primaryMask,
                secondaryMuscleMask = secondaryMask,
                defaultSets = defaultSets,
                defaultReps = defaultReps,
                isTimed = isTimed,
                tracksWeight = tracksWeight,
            )
        },
        onConfirm = state::appendPickedExercises,
        onDismiss = state::closePicker,
        onExited = state::onPickerExited,
    )

    val pendingPlan = state.pendingPlanDelete
    val pendingName = pendingPlan?.let { workoutPlanLabel(it.plan) }.orEmpty()
    GlassDialog(
        visible = pendingPlan != null,
        text = stringResource(R.string.strength_plan_delete_confirm, pendingName),
        confirm = stringResource(R.string.custom_type_delete),
        dismiss = stringResource(R.string.record_cancel),
        onConfirm = {
            val target = state.pendingPlanDelete
            state.dismissDeletePlan()
            if (target != null) {
                scope.launch { repository.deletePlan(target.plan.id) }
            }
        },
        onDismiss = state::dismissDeletePlan,
        visibility = deleteVisibility,
    )

    ExerciseDetailSheet(
        visible = state.detailOpen && liveDetailExercise != null,
        exercise = liveDetailExercise,
        onEdit = { liveDetailExercise?.let(state::editFromExerciseDetail) },
        onDismiss = state::closeExerciseDetail,
        onExited = state::onExerciseDetailExited,
    )

    ExerciseHistorySheet(
        visible = state.historyOpen && liveHistoryExercise != null,
        exercise = liveHistoryExercise,
        strengthRepository = repository,
        onDismiss = state::closeExerciseHistory,
        onExited = state::onExerciseHistoryExited,
    )

    CustomExerciseDialog(
        visible = state.customExerciseOpen,
        editingExercise = state.editingExercise,
        visibility = customExerciseVisibility,
        onSave = { name, region, primaryMask, secondaryMask, defaultSets, defaultReps, isTimed, tracksWeight ->
            val target = state.editingExercise
            if (target == null) {
                repository.addCustomExercise(
                    name = name,
                    region = region,
                    primaryMuscleMask = primaryMask,
                    secondaryMuscleMask = secondaryMask,
                    defaultSets = defaultSets,
                    defaultReps = defaultReps,
                    isTimed = isTimed,
                    tracksWeight = tracksWeight,
                )
            } else {
                repository.updateExercise(
                    id = target.id,
                    name = name,
                    isChinese = isChinese,
                    region = region,
                    primaryMuscleMask = primaryMask,
                    secondaryMuscleMask = secondaryMask,
                    defaultSets = defaultSets,
                    defaultReps = defaultReps,
                    isTimed = isTimed,
                    tracksWeight = tracksWeight,
                )
            }
            state.closeExerciseDialog()
        },
        onResetDefault = if (state.editingExercise?.builtinKey != null) {
            {
                val target = state.editingExercise
                if (target != null) {
                    repository.resetBuiltinExercise(target.id)
                }
                state.closeExerciseDialog()
            }
        } else {
            null
        },
        onDismiss = state::closeExerciseDialog,
    )
}

private data class DraftPlanItem(
    val key: Long,
    val exerciseId: Long,
    val setsText: String,
    val repsText: String,
    val weightText: String,
)

@Composable
private fun PlanEditorSheet(
    editingPlan: WorkoutPlanWithItems?,
    allExercises: List<StrengthExerciseEntity>,
    repository: StrengthRepository,
    covered: Boolean,
    pickedBatch: Pair<Int, List<StrengthExerciseEntity>>?,
    onConsumePickedBatch: () -> Unit,
    onRequestPickExercises: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = LocalThemeTokens.current
    val n = t.neutrals
    val a = t.accent
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val isChinese = isChineseLocale()
    val title = stringResource(
        if (editingPlan == null) R.string.strength_plan_new else R.string.strength_plan_edit,
    )
    val initialName = editingPlan?.let { workoutPlanLabel(it.plan) }.orEmpty()
    val builtinDefaultName = editingPlan?.plan?.takeIf { it.builtinKey != null }?.let {
        workoutPlanLabel(it.copy(name = null))
    }
    val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }

    var visible by remember { mutableStateOf(true) }
    var planName by remember(editingPlan?.plan?.id) { mutableStateOf(initialName) }
    var nextKey by remember(editingPlan?.plan?.id) { mutableLongStateOf(0L) }
    val draftItems = remember(editingPlan?.plan?.id) {
        mutableStateListOf<DraftPlanItem>().apply {
            val initial = editingPlan?.items?.sortedBy { it.sortOrder }.orEmpty()
            initial.forEachIndexed { index, item ->
                add(
                    DraftPlanItem(
                        key = index.toLong(),
                        exerciseId = item.exerciseId,
                        setsText = item.defaultSets.toString(),
                        repsText = item.defaultReps.toString(),
                        weightText = item.defaultWeightKg?.let(::formatWeightKg).orEmpty(),
                    ),
                )
            }
            nextKey = initial.size.toLong()
        }
    }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    LaunchedEffect(pickedBatch?.first) {
        val batch = pickedBatch ?: return@LaunchedEffect
        batch.second.forEach { ex ->
            draftItems.add(
                DraftPlanItem(
                    key = nextKey++,
                    exerciseId = ex.id,
                    setsText = ex.defaultSets.toString(),
                    repsText = ex.defaultReps.toString(),
                    weightText = "",
                ),
            )
        }
        onConsumePickedBatch()
    }

    fun close(): Boolean {
        if (saving) return false
        focus.clearFocus()
        visible = false
        return true
    }

    val savedName = planName.trim().takeUnless { builtinDefaultName != null && (it.isEmpty() || it == builtinDefaultName) }
    val canSave = !saving && (planName.trim().isNotEmpty() || builtinDefaultName != null)

    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current
    val p5Stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
    val sheetPrimary = n.textPrimary.asColor()
    val sheetSecondary = n.textSecondary.asColor()
    val sheetAccent = a.accentAction.asColor()

    GlassSheet(
        visible = visible,
        onRequestClose = ::close,
        onExited = onDismiss,
        title = title,
        covered = covered,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    title,
                    Modifier.weight(1f).semantics { heading() },
                    style = TextStyle(sheetPrimary, 20.sp, if (isP5) FontWeight.Black else FontWeight.SemiBold),
                )
                TextButton(
                    onClick = { close() },
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(contentColor = sheetSecondary),
                ) {
                    Text(stringResource(R.string.record_cancel), fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal)
                }
            }

            val nameHint = stringResource(R.string.strength_plan_name_hint)
            val fieldShape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(12.dp)
            val fieldBg = if (isP5 && t.dark) Color(0xFF1F1F24) else n.surfaceMuted.asColor()
            val fieldBorder = if (isP5) Modifier.border(2.dp, p5Stroke, fieldShape) else Modifier
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(fieldShape)
                    .background(fieldBg, fieldShape)
                    .then(fieldBorder)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (planName.isEmpty()) {
                    BasicText(nameHint, style = TextStyle(sheetSecondary, 16.sp))
                }
                BasicTextField(
                    value = planName,
                    onValueChange = {
                        planName = it
                        saveFailed = false
                    },
                    enabled = !saving,
                    singleLine = true,
                    textStyle = TextStyle(sheetPrimary, 16.sp),
                    cursorBrush = SolidColor(sheetAccent),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = nameHint },
                )
            }

            val showReorder = draftItems.size > 1
            draftItems.forEachIndexed { index, item ->
                key(item.key) {
                    val exercise = exerciseMap[item.exerciseId]
                    val name = exercise?.let { exerciseDisplayName(it, isChinese) }.orEmpty()
                    DraftPlanItemRow(
                        name = name,
                        isTimed = exercise?.isTimed == true,
                        tracksWeight = exercise?.tracksWeight != false,
                        item = item,
                        showReorder = showReorder,
                        canMoveUp = index > 0,
                        canMoveDown = index < draftItems.lastIndex,
                        enabled = !saving,
                        onUpdate = { updated -> draftItems[index] = updated },
                        onMoveUp = {
                            if (index > 0) {
                                val removed = draftItems.removeAt(index)
                                draftItems.add(index - 1, removed)
                            }
                        },
                        onMoveDown = {
                            if (index < draftItems.lastIndex) {
                                val removed = draftItems.removeAt(index)
                                draftItems.add(index + 1, removed)
                            }
                        },
                        onRemove = { draftItems.removeAt(index) },
                    )
                }
            }

            val btnShape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(12.dp)
            val addBtnBg = if (isP5 && t.dark) Color(0xFF1F1F24) else n.surfaceMuted.asColor()
            val addBtnBorder = if (isP5) Modifier.border(2.dp, sheetAccent, btnShape) else Modifier
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(btnShape)
                    .background(addBtnBg, btnShape)
                    .then(addBtnBorder)
                    .clickable(enabled = !saving, role = Role.Button) {
                        focus.clearFocus()
                        onRequestPickExercises()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp), tint = sheetAccent)
                BasicText(
                    stringResource(R.string.strength_add_exercise),
                    style = TextStyle(sheetAccent, 15.sp, if (isP5) FontWeight.Bold else FontWeight.Medium),
                )
            }

            if (saveFailed) {
                BasicText(
                    stringResource(R.string.record_save_failed),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = TextStyle(sheetPrimary, 14.sp),
                )
            }

            val saveBtnBg = if (isP5) {
                if (canSave) p5.brandFill.asColor() else if (t.dark) Color(0xFF26262C) else n.surfaceMuted.asColor()
            } else {
                if (canSave) a.accentAction.asColor() else n.surfaceMuted.asColor()
            }
            val saveBtnBorder = if (isP5) {
                Modifier.border(
                    2.dp,
                    if (canSave) p5Stroke else p5Stroke.copy(alpha = 0.35f),
                    btnShape,
                )
            } else {
                Modifier
            }
            val saveBtnText = if (isP5) {
                if (canSave) p5.onBrandFill.asColor() else n.textSecondary.asColor()
            } else {
                if (canSave) a.onAccentAction.asColor() else n.textSecondary.asColor()
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(btnShape)
                    .background(saveBtnBg, btnShape)
                    .then(saveBtnBorder)
                    .clickable(enabled = canSave, role = Role.Button) {
                        focus.clearFocus()
                        saving = true
                        saveFailed = false
                        val inputs = draftItems.map { item ->
                            val ex = exerciseMap[item.exerciseId]
                            val fallbackReps = if (ex?.isTimed == true) 60 else 10
                            val tracksWeight = ex?.tracksWeight != false
                            PlanItemInput(
                                exerciseId = item.exerciseId,
                                defaultSets = (item.setsText.toIntOrNull() ?: 4).coerceIn(1, 99),
                                defaultReps = (item.repsText.toIntOrNull() ?: fallbackReps).coerceIn(1, 999),
                                defaultWeightKg = if (tracksWeight) parseWeightKg(item.weightText) else null,
                            )
                        }
                        scope.launch {
                            try {
                                if (editingPlan == null) {
                                    repository.createPlan(planName, inputs)
                                } else {
                                    repository.updatePlan(editingPlan.plan.id, savedName, inputs)
                                }
                                saving = false
                                visible = false
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                saving = false
                                saveFailed = true
                            }
                        }
                    }
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    stringResource(R.string.record_save),
                    style = TextStyle(
                        color = saveBtnText,
                        fontSize = 16.sp,
                        fontWeight = if (isP5) FontWeight.Black else FontWeight.Medium,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DraftPlanItemRow(
    name: String,
    isTimed: Boolean,
    tracksWeight: Boolean,
    item: DraftPlanItem,
    showReorder: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    enabled: Boolean,
    onUpdate: (DraftPlanItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val t = LocalThemeTokens.current
    val n = t.neutrals
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current
    val shape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(12.dp)
    val cardBg = if (isP5) {
        if (t.dark) Color(0xFF1B1B20) else p5.lightCard.asColor()
    } else {
        n.surface.asColor()
    }
    val cardBorder = if (isP5) {
        Modifier.border(2.dp, if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor(), shape)
    } else {
        Modifier
    }
    val currentSets = parseStrengthSets(item.setsText) ?: 4
    val fallbackReps = if (isTimed) 60 else 10
    val currentReps = parseStrengthReps(item.repsText) ?: fallbackReps
    val minReps = if (isTimed) 5 else 1
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg, shape)
            .then(cardBorder)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicText(
                name,
                Modifier.weight(1f),
                style = TextStyle(n.textPrimary.asColor(), 15.sp, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            StrengthRowActionButtons(
                showReorder = showReorder,
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                enabled = enabled,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onRemove = onRemove,
                removeContentDescription = stringResource(R.string.custom_type_delete_named, name),
            )
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CompactStrengthStepperField(
                value = item.setsText,
                suffix = stringResource(R.string.strength_sets_label),
                placeholder = "4",
                enabled = enabled,
                canDecrease = currentSets > 1,
                canIncrease = currentSets < 99,
                onValueChange = { raw -> onUpdate(item.copy(setsText = sanitizeStrengthSets(raw))) },
                onDecrease = {
                    val next = stepStrengthSets(currentSets, -1)
                    onUpdate(item.copy(setsText = next.toString()))
                },
                onIncrease = {
                    val next = stepStrengthSets(currentSets, 1)
                    onUpdate(item.copy(setsText = next.toString()))
                },
                modifier = Modifier.weight(1f),
            )
            BasicText(
                "×",
                style = TextStyle(n.textSecondary.asColor(), 14.sp, FontWeight.Medium),
            )
            CompactStrengthStepperField(
                value = item.repsText,
                suffix = stringResource(if (isTimed) R.string.strength_secs_label else R.string.strength_reps_label),
                placeholder = if (isTimed) "60" else "10",
                enabled = enabled,
                canDecrease = currentReps > minReps,
                canIncrease = currentReps < 999,
                onValueChange = { raw -> onUpdate(item.copy(repsText = sanitizeStrengthReps(raw))) },
                onDecrease = {
                    val next = stepStrengthReps(currentReps, -1, isTimed)
                    onUpdate(item.copy(repsText = next.toString()))
                },
                onIncrease = {
                    val next = stepStrengthReps(currentReps, 1, isTimed)
                    onUpdate(item.copy(repsText = next.toString()))
                },
                modifier = Modifier.weight(1f),
            )
        }

        if (tracksWeight) {
            val weightUnit = stringResource(R.string.strength_weight_unit)
            CompactStrengthField(
                value = item.weightText,
                suffix = if (item.weightText.isEmpty()) "" else weightUnit,
                placeholder = stringResource(R.string.strength_weight_optional),
                keyboardType = KeyboardType.Decimal,
                enabled = enabled,
                onValueChange = { raw -> onUpdate(item.copy(weightText = filterDecimalWeight(raw))) },
                modifier = Modifier.fillMaxWidth(),
                contentDescription = weightUnit,
            )
        }
    }
}

private fun filterDecimalWeight(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    var decimals = 0
    for (ch in raw) {
        if (ch.isDigit()) {
            if (hasDot) {
                if (decimals >= 1) continue
                decimals++
            }
            sb.append(ch)
        } else if (ch == '.' && !hasDot && sb.isNotEmpty()) {
            hasDot = true
            sb.append(ch)
        }
        if (sb.length >= 6) break
    }
    return sb.toString()
}
