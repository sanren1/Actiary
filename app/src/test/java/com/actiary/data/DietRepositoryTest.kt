package com.actiary.data

import com.actiary.data.db.DietDao
import com.actiary.data.db.DietEntryEntity
import com.actiary.data.db.DietHistoryRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

private class FakeDietDao : DietDao {
    val rows = MutableStateFlow<List<DietEntryEntity>>(emptyList())
    private var nextId = 1L

    override fun observeDay(epochDay: Long): Flow<List<DietEntryEntity>> =
        rows.map { l -> l.filter { it.epochDay == epochDay }.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

    override fun observeRange(from: Long, to: Long): Flow<List<DietEntryEntity>> =
        rows.map { l -> l.filter { it.epochDay in from..to } }

    override suspend fun insert(entry: DietEntryEntity): Long {
        val id = nextId++
        rows.value = rows.value + entry.copy(id = id)
        return id
    }

    override suspend fun update(entry: DietEntryEntity) {
        rows.value = rows.value.map { if (it.id == entry.id) entry else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun maxSortOrder(epochDay: Long): Int? =
        rows.value.filter { it.epochDay == epochDay }.maxOfOrNull { it.sortOrder }

    override suspend fun history(since: Long): List<DietHistoryRow> = emptyList()
    override suspend fun getAll(): List<DietEntryEntity> = rows.value
    override suspend fun deleteAll() { rows.value = emptyList() }
    override suspend fun insertAll(entries: List<DietEntryEntity>) { rows.value = rows.value + entries }
}

class DietRepositoryTest {
    private val date = LocalDate.of(2026, 12, 1)

    @Test
    fun addTrimsNameIncrementsSortOrderAndNotifiesOnce() = runBlocking {
        val dao = FakeDietDao()
        var changed = 0
        val repo = DietRepository(dao, clock = { 42L }, onChanged = { changed++ })
        repo.add(date, "  Rice ", 200)
        assertEquals(1, changed)
        repo.add(date, "Egg", 70)
        val rows = dao.rows.value
        assertEquals(listOf("Rice", "Egg"), rows.map { it.foodName })
        assertEquals(listOf(0, 1), rows.map { it.sortOrder })
        assertEquals(42L, rows[0].createdAt)
        assertEquals(2, changed)
    }

    @Test
    fun deleteNotifies() = runBlocking {
        val dao = FakeDietDao()
        var changed = 0
        val repo = DietRepository(dao, onChanged = { changed++ })
        repo.add(date, "Rice", 200)
        repo.delete(dao.rows.value.single().id)
        assertEquals(0, dao.rows.value.size)
        assertEquals(2, changed)
    }
}
