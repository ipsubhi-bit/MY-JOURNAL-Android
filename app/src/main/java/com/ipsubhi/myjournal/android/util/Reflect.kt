package com.ipsubhi.myjournal.android.util

import com.ipsubhi.myjournal.android.data.Entry
import com.ipsubhi.myjournal.android.data.Reflection
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Small, private helpers that run entirely on the phone. They look for
 * themes with simple word lists and pick gentle questions to think about
 * next time. No model, no network.
 */
object Reflect {

    private data class Theme(val name: String, val words: List<String>, val questions: List<String>)

    private val THEMES = listOf(
        Theme(
            "Work", listOf("work", "job", "boss", "office", "meeting", "deadline", "project", "colleague", "manager", "career", "shift"),
            listOf("What part of work is taking the most out of you right now?", "What would make tomorrow at work 10% easier?")
        ),
        Theme(
            "Sleep", listOf("sleep", "slept", "sleeping", "sleepless", "tired", "exhausted", "insomnia", "awake", "nap", "rest", "bed"),
            listOf("How has your sleep been affecting your mood?", "What helps you wind down at night?")
        ),
        Theme(
            "Family", listOf("mom", "mum", "dad", "mother", "father", "family", "sister", "brother", "parents", "kids", "son", "daughter"),
            listOf("What do you wish your family understood about you right now?", "Which family moment stayed with you today, and why?")
        ),
        Theme(
            "Relationships", listOf("partner", "boyfriend", "girlfriend", "husband", "wife", "relationship", "date", "love", "breakup"),
            listOf("What do you need more of in your relationship?", "What would you like to say that you haven't said yet?")
        ),
        Theme(
            "Friends", listOf("friend", "friends", "lonely", "alone", "party", "social", "hang out"),
            listOf("Who do you feel most like yourself around?", "When did you last feel truly connected to someone?")
        ),
        Theme(
            "Anxiety", listOf("anxious", "anxiety", "worry", "worried", "panic", "nervous", "stress", "stressed", "overwhelmed", "scared", "afraid"),
            listOf("What is the worry underneath the worry?", "What has helped you feel even a little calmer before?")
        ),
        Theme(
            "Low mood", listOf("sad", "down", "depressed", "empty", "cry", "cried", "hopeless", "numb", "lost"),
            listOf("What is one small thing that could feel kind to yourself tomorrow?", "When did the heaviness start this time?")
        ),
        Theme(
            "Anger", listOf("angry", "mad", "furious", "annoyed", "frustrated", "irritated", "resent"),
            listOf("What boundary might this frustration be pointing to?", "What did you need in that moment that you didn't get?")
        ),
        Theme(
            "Health", listOf("sick", "pain", "headache", "doctor", "health", "body", "ill", "medication", "exercise", "gym", "run", "walk"),
            listOf("How is your body feeling compared to last week?", "What does your body need from you right now?")
        ),
        Theme(
            "Gratitude", listOf("grateful", "thankful", "happy", "proud", "joy", "good day", "excited", "calm", "peaceful", "fun"),
            listOf("What made this good, and how could you have more of it?", "What are you proud of yourself for lately?")
        ),
        Theme(
            "Growth", listOf("goal", "learn", "learning", "change", "habit", "progress", "therapy", "try", "practice", "plan"),
            listOf("What small step are you ready to take next?", "What have you noticed changing in yourself?")
        ),
    )

    private val GENERAL = listOf(
        "What would you like to remember about today?",
        "If a friend wrote this entry, what would you tell them?",
        "What feeling showed up most often today?",
        "What do you need more of this week?",
    )

    private val MOOD_QUESTIONS = mapOf(
        1 to "What would help, even a little, over the next day?",
        2 to "What made today harder than usual?",
        4 to "What helped today go well?",
        5 to "How could you bring a bit of today into tomorrow?",
    )

    val STARTERS = listOf(
        "How are you feeling right now, honestly?",
        "What took most of your energy today?",
        "What is one small thing that went okay today?",
        "Is there anything you keep thinking about?",
        "What do you need more of this week?",
        "When did you feel most like yourself today?",
        "What would you like your therapist to know about today?",
    )

    private fun normalized(text: String) = " " + text.lowercase(Locale.getDefault()).replace(Regex("[^\\p{L}\\p{N}' ]+"), " ") + " "

    fun themesOf(text: String): List<String> {
        val t = normalized(text)
        return THEMES
            .map { th -> th to th.words.count { w -> t.contains(" $w ") || t.contains(" ${w}s ") } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first.name }
    }

    fun questionsFor(text: String, mood: Int?, themes: List<String>): List<Reflection> {
        val out = linkedSetOf<String>()
        mood?.let { MOOD_QUESTIONS[it] }?.let(out::add)
        themes.forEach { name -> THEMES.firstOrNull { it.name == name }?.questions?.let { qs -> out += qs[(text.length + name.length) % qs.size] } }
        var i = text.length
        while (out.size < 3) out += GENERAL[i++ % GENERAL.size]
        return out.take(3).map { Reflection(it) }
    }

    /** A short title from the first line of what was written. */
    fun titleFrom(text: String, fallback: String): String {
        val first = text.trim().lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (first.isEmpty()) return fallback
        val sentence = first.split(Regex("(?<=[.!?])\\s")).first().trimEnd('.', '!', '?')
        val words = sentence.split(Regex("\\s+"))
        return if (words.size <= 7) sentence else words.take(6).joinToString(" ") + "…"
    }

    /** Questions for the next entry: unanswered ones from recent entries, then a daily starter. */
    fun prompts(entries: List<Entry>, count: Int = 3): List<Pair<String, String?>> {
        val out = mutableListOf<Pair<String, String?>>()
        val seen = mutableSetOf<String>()
        for (e in entries.take(7)) for (r in e.reflections) {
            if (r.answer.isNotBlank() || !seen.add(r.question)) continue
            out += r.question to e.id
            if (out.size >= count) return out
        }
        val day = (System.currentTimeMillis() / 86_400_000L).toInt()
        var i = 0
        while (out.size < count && i < STARTERS.size) {
            val s = STARTERS[(day + i++) % STARTERS.size]
            if (seen.add(s)) out += s to null
        }
        return out
    }
}

object Dates {
    fun startOfDay(t: Long): Long = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun addDays(t: Long, days: Int): Long = Calendar.getInstance().apply { timeInMillis = t; add(Calendar.DAY_OF_YEAR, days) }.timeInMillis

    /** Days in a row with at least one entry, ending today (or yesterday, so the streak isn't lost before you write). */
    fun streak(times: List<Long>): Int {
        val days = times.map(::startOfDay).toSet()
        var day = startOfDay(System.currentTimeMillis())
        if (day !in days) day = addDays(day, -1)
        var n = 0
        while (day in days) { n++; day = addDays(day, -1) }
        return n
    }

    fun dayLabel(t: Long): String {
        val today = startOfDay(System.currentTimeMillis())
        val d = startOfDay(t)
        return when (d) {
            today -> "Today"
            addDays(today, -1) -> "Yesterday"
            else -> {
                val sameYear = Calendar.getInstance().apply { timeInMillis = t }.get(Calendar.YEAR) ==
                    Calendar.getInstance().get(Calendar.YEAR)
                SimpleDateFormat(if (sameYear) "EEEE, MMM d" else "MMM d, yyyy", Locale.getDefault()).format(Date(t))
            }
        }
    }

    fun longDate(t: Long): String = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(t))
    fun shortDate(t: Long): String = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(t))
    fun time(t: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t))
    fun weekdayLetter(t: Long): String = SimpleDateFormat("EEEEE", Locale.getDefault()).format(Date(t))

    fun duration(ms: Long): String {
        val s = ms / 1000
        return "%d:%02d".format(s / 60, s % 60)
    }
}
