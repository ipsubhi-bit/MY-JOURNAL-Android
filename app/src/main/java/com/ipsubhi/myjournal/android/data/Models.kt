package com.ipsubhi.myjournal.android.data

enum class EntryKind { TEXT, VOICE }

data class Reflection(val question: String, val answer: String = "")

data class Entry(
    val id: String,
    val title: String,
    val createdAt: Long,
    val kind: EntryKind,
    /** 1 = rough … 5 = great. */
    val mood: Int?,
    val body: String,
    val themes: List<String>,
    val reflections: List<Reflection>,
    val durationMs: Long = 0,
)

data class PrepItem(
    val id: Long,
    val text: String,
    val done: Boolean,
    val createdAt: Long,
    val entryId: String?,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val lock: Boolean = false,
    val secureScreen: Boolean = false,
    val dynamicColor: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val shareFull: Boolean = false,
    val shareAnswers: Boolean = false,
    val lastSharedAt: Long = 0,
)
