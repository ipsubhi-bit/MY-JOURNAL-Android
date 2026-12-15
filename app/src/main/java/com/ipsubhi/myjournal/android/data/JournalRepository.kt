package com.ipsubhi.myjournal.android.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Everything lives in one SQLite file in the app's private storage.
 * The app has no INTERNET permission, so nothing can ever be uploaded.
 */
private class JournalDb(context: Context) : SQLiteOpenHelper(context, "journal.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE entries (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                kind TEXT NOT NULL,
                mood INTEGER,
                body TEXT NOT NULL,
                themes TEXT,
                reflections TEXT,
                duration_ms INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.execSQL(
            """CREATE TABLE prep_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                text TEXT NOT NULL,
                done INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                entry_id TEXT
            )"""
        )
        db.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

class JournalRepository(context: Context) {
    private val helper = JournalDb(context.applicationContext)
    private val db get() = helper.writableDatabase

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    private val _prep = MutableStateFlow<List<PrepItem>>(emptyList())
    val prep: StateFlow<List<PrepItem>> = _prep.asStateFlow()

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    init {
        refreshAll()
    }

    private fun refreshAll() {
        refreshEntries()
        refreshPrep()
        refreshSettings()
    }

    // ---------- entries ----------

    private fun refreshEntries() {
        val out = mutableListOf<Entry>()
        db.rawQuery("SELECT * FROM entries ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val moodIdx = c.getColumnIndexOrThrow("mood")
                out += Entry(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    kind = runCatching { EntryKind.valueOf(c.getString(c.getColumnIndexOrThrow("kind"))) }.getOrDefault(EntryKind.TEXT),
                    mood = if (c.isNull(moodIdx)) null else c.getInt(moodIdx),
                    body = c.getString(c.getColumnIndexOrThrow("body")),
                    themes = parseStrings(c.getString(c.getColumnIndexOrThrow("themes"))),
                    reflections = parseReflections(c.getString(c.getColumnIndexOrThrow("reflections"))),
                    durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                )
            }
        }
        _entries.value = out
    }

    fun entry(id: String): Entry? = _entries.value.firstOrNull { it.id == id }

    fun saveEntry(entry: Entry) {
        val v = ContentValues().apply {
            put("id", entry.id)
            put("title", entry.title)
            put("created_at", entry.createdAt)
            put("kind", entry.kind.name)
            if (entry.mood == null) putNull("mood") else put("mood", entry.mood)
            put("body", entry.body)
            put("themes", JSONArray(entry.themes).toString())
            put("reflections", reflectionsJson(entry.reflections))
            put("duration_ms", entry.durationMs)
        }
        db.insertWithOnConflict("entries", null, v, SQLiteDatabase.CONFLICT_REPLACE)
        refreshEntries()
    }

    fun deleteEntry(id: String) {
        db.delete("entries", "id = ?", arrayOf(id))
        refreshEntries()
    }

    fun newId(): String = UUID.randomUUID().toString()

    // ---------- things to talk about ----------

    private fun refreshPrep() {
        val out = mutableListOf<PrepItem>()
        db.rawQuery("SELECT * FROM prep_items ORDER BY done ASC, created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val e = c.getColumnIndexOrThrow("entry_id")
                out += PrepItem(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    text = c.getString(c.getColumnIndexOrThrow("text")),
                    done = c.getInt(c.getColumnIndexOrThrow("done")) == 1,
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    entryId = if (c.isNull(e)) null else c.getString(e),
                )
            }
        }
        _prep.value = out
    }

    /** Returns false if the same open item already exists. */
    fun addPrep(text: String, entryId: String? = null): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        if (_prep.value.any { !it.done && it.text.equals(t, ignoreCase = true) }) return false
        db.insert("prep_items", null, ContentValues().apply {
            put("text", t)
            put("done", 0)
            put("created_at", System.currentTimeMillis())
            if (entryId == null) putNull("entry_id") else put("entry_id", entryId)
        })
        refreshPrep()
        return true
    }

    fun togglePrep(id: Long, done: Boolean) {
        db.update("prep_items", ContentValues().apply { put("done", if (done) 1 else 0) }, "id = ?", arrayOf(id.toString()))
        refreshPrep()
    }

    fun deletePrep(id: Long) {
        db.delete("prep_items", "id = ?", arrayOf(id.toString()))
        refreshPrep()
    }

    // ---------- settings ----------

    private fun refreshSettings() {
        val m = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM settings", null).use { c ->
            while (c.moveToNext()) m[c.getString(0)] = c.getString(1)
        }
        _settings.value = Settings(
            lock = m["lock"] == "1",
            secureScreen = m["secureScreen"] == "1",
            dynamicColor = m["dynamicColor"] != "0",
            themeMode = runCatching { ThemeMode.valueOf(m["themeMode"] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            shareFull = m["shareFull"] == "1",
            shareAnswers = m["shareAnswers"] == "1",
            lastSharedAt = m["lastSharedAt"]?.toLongOrNull() ?: 0,
        )
    }

    fun getRaw(key: String): String? =
        db.rawQuery("SELECT value FROM settings WHERE key = ?", arrayOf(key)).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    fun setRaw(key: String, value: String) {
        db.insertWithOnConflict("settings", null, ContentValues().apply {
            put("key", key)
            put("value", value)
        }, SQLiteDatabase.CONFLICT_REPLACE)
        refreshSettings()
    }

    fun setFlag(key: String, on: Boolean) = setRaw(key, if (on) "1" else "0")

    // ---------- everything ----------

    fun wipeAll() {
        db.beginTransaction()
        try {
            db.delete("entries", null, null)
            db.delete("prep_items", null, null)
            db.delete("settings", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        refreshAll()
    }

    /** A plain JSON copy of the whole journal, for the person's own backup. */
    fun exportJson(): String {
        val root = JSONObject()
        root.put("app", "My Journal (Android)")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("entries", JSONArray().apply {
            _entries.value.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("createdAt", e.createdAt)
                    put("kind", e.kind.name.lowercase())
                    put("mood", e.mood ?: JSONObject.NULL)
                    put("body", e.body)
                    put("themes", JSONArray(e.themes))
                    put("reflections", JSONArray(reflectionsJson(e.reflections)))
                })
            }
        })
        root.put("toTalkAbout", JSONArray().apply {
            _prep.value.forEach { p -> put(JSONObject().apply { put("text", p.text); put("done", p.done) }) }
        })
        return root.toString(2)
    }

    fun storageBytes(context: Context): Long =
        listOf("journal.db", "journal.db-wal", "journal.db-shm").sumOf { context.getDatabasePath(it).takeIf { f -> f.exists() }?.length() ?: 0L }

    // ---------- json helpers ----------

    private fun parseStrings(json: String?): List<String> = runCatching {
        val a = JSONArray(json ?: return emptyList())
        List(a.length()) { a.getString(it) }
    }.getOrDefault(emptyList())

    private fun parseReflections(json: String?): List<Reflection> = runCatching {
        val a = JSONArray(json ?: return emptyList())
        List(a.length()) { i -> a.getJSONObject(i).let { Reflection(it.optString("question"), it.optString("answer")) } }
    }.getOrDefault(emptyList())

    private fun reflectionsJson(list: List<Reflection>): String =
        JSONArray().apply { list.forEach { put(JSONObject().put("question", it.question).put("answer", it.answer)) } }.toString()
}
