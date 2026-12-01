package com.actiary.domain

import com.actiary.data.db.DayStatus
import com.actiary.data.db.DayWithDetails
import com.actiary.data.db.ExerciseEntryEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class RangeKind { WEEK, MONTH, YEAR }

enum class ChartMetric { DURATION, CALORIES, COUNT, DIET }

data class DateRange(val kind: RangeKind, val from: LocalDate, val to: LocalDate)

/** [minutes] / [calories] are null when no entry in the bucket has a value. */
data class Bucket(val start: LocalDate, val count: Int, val minutes: Int?, val calories: Int?)

data class DietRangeSummary(val total: Int, val loggedDays: Int, val dailyAverage: Int?)

data class RangeStats(
    val exerciseDays: Int,
    val entryCount: Int,
    val totalMinutes: Int?,
    val totalCalories: Int?,
    val byType: List<Pair<Long, Int>>,
    val buckets: List<Bucket>,
)

fun rangeOf(anchor: LocalDate, kind: RangeKind, firstDayOfWeek: DayOfWeek): DateRange = when (kind) {
    RangeKind.WEEK -> anchor.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)).let { DateRange(kind, it, it.plusDays(6)) }
    RangeKind.MONTH -> YearMonth.from(anchor).let { DateRange(kind, it.atDay(1), it.atEndOfMonth()) }
    RangeKind.YEAR -> DateRange(kind, anchor.withDayOfYear(1), anchor.with(TemporalAdjusters.lastDayOfYear()))
}

/** Null when the target range starts after [today], i.e. beyond the range containing today. */
fun shiftRange(range: DateRange, delta: Int, today: LocalDate, firstDayOfWeek: DayOfWeek): DateRange? {
    val anchor = when (range.kind) {
        RangeKind.WEEK -> range.from.plusWeeks(delta.toLong())
        RangeKind.MONTH -> range.from.plusMonths(delta.toLong())
        RangeKind.YEAR -> range.from.plusYears(delta.toLong())
    }
    return rangeOf(anchor, range.kind, firstDayOfWeek).takeIf { !it.from.isAfter(today) }
}

fun computeStats(days: List<DayWithDetails>, range: DateRange, typeFilter: Long?): RangeStats {
    val inRange = days.filter { d ->
        LocalDate.ofEpochDay(d.record.epochDay).let { !it.isBefore(range.from) && !it.isAfter(range.to) }
    }
    fun DayWithDetails.entriesF() =
        if (record.status != DayStatus.EXERCISED) emptyList() else entries.filter { typeFilter == null || it.typeId == typeFilter }
    fun DayWithDetails.counts() =
        record.status == DayStatus.EXERCISED && (typeFilter == null || entriesF().isNotEmpty())

    val entries = inRange.flatMap { it.entriesF() }
    val byType = entries.groupingBy { it.typeId }.eachCount().toList()
        .sortedWith(compareByDescending<Pair<Long, Int>> { it.second }.thenBy { it.first })
    fun bucket(start: LocalDate, es: List<ExerciseEntryEntity>) = Bucket(
        start, es.size,
        es.mapNotNull { it.durationMinutes }.takeIf { it.isNotEmpty() }?.sum(),
        es.mapNotNull { it.calories }.takeIf { it.isNotEmpty() }?.sum(),
    )
    val buckets = if (range.kind == RangeKind.YEAR) {
        val byMonth = inRange.groupBy({ LocalDate.ofEpochDay(it.record.epochDay).monthValue }, { it.entriesF() })
        (1..12).map { m -> bucket(LocalDate.of(range.from.year, m, 1), byMonth[m].orEmpty().flatten()) }
    } else {
        val byDay = inRange.associateBy { it.record.epochDay }
        generateSequence(range.from) { it.plusDays(1) }.takeWhile { !it.isAfter(range.to) }
            .map { d -> bucket(d, byDay[d.toEpochDay()]?.entriesF().orEmpty()) }
            .toList()
    }
    return RangeStats(
        exerciseDays = inRange.count { it.counts() },
        entryCount = entries.size,
        totalMinutes = entries.mapNotNull { it.durationMinutes }.takeIf { it.isNotEmpty() }?.sum(),
        totalCalories = entries.mapNotNull { it.calories }.takeIf { it.isNotEmpty() }?.sum(),
        byType = byType,
        buckets = buckets,
    )
}

fun dietBuckets(range: DateRange, totals: Map<Long, Int>): List<Bucket> {
    val fromEpoch = range.from.toEpochDay()
    val toEpoch = range.to.toEpochDay()
    return if (range.kind == RangeKind.YEAR) {
        val byMonth = totals.entries
            .filter { (day, _) -> day in fromEpoch..toEpoch }
            .groupBy({ LocalDate.ofEpochDay(it.key).monthValue }, { it.value })
        (1..12).map { m ->
            val values = byMonth[m].orEmpty()
            val avg = values.takeIf { it.isNotEmpty() }?.let { (it.sum().toDouble() / it.size).roundToInt() }
            Bucket(LocalDate.of(range.from.year, m, 1), values.size, null, avg)
        }
    } else {
        generateSequence(range.from) { it.plusDays(1) }.takeWhile { !it.isAfter(range.to) }
            .map { d ->
                val cal = totals[d.toEpochDay()]
                Bucket(d, if (cal != null) 1 else 0, null, cal)
            }
            .toList()
    }
}

fun dietRangeSummary(range: DateRange, totals: Map<Long, Int>): DietRangeSummary {
    val fromEpoch = range.from.toEpochDay()
    val toEpoch = range.to.toEpochDay()
    val values = totals.entries.filter { (day, _) -> day in fromEpoch..toEpoch }.map { it.value }
    if (values.isEmpty()) return DietRangeSummary(total = 0, loggedDays = 0, dailyAverage = null)
    val total = values.sum()
    return DietRangeSummary(
        total = total,
        loggedDays = values.size,
        dailyAverage = (total.toDouble() / values.size).roundToInt(),
    )
}
