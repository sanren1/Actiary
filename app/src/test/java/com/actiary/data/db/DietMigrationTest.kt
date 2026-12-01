package com.actiary.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

class DietMigrationTest {
    @Test
    fun migration10To11MatchesSchema11() {
        val relativePath = "schemas/com.actiary.data.db.ActiaryDatabase/11.json"
        val file = listOf(File(relativePath), File("app/$relativePath")).firstOrNull { it.isFile }
            ?: error("Could not locate $relativePath")
        val entities = JSONObject(file.readText()).getJSONObject("database").getJSONArray("entities")
        val entity = (0 until entities.length()).map { entities.getJSONObject(it) }
            .single { it.getString("tableName") == "diet_entry" }
        val table = "diet_entry"
        val expectedCreate = entity.getString("createSql").replace("\${TABLE_NAME}", table)
        val expectedIndex = entity.getJSONArray("indices").getJSONObject(0).getString("createSql").replace("\${TABLE_NAME}", table)

        val statements = mutableListOf<String>()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL") statements += args[0] as String else error("Unexpected call: ${method.name}")
            null
        } as SupportSQLiteDatabase
        ActiaryDatabase.MIGRATION_10_11.migrate(db)

        assertEquals(listOf(expectedCreate, expectedIndex), statements)
    }
}
