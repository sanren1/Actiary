package com.actiary.ui.record

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.actiary.R
import com.actiary.data.DietRepository
import com.actiary.data.RecordRepository
import com.actiary.data.StrengthRepository
import com.actiary.data.appearance.UiStyle
import com.actiary.data.db.DayStatus
import com.actiary.data.db.DietEntryEntity
import com.actiary.data.db.ExerciseTypeEntity
import com.actiary.data.photo.PhotoStore
import com.actiary.domain.DraftPhoto
import com.actiary.domain.FreeformFocusNote
import com.actiary.domain.FreeformFocusPart
import com.actiary.domain.MuscleActivation
import com.actiary.glass.GlassIconButton
import com.actiary.glass.GlassSheet
import com.actiary.glass.overlayPresent
import com.actiary.glass.rememberOverlayVisibility
import com.actiary.p5.P5ShapeVariant
import com.actiary.p5.p5Surface
import com.actiary.theme.LocalP5Tokens
import com.actiary.theme.LocalThemeTokens
import com.actiary.theme.LocalUiStyle
import com.actiary.theme.asColor
import com.actiary.ui.common.AnatomyBodyMap
import com.actiary.ui.common.BodyMapStyle
import com.actiary.ui.common.exerciseTypeIcon
import com.actiary.ui.common.exerciseTypeLabel
import com.actiary.ui.common.formatStrengthItemMetrics
import com.actiary.ui.common.isChineseLocale
import com.actiary.ui.common.labelRes
import com.actiary.ui.diet.formatKcal
import com.actiary.ui.diet.portionLabel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class DetailExit { DISMISS, EDIT_WORKOUT, EDIT_DIET }

@Composable
internal fun RecordDetailSheet(
    date: LocalDate,
    repository: RecordRepository,
    strengthRepository: StrengthRepository,
    photoStore: PhotoStore,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    dietRepository: DietRepository,
    dietEnabled: Boolean,
    onEditDiet: () -> Unit,
) {
    val t = LocalThemeTokens.current
    val primary = t.neutrals.textPrimary.asColor()
    val secondary = t.neutrals.textSecondary.asColor()
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val title = date.format(
        DateTimeFormatter.ofPattern(stringResource(R.string.day_accessibility_pattern), locale),
    )
    val loaded by remember(repository, strengthRepository, date) {
        combine(
            repository.observeDay(date),
            repository.allTypes,
            strengthRepository.allExercises,
        ) { day, types, exercises ->
            Triple(day, types.associateBy { it.id }, exercises.associateBy { it.id })
        }
    }.collectAsStateWithLifecycle(null)
    val dietEntries by remember(dietRepository, date, dietEnabled) {
        if (dietEnabled) dietRepository.observeDay(date) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(emptyList())
    val types = loaded?.second.orEmpty()
    val exercises = loaded?.third.orEmpty()
    val isChinese = isChineseLocale()
    val detail = loaded?.first?.let { day ->
        buildDetailModel(
            day = day,
            types = types,
            format = { format, value -> resources.getString(format, value) },
            exercises = exercises,
            isChinese = isChinese,
        )
    }
    var visible by rememberSaveable { mutableStateOf(true) }
    var exitAction by rememberSaveable { mutableStateOf(DetailExit.DISMISS) }
    var viewingPhoto by rememberSaveable { mutableStateOf<Int?>(null) }
    val photoIndex = viewingPhoto
    val photo = photoIndex?.let { detail?.photos?.getOrNull(it) }
    val photoVisibility = rememberOverlayVisibility(photo != null)
    var historyExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    var historyPresent by remember { mutableStateOf(historyOpen) }
    val historyExercise = historyExerciseId?.let { exercises[it] }

    GlassSheet(
        visible = visible,
        onRequestClose = { visible = false; true },
        onExited = {
            when (exitAction) {
                DetailExit.EDIT_WORKOUT -> onEdit()
                DetailExit.EDIT_DIET -> onEditDiet()
                DetailExit.DISMISS -> onDismiss()
            }
        },
        title = title,
        covered = photoVisibility.overlayPresent || historyOpen || historyPresent,
    ) {
        val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
        val p5 = LocalP5Tokens.current
        val p5Stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
        val p5Shadow = if (t.dark) p5.shadowColor.asColor() else p5.strokeDark.asColor()
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 560.dp).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, Modifier.weight(1f).semantics { heading() },
                    color = primary, fontSize = 20.sp, fontWeight = if (isP5) FontWeight.Black else FontWeight.SemiBold,
                )
                if (!dietEnabled) {
                    GlassIconButton(
                        Icons.Outlined.Edit, stringResource(R.string.record_detail_edit),
                        { exitAction = DetailExit.EDIT_WORKOUT; visible = false },
                        enabled = visible, glass = false,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (dietEnabled) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.detail_section_workout),
                            Modifier.weight(1f).semantics { heading() },
                            color = primary,
                            fontSize = 16.sp,
                            fontWeight = if (isP5) FontWeight.Black else FontWeight.SemiBold,
                        )
                        GlassIconButton(
                            Icons.Outlined.Edit, stringResource(R.string.record_detail_edit),
                            { exitAction = DetailExit.EDIT_WORKOUT; visible = false },
                            enabled = visible, glass = false,
                        )
                    }
                }
                if (detail != null) {
                    val rest = detail.status == DayStatus.REST
                    val statusTint = if (isP5 && !rest) p5.onBrandFill.asColor() else primary
                    Row(
                        Modifier.then(
                            if (isP5) {
                                Modifier.p5Surface(
                                    variant = P5ShapeVariant.BADGE,
                                    fillColor = if (rest) t.neutrals.surface.asColor() else p5.brandFill.asColor(),
                                    strokeColor = p5Stroke,
                                    shadowColor = p5Shadow,
                                    strokeWidth = 1.5.dp,
                                    shadowOffset = DpOffset(2.dp, 2.dp),
                                ).padding(horizontal = 10.dp, vertical = 5.dp)
                            } else {
                                Modifier
                            },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(if (rest) Icons.Outlined.Bedtime else Icons.Outlined.CheckCircle, null, Modifier.size(20.dp), tint = statusTint)
                        Text(
                            stringResource(if (rest) R.string.day_rest else R.string.day_state_logged),
                            color = statusTint,
                            fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                    val focusLabels = freeformFocusLabels()
                    val detectedFocus = remember(detail.note, focusLabels) {
                        val set = FreeformFocusNote.detectSelected(detail.note, focusLabels)
                        FreeformFocusPart.entries.filter { it in set }
                    }
                    detail.entries.forEach { entry ->
                        types[entry.typeId]?.let { type ->
                            val focus = if (type.builtinKey == "freeform" && entry.strengthItems.isEmpty()) detectedFocus else emptyList()
                            DetailSession(
                                type = type,
                                entry = entry,
                                focusParts = focus,
                                focusLabels = focusLabels,
                                onExerciseClick = { exerciseId ->
                                    if (visible && exitAction == DetailExit.DISMISS && exercises[exerciseId] != null) {
                                        historyExerciseId = exerciseId
                                        historyOpen = true
                                        historyPresent = true
                                    }
                                },
                            )
                        }
                    }
                    if (detail.empty) Text(stringResource(R.string.record_detail_empty), color = secondary)
                    if (detail.note.isNotBlank()) {
                        Column(
                            Modifier.then(
                                if (isP5) {
                                    Modifier.fillMaxWidth().p5Surface(
                                        variant = P5ShapeVariant.CARD,
                                        fillColor = t.neutrals.surface.asColor(),
                                        strokeColor = p5Stroke,
                                        shadowColor = p5Shadow,
                                        strokeWidth = 2.dp,
                                        shadowOffset = DpOffset(2.dp, 2.dp),
                                    ).padding(12.dp)
                                } else {
                                    Modifier
                                },
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                stringResource(R.string.record_note),
                                Modifier.semantics { heading() },
                                color = secondary,
                                fontSize = 14.sp,
                                fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(detail.note, color = primary, fontSize = 16.sp)
                        }
                    }
                    if (detail.photos.isNotEmpty()) {
                        DetailPhotos(detail.photos, photoStore, visible) { viewingPhoto = it }
                    }
                } else if (loaded != null) {
                    Text(stringResource(R.string.day_unrecorded), color = secondary)
                }
                if (dietEnabled) {
                    Spacer(Modifier.height(4.dp))
                    DetailDietSection(
                        entries = dietEntries,
                        locale = locale,
                        enabled = visible,
                        onEdit = { exitAction = DetailExit.EDIT_DIET; visible = false },
                    )
                }
            }
        }
    }
    PhotoViewer(
        detail?.photos.orEmpty().map { DraftPhoto.Saved(it) },
        photoIndex,
        photoStore,
        photoVisibility,
    ) {
        viewingPhoto = null
    }
    ExerciseHistorySheet(
        visible = historyOpen && historyExercise != null,
        exercise = historyExercise,
        strengthRepository = strengthRepository,
        onDismiss = { historyOpen = false },
        onExited = {
            if (!historyOpen) {
                historyPresent = false
                historyExerciseId = null
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSession(
    type: ExerciseTypeEntity,
    entry: DetailEntry,
    focusParts: List<FreeformFocusPart> = emptyList(),
    focusLabels: Map<FreeformFocusPart, String> = emptyMap(),
    onExerciseClick: (Long) -> Unit = {},
) {
    val t = LocalThemeTokens.current
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current
    val p5Stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
    val p5Shadow = if (t.dark) p5.shadowColor.asColor() else p5.strokeDark.asColor()
    val primary = t.neutrals.textPrimary.asColor()
    val secondary = t.neutrals.textSecondary.asColor()
    val accent = t.accent.accentAction.asColor()
    Column(
        Modifier.fillMaxWidth()
            .then(
                if (isP5) {
                    Modifier.p5Surface(
                        variant = P5ShapeVariant.CARD,
                        fillColor = t.neutrals.surface.asColor(),
                        strokeColor = p5Stroke,
                        shadowColor = p5Shadow,
                        strokeWidth = 2.dp,
                        shadowOffset = DpOffset(3.dp, 3.dp),
                    )
                } else {
                    Modifier.background(t.neutrals.surface.asColor(), RoundedCornerShape(12.dp))
                },
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(exerciseTypeIcon(type), null, Modifier.size(20.dp), tint = primary)
            Text(
                exerciseTypeLabel(type),
                Modifier.semantics { heading() },
                color = primary,
                fontWeight = if (isP5) FontWeight.Bold else FontWeight.Medium,
            )
        }
        if (entry.strengthItems.isNotEmpty()) {
            val primaryMuscles = remember(entry.muscleActivations) {
                entry.muscleActivations.filterValues { it == MuscleActivation.PRIMARY }.keys.toList()
            }
            val mapShape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(10.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(mapShape)
                    .background(t.neutrals.surfaceMuted.asColor())
                    .then(
                        if (isP5) {
                            Modifier.border(
                                1.5.dp,
                                p5Stroke.copy(alpha = if (t.dark) 0.55f else 0.85f),
                                mapShape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AnatomyBodyMap(
                    style = BodyMapStyle.Highlight(entry.muscleActivations),
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    showLabels = true,
                    onMuscleClick = null,
                )
                if (primaryMuscles.isNotEmpty()) {
                    val muscleText = primaryMuscles.map { stringResource(it.labelRes()) }.joinToString(" · ")
                    Text(
                        stringResource(R.string.strength_active_muscles, muscleText),
                        color = secondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val itemShape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(8.dp)
                entry.strengthItems.forEach { item ->
                    val itemMetrics = formatStrengthItemMetrics(
                        sets = item.sets,
                        reps = item.reps,
                        weightKg = item.weightKg,
                        isTimed = item.isTimed,
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .background(t.neutrals.surfaceMuted.asColor())
                            .then(
                                if (isP5) {
                                    Modifier.border(
                                        1.5.dp,
                                        p5Stroke.copy(alpha = if (t.dark) 0.55f else 0.85f),
                                        itemShape,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(enabled = item.exerciseId > 0L, role = Role.Button) {
                                onExerciseClick(item.exerciseId)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            item.name,
                            Modifier.weight(1f),
                            color = primary,
                            fontSize = 14.sp,
                            fontWeight = if (isP5) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(itemMetrics, color = secondary, fontSize = 13.sp)
                        if (item.exerciseId > 0L) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = secondary.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        } else if (focusParts.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val pillShape = RoundedCornerShape(8.dp)
                focusParts.forEach { part ->
                    Row(
                        Modifier
                            .then(
                                if (isP5) {
                                    Modifier.p5Surface(
                                        variant = P5ShapeVariant.BADGE,
                                        fillColor = p5.brandFill.asColor(),
                                        strokeColor = p5Stroke,
                                        shadowColor = Color.Transparent,
                                        strokeWidth = 1.5.dp,
                                        shadowOffset = DpOffset.Zero,
                                    )
                                } else {
                                    Modifier
                                        .clip(pillShape)
                                        .background(accent.copy(alpha = 0.14f))
                                        .border(1.dp, accent.copy(alpha = 0.45f), pillShape)
                                },
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            freeformFocusPartIcon(part),
                            null,
                            Modifier.size(16.dp),
                            tint = if (isP5) p5.onBrandFill.asColor() else accent,
                        )
                        Text(
                            focusLabels[part].orEmpty(),
                            color = if (isP5) p5.onBrandFill.asColor() else accent,
                            fontSize = 12.sp,
                            fontWeight = if (isP5) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
        entry.metrics.forEach { (label, value) ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(label), Modifier.weight(1f), color = secondary, fontSize = 14.sp)
                Text(value, color = primary, fontSize = 14.sp, fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun DetailPhotos(photos: List<String>, photoStore: PhotoStore, enabled: Boolean, onView: (Int) -> Unit) {
    val t = LocalThemeTokens.current
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current
    val p5Stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
    val photoShape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(12.dp)
    val columns = 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.record_photos), Modifier.semantics { heading() },
            color = t.neutrals.textSecondary.asColor(), fontSize = 14.sp,
            fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal,
        )
        photos.chunked(columns).forEachIndexed { row, thumbnails ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                thumbnails.forEachIndexed { column, fileName ->
                    val index = row * columns + column
                    AsyncImage(
                        photoStore.file(fileName), stringResource(R.string.day_photo, index + 1),
                        Modifier.weight(1f).aspectRatio(1f).clip(photoShape)
                            .background(t.neutrals.surfaceMuted.asColor())
                            .then(if (isP5) Modifier.border(2.dp, p5Stroke, photoShape) else Modifier)
                            .clickable(enabled = enabled, role = Role.Button) { onView(index) },
                        contentScale = ContentScale.Crop,
                    )
                }
                repeat(columns - thumbnails.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DetailDietSection(
    entries: List<DietEntryEntity>,
    locale: Locale,
    enabled: Boolean,
    onEdit: () -> Unit,
) {
    val t = LocalThemeTokens.current
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current
    val p5Stroke = if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor()
    val p5Shadow = if (t.dark) p5.shadowColor.asColor() else p5.strokeDark.asColor()
    val primary = t.neutrals.textPrimary.asColor()
    val secondary = t.neutrals.textSecondary.asColor()
    val unit = stringResource(R.string.diet_kcal_unit)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.detail_section_diet),
                Modifier.weight(1f).semantics { heading() },
                color = primary,
                fontSize = 16.sp,
                fontWeight = if (isP5) FontWeight.Black else FontWeight.SemiBold,
            )
            if (entries.isNotEmpty()) {
                Text(
                    "${formatKcal(entries.sumOf { it.calories }, locale)} $unit",
                    color = primary,
                    fontSize = 14.sp,
                    fontWeight = if (isP5) FontWeight.Bold else FontWeight.Medium,
                )
            }
            GlassIconButton(
                Icons.Outlined.Edit,
                stringResource(R.string.record_detail_edit),
                onEdit,
                enabled = enabled,
                glass = false,
            )
        }
        if (entries.isEmpty()) {
            Text(stringResource(R.string.day_unrecorded), color = secondary)
        } else {
            Column(
                Modifier.fillMaxWidth()
                    .then(
                        if (isP5) {
                            Modifier.p5Surface(
                                variant = P5ShapeVariant.CARD,
                                fillColor = t.neutrals.surface.asColor(),
                                strokeColor = p5Stroke,
                                shadowColor = p5Shadow,
                                strokeWidth = 2.dp,
                                shadowOffset = DpOffset(3.dp, 3.dp),
                            )
                        } else {
                            Modifier.background(t.neutrals.surface.asColor(), RoundedCornerShape(12.dp))
                        },
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                entries.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            e.foodName,
                            Modifier.weight(1f),
                            color = primary,
                            fontSize = 14.sp,
                            fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(portionLabel(e.amount, e.unit), "${formatKcal(e.calories, locale)} $unit").joinToString(" · "),
                            color = secondary,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
