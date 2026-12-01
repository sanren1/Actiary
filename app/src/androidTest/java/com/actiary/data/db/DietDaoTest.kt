package com.actiary.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DietDaoTest {
    private lateinit var db: ActiaryDatabase
    private lateinit var dao: DietDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ActiaryDatabase::class.java).build()
        dao = db.dietDao()
    }

    @After
    fun tearDown() = db.close()

    private fun entry(day: Long, name: String, kcal: Int, createdAt: Long) =
        DietEntryEntity(epochDay = day, foodName = name, calories = kcal, createdAt = createdAt)

    @Test
    fun history_groupsByNormalizedNameAndReturnsLatestEntryValues() = runBlocking {
        dao.insert(entry(day = 50, name = "Apple", kcal = 80, createdAt = 1))
        dao.insert(entry(day = 100, name = " apple", kcal = 90, createdAt = 3))
        dao.insert(entry(day = 90, name = "APPLE ", kcal = 70, createdAt = 2))

        val rows = dao.history(since = 90)

        val row = rows.single()
        assertEquals(3, row.uses)
        assertEquals(2, row.recentUses)
        assertEquals(3L, row.lastUsedAt)
        assertEquals(" apple", row.foodName)
        assertEquals(90, row.calories)
    }
}
