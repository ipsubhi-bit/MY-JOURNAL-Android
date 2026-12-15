package com.ipsubhi.myjournal.android.util

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.ipsubhi.myjournal.android.data.Entry
import com.ipsubhi.myjournal.android.data.PrepItem
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class Period(val label: String, val days: Int) {
    SINCE_SHARED("Since last", 0),
    WEEK("7 days", 7),
    TWO_WEEKS("14 days", 14),
    MONTH("30 days", 30),
}

val MOOD_LABELS = mapOf(1 to "Rough", 2 to "Low", 3 to "Okay", 4 to "Good", 5 to "Great")
val MOOD_EMOJI = mapOf(1 to "😣", 2 to "😕", 3 to "😐", 4 to "🙂", 5 to "😄")

data class Report(
    val from: Long,
    val to: Long,
    val entries: List<Entry>, // oldest first
    val toDiscuss: List<PrepItem>,
    val fullEntries: Boolean,
    val answers: Boolean,
) {
    val daysJournaled get() = entries.map { Dates.startOfDay(it.createdAt) }.toSet().size
    val moodAverage: Int? get() = entries.mapNotNull { it.mood }.takeIf { it.isNotEmpty() }?.average()?.let { Math.round(it).toInt() }
    val themes: List<Pair<String, Int>>
        get() = entries.flatMap { it.themes }.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }.take(5)
}

object Reports {
    fun collect(all: List<Entry>, prep: List<PrepItem>, period: Period, lastSharedAt: Long, full: Boolean, answers: Boolean): Report {
        val now = System.currentTimeMillis()
        val from = if (period == Period.SINCE_SHARED && lastSharedAt > 0) lastSharedAt
        else Dates.startOfDay(Dates.addDays(now, -(period.days.coerceAtLeast(7) - 1)))
        val entries = all.filter { it.createdAt in from..now }.sortedBy { it.createdAt }
        return Report(from, now, entries, prep.filter { !it.done }, full, answers)
    }

    fun rangeLabel(r: Report) = "${Dates.shortDate(r.from)} – ${Dates.shortDate(r.to)}"

    fun asText(r: Report): String = buildString {
        appendLine("My Journal — ${rangeLabel(r)}")
        appendLine()
        append("${r.entries.size} entries over ${r.daysJournaled} days")
        r.moodAverage?.let { append(" · average mood: ${MOOD_LABELS[it]}") }
        appendLine()
        if (r.themes.isNotEmpty()) appendLine("Recurring themes: " + r.themes.joinToString { "${it.first} (${it.second})" })
        if (r.toDiscuss.isNotEmpty()) {
            appendLine()
            appendLine("I'd like to talk about:")
            r.toDiscuss.forEach { appendLine("• ${it.text}") }
        }
        appendLine()
        appendLine("Entries")
        r.entries.forEach { e ->
            appendLine()
            append("${Dates.dayLabel(e.createdAt)}, ${Dates.time(e.createdAt)}")
            e.mood?.let { append(" — mood: ${MOOD_LABELS[it]}") }
            appendLine()
            appendLine(e.title)
            appendLine(if (r.fullEntries) e.body.trim() else preview(e.body))
            if (r.answers) e.reflections.filter { it.answer.isNotBlank() }.forEach {
                appendLine("  Q: ${it.question}")
                appendLine("  A: ${it.answer.trim()}")
            }
        }
    }

    private fun preview(body: String): String {
        val t = body.trim().replace(Regex("\\s+"), " ")
        return if (t.length <= 220) t else t.take(220).substringBeforeLast(' ') + "…"
    }

    private fun sharedDir(context: Context) = File(context.cacheDir, "shared").apply { mkdirs() }

    /** Renders the report to an A4 PDF with real text (selectable, small). */
    fun writePdf(context: Context, r: Report): File {
        val file = File(sharedDir(context), "my-journal-report.pdf")
        val doc = PdfDocument()
        val pageW = 595; val pageH = 842; val margin = 48
        val width = pageW - margin * 2
        val title = TextPaint().apply { isAntiAlias = true; textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val heading = TextPaint().apply { isAntiAlias = true; textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val body = TextPaint().apply { isAntiAlias = true; textSize = 11f }
        val muted = TextPaint().apply { isAntiAlias = true; textSize = 10f; color = 0xFF666666.toInt() }

        val blocks = mutableListOf<Pair<String, TextPaint>>()
        blocks += "My Journal" to title
        blocks += "${rangeLabel(r)} · ${r.entries.size} entries over ${r.daysJournaled} days" +
            (r.moodAverage?.let { " · average mood: ${MOOD_LABELS[it]}" } ?: "") to muted
        if (r.themes.isNotEmpty()) blocks += "Recurring themes: " + r.themes.joinToString { "${it.first} (${it.second})" } to body
        if (r.toDiscuss.isNotEmpty()) {
            blocks += "I'd like to talk about" to heading
            r.toDiscuss.forEach { blocks += "•  ${it.text}" to body }
        }
        blocks += "Entries" to heading
        r.entries.forEach { e ->
            blocks += "${Dates.dayLabel(e.createdAt)}, ${Dates.time(e.createdAt)}" + (e.mood?.let { " · ${MOOD_LABELS[it]}" } ?: "") to muted
            blocks += e.title to heading
            blocks += (if (r.fullEntries) e.body.trim() else preview(e.body)) to body
            if (r.answers) e.reflections.filter { it.answer.isNotBlank() }.forEach {
                blocks += "Q: ${it.question}\nA: ${it.answer.trim()}" to body
            }
        }
        blocks += "Written privately in My Journal and shared by me." to muted

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
        var y = margin.toFloat()
        for ((text, paint) in blocks) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
            var line = 0
            while (line < layout.lineCount) {
                val lineH = (layout.getLineBottom(line) - layout.getLineTop(line)).toFloat()
                if (y + lineH > pageH - margin) {
                    doc.finishPage(page)
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, ++pageNo).create())
                    y = margin.toFloat()
                }
                val canvas = page.canvas
                canvas.save()
                canvas.translate(margin.toFloat(), y - layout.getLineTop(line))
                canvas.clipRect(0, layout.getLineTop(line), width, layout.getLineBottom(line))
                layout.draw(canvas)
                canvas.restore()
                y += lineH
                line++
            }
            y += if (paint === heading || paint === title) 6f else 10f
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun shareFile(context: Context, file: File, mime: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    fun shareText(context: Context, text: String, subject: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, subject))
    }

    fun writeText(context: Context, name: String, text: String): File =
        File(sharedDir(context), name).apply { writeText(text) }

    fun print(context: Context, pdf: File) {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print("My Journal report", object : PrintDocumentAdapter() {
            override fun onLayout(
                old: PrintAttributes?, new: PrintAttributes, cancel: CancellationSignal?,
                callback: LayoutResultCallback, extras: Bundle?,
            ) {
                if (cancel?.isCanceled == true) return callback.onLayoutCancelled()
                callback.onLayoutFinished(
                    PrintDocumentInfo.Builder(pdf.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), true
                )
            }

            override fun onWrite(
                pages: Array<out PageRange>, destination: ParcelFileDescriptor,
                cancel: CancellationSignal?, callback: WriteResultCallback,
            ) {
                runCatching {
                    FileInputStream(pdf).use { input -> FileOutputStream(destination.fileDescriptor).use { input.copyTo(it) } }
                }.onSuccess { callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
                    .onFailure { callback.onWriteFailed(it.message) }
            }
        }, null)
    }
}
