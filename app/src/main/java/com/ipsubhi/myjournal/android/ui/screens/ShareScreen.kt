package com.ipsubhi.myjournal.android.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.data.PrepItem
import com.ipsubhi.myjournal.android.ui.components.SectionCard
import com.ipsubhi.myjournal.android.ui.components.SectionTitle
import com.ipsubhi.myjournal.android.ui.components.ThemeTag
import com.ipsubhi.myjournal.android.ui.components.moodIcon
import com.ipsubhi.myjournal.android.util.Dates
import com.ipsubhi.myjournal.android.util.MOOD_LABELS
import com.ipsubhi.myjournal.android.util.Period
import com.ipsubhi.myjournal.android.util.Report
import com.ipsubhi.myjournal.android.util.Reports

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareScreen(repo: JournalRepository, outer: PaddingValues) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = { AppTopBar("Share", scroll) },
    ) { inner ->
        val dir = LocalLayoutDirection.current
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = inner.calculateStartPadding(dir) + 16.dp,
                end = inner.calculateEndPadding(dir) + 16.dp,
                top = inner.calculateTopPadding(),
                bottom = bottomSpace(outer),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (wide) item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(12.dp)) { ReportSection(repo) }
                    Column(Modifier.weight(1f)) { TalkAboutSection(repo) }
                }
            } else {
                item { Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { ReportSection(repo) } }
                item { Column(Modifier.widthIn(max = 720.dp)) { TalkAboutSection(repo) } }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportSection(repo: JournalRepository) {
    val context = LocalContext.current
    val entries by repo.entries.collectAsStateWithLifecycle()
    val prep by repo.prep.collectAsStateWithLifecycle()
    val settings by repo.settings.collectAsStateWithLifecycle()
    val periods = buildList {
        if (settings.lastSharedAt > 0) add(Period.SINCE_SHARED)
        addAll(listOf(Period.WEEK, Period.TWO_WEEKS, Period.MONTH))
    }
    var period by rememberSaveable { mutableStateOf(if (settings.lastSharedAt > 0) Period.SINCE_SHARED else Period.WEEK) }
    val report = Reports.collect(entries, prep, period, settings.lastSharedAt, settings.shareFull, settings.shareAnswers)
    val empty = report.entries.isEmpty()

    fun shared() = repo.setRaw("lastSharedAt", System.currentTimeMillis().toString())
    fun guard(block: () -> Unit) = runCatching(block).onFailure {
        Toast.makeText(context, "Couldn’t share the report: ${it.message}", Toast.LENGTH_LONG).show()
    }

    SectionCard(Modifier.animateContentSize()) {
        SectionTitle(Icons.Rounded.Description, "Report for your therapist")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            periods.forEachIndexed { i, p ->
                SegmentedButton(
                    selected = p == period,
                    onClick = { period = p },
                    shape = SegmentedButtonDefaults.itemShape(i, periods.size),
                    label = { Text(p.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        Text(Reports.rangeLabel(report), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(report.entries.size.toString(), "entries", Modifier.weight(1f))
            Stat(report.daysJournaled.toString(), "days", Modifier.weight(1f))
            Stat(report.moodAverage?.let { MOOD_LABELS[it] } ?: "—", "avg mood", Modifier.weight(1f), report.moodAverage)
        }
        if (report.themes.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Themes", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                report.themes.take(3).forEach { ThemeTag(it.first) }
            }
        }
        ReportPreview(report)
        if (empty) Text("No entries in this period yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ToggleRow("Include full entries", "Otherwise a short preview of each entry", settings.shareFull) { repo.setFlag("shareFull", it) }
        ToggleRow("Include my answers to questions", null, settings.shareAnswers) { repo.setFlag("shareAnswers", it) }
    }

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                "Your report leaves this phone only when you send it, to whoever you pick.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = { guard { Reports.shareFile(context, Reports.writePdf(context, report), "application/pdf", "Share report"); shared() } },
            enabled = !empty,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Rounded.IosShare, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Share as PDF")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { guard { Reports.shareText(context, Reports.asText(report), "My Journal report"); shared() } },
                enabled = !empty,
                modifier = Modifier.weight(1f),
            ) { Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("As text") }
            OutlinedButton(
                onClick = { guard { Reports.print(context, Reports.writePdf(context, report)); shared() } },
                enabled = !empty,
                modifier = Modifier.weight(1f),
            ) { Icon(Icons.Rounded.Print, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Print") }
        }
        if (settings.lastSharedAt > 0) {
            Text(
                "Last shared: ${Dates.dayLabel(settings.lastSharedAt)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReportPreview(report: Report) {
    if (report.entries.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        report.entries.takeLast(6).forEach { e ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    Dates.shortDate(e.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(60.dp),
                )
                Text(e.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                e.mood?.let { Icon(moodIcon(it), MOOD_LABELS[it], Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        if (report.entries.size > 6) {
            Text("+ ${report.entries.size - 6} earlier", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier, mood: Int? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                mood?.let { Icon(moodIcon(it), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(4.dp)) }
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun TalkAboutSection(repo: JournalRepository) {
    val items by repo.prep.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    val add = { repo.addPrep(text); text = "" }
    SectionCard(Modifier.animateContentSize()) {
        SectionTitle(Icons.Rounded.Checklist, "To talk about in therapy")
        Text(
            "Jot things down as they happen, or add them from an entry. Open items go in your report. Tick them off once you’ve talked about them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Something on your mind…") },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.weight(1f),
            )
            FilledIconButton(onClick = add, enabled = text.isNotBlank()) { Icon(Icons.Rounded.Add, "Add") }
        }
        if (items.isEmpty()) {
            Text("Nothing yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
        }
        items.forEach { PrepRow(it, repo) }
    }
}

@Composable
private fun PrepRow(item: PrepItem, repo: JournalRepository) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = item.done, onCheckedChange = { repo.togglePrep(item.id, it) })
        Text(
            item.text,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (item.done) TextDecoration.LineThrough else null,
            color = if (item.done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { repo.deletePrep(item.id) }) {
            Icon(Icons.Rounded.Close, "Remove ${item.text}", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
        }
    }
}
