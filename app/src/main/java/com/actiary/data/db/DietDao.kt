package com.actiary.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DietDao {
    @Query("SELECT * FROM diet_entry WHERE epochDay = :epochDay ORDER BY sortOrder, id")
    fun observeDay(epochDay: Long): Flow<List<DietEntryEntity>>

    @Query("SELECT * FROM diet_entry WHERE epochDay BETWEEN :from AND :to ORDER BY epochDay, sortOrder, id")
    fun observeRange(from: Long, to: Long): Flow<List<DietEntryEntity>>

    @Insert
    suspend fun insert(entry: DietEntryEntity): Long

    @Update
    suspend fun update(entry: DietEntryEntity)

    @Query("DELETE FROM diet_entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT MAX(sortOrder) FROM diet_entry WHERE epochDay = :epochDay")
    suspend fun maxSortOrder(epochDay: Long): Int?

    // Bare columns deliberately rely on SQLite returning the row that holds MAX(createdAt).
    @Query(
        """SELECT foodName, calories, amount, unit, kcalPerUnit, COUNT(*) AS uses,
           SUM(epochDay >= :since) AS recentUses, MAX(createdAt) AS lastUsedAt
           FROM diet_entry GROUP BY LOWER(TRIM(foodName))""",
    )
    suspend fun history(since: Long): List<DietHistoryRow>

    @Query("SELECT * FROM diet_entry ORDER BY id")
    suspend fun getAll(): List<DietEntryEntity>

    @Query("DELETE FROM diet_entry")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(entries: List<DietEntryEntity>)
}
