package com.actiary.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "diet_entry", indices = [Index("epochDay")])
data class DietEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val foodName: String,
    val calories: Int,
    val amount: Float? = null,
    val unit: String? = null,
    val kcalPerUnit: Float? = null,
    val sortOrder: Int = 0,
    val createdAt: Long,
)

data class DietHistoryRow(
    val foodName: String,
    val calories: Int,
    val amount: Float?,
    val unit: String?,
    val kcalPerUnit: Float?,
    val uses: Int,
    val recentUses: Int,
    val lastUsedAt: Long,
)
