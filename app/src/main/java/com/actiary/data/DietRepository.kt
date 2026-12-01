package com.actiary.data

import com.actiary.data.db.DietDao
import com.actiary.data.db.DietEntryEntity
import com.actiary.data.db.DietHistoryRow
import com.actiary.domain.rankDietHistory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class DietRepository(
    private val dao: DietDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val onChanged: () -> Unit = {},
) {
    fun observeDay(date: LocalDate): Flow<List<DietEntryEntity>> = dao.observeDay(date.toEpochDay())

    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DietEntryEntity>> =
        dao.observeRange(from.toEpochDay(), to.toEpochDay())

    suspend fun add(
        date: LocalDate,
        foodName: String,
        calories: Int,
        amount: Float? = null,
        unit: String? = null,
        kcalPerUnit: Float? = null,
    ) {
        withContext(io) {
            val day = date.toEpochDay()
            dao.insert(
                DietEntryEntity(
                    epochDay = day,
                    foodName = foodName.trim(),
                    calories = calories,
                    amount = amount,
                    unit = unit,
                    kcalPerUnit = kcalPerUnit,
                    sortOrder = (dao.maxSortOrder(day) ?: -1) + 1,
                    createdAt = clock(),
                ),
            )
        }
        onChanged()
    }

    suspend fun update(entry: DietEntryEntity) {
        withContext(io) { dao.update(entry) }
        onChanged()
    }

    suspend fun delete(id: Long) {
        withContext(io) { dao.delete(id) }
        onChanged()
    }

    suspend fun history(today: LocalDate): List<DietHistoryRow> = withContext(io) {
        rankDietHistory(dao.history(today.minusDays(29).toEpochDay()))
    }
}
