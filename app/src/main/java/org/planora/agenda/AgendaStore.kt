package org.planora.agenda

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.LocalTime

data class AgendaEntry(
    val number: Long,
    val name: String,
    val notes: String,
    val day: LocalDate,
    val start: LocalTime
)

class AgendaStore(context: Context) : SQLiteOpenHelper(context, "agenda.sqlite", null, 1) {
    override fun onCreate(database: SQLiteDatabase) {
        database.execSQL("""
            CREATE TABLE agenda (
                entry_number INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                notes TEXT NOT NULL,
                scheduled_day TEXT NOT NULL,
                start_at TEXT NOT NULL
            )
        """.trimIndent())
        database.execSQL("CREATE INDEX agenda_day_time ON agenda(scheduled_day, start_at)")
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Unsupported schema upgrade from " + oldVersion + " to " + newVersion)
    }

    fun entriesFor(day: LocalDate): List<AgendaEntry> {
        return readableDatabase.query(
            "agenda", null, "scheduled_day = ?", arrayOf(day.toString()),
            null, null, "start_at, entry_number"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(readEntry(cursor))
            }
        }
    }

    fun occupiedDays(first: LocalDate, last: LocalDate): Set<LocalDate> {
        return readableDatabase.query(
            true, "agenda", arrayOf("scheduled_day"),
            "scheduled_day BETWEEN ? AND ?", arrayOf(first.toString(), last.toString()),
            null, null, null, null
        ).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) add(LocalDate.parse(cursor.getString(0)))
            }
        }
    }

    fun find(number: Long): AgendaEntry? {
        return readableDatabase.query(
            "agenda", null, "entry_number = ?", arrayOf(number.toString()),
            null, null, null
        ).use { cursor -> if (cursor.moveToFirst()) readEntry(cursor) else null }
    }

    fun save(entry: AgendaEntry): Boolean {
        val values = ContentValues().apply {
            put("name", entry.name)
            put("notes", entry.notes)
            put("scheduled_day", entry.day.toString())
            put("start_at", entry.start.toString())
        }
        return if (entry.number == 0L) {
            writableDatabase.insert("agenda", null, values) != -1L
        } else {
            writableDatabase.update("agenda", values, "entry_number = ?", arrayOf(entry.number.toString())) == 1
        }
    }

    fun remove(number: Long): Boolean {
        return writableDatabase.delete("agenda", "entry_number = ?", arrayOf(number.toString())) == 1
    }

    private fun readEntry(cursor: Cursor): AgendaEntry {
        return AgendaEntry(
            cursor.getLong(cursor.getColumnIndexOrThrow("entry_number")),
            cursor.getString(cursor.getColumnIndexOrThrow("name")),
            cursor.getString(cursor.getColumnIndexOrThrow("notes")),
            LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("scheduled_day"))),
            LocalTime.parse(cursor.getString(cursor.getColumnIndexOrThrow("start_at")))
        )
    }
}
