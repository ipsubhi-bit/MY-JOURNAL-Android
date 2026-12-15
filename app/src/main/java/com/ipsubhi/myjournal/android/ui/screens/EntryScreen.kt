package com.ipsubhi.myjournal.android.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ipsubhi.myjournal.android.data.Entry
import com.ipsubhi.myjournal.android.data.EntryKind
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.ui.Nav
import com.ipsubhi.myjournal.android.ui.components.SectionCard
import com.ipsubhi.myjournal.android.ui.components.SectionTitle
import com.ipsubhi.myjournal.android.ui.components.ThemeTag
import com.ipsubhi.myjournal.android.ui.components.moodIcon
import com.ipsubhi.myjournal.android.ui.theme.moodColor
import com.ipsubhi.myjournal.android.util.Dates
import com.ipsubhi.myjournal.android.util.MOOD_LABELS

@Composable
fun EntryScreen(repo: JournalRepository, nav: Nav, id: String) {
    val entries by repo.entries.collectAsStateWithLifecycle()
    val entry = entries.firstOrNull { it.id == id }
    if (entry == null) {
        // Deleted (or never existed): go back to the list.
        androidx.compose.runtime.LaunchedEffect(Unit) { nav.back() }
        return
    }
    EntryDetail(
        repo = repo,
        entry = entry,
        onEdit = { nav.write(id = entry.id) },
        onDeleted = { nav.back() },
        onBack = { nav.back() },
        showTopBar = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryDetail(
    repo: JournalRepository,
    entry: Entry,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit = {},
    showTopBar: Boolean,
    contentPadding: PaddingValues? = null,
) {
    val context = LocalContext.current
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val dark = MaterialTheme.colorScheme.surface.let { 0.2126f * it.red + 0.7152f * it.green + 0.0722f * it.blue } < 0.3f

    val addToList: (String) -> Unit = { text ->
        val added = repo.addPrep(text, entry.id)
        Toast.makeText(context, if (added) "Added to “To talk about”" else "Already on your list", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        contentWindowInsets = if (showTopBar) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showTopBar) TopAppBar(
                title = {},
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit entry") }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Delete entry") },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            onClick = { menu = false; confirmDelete = true },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { inner ->
        val pad = contentPadding ?: PaddingValues(
            start = 16.dp, end = 16.dp,
            top = inner.calculateTopPadding() + 4.dp,
            bottom = inner.calculateBottomPadding() + 24.dp,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 4.dp)) {
                    Text(
                        "${Dates.dayLabel(entry.createdAt)} · ${Dates.time(entry.createdAt)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(entry.title, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.size(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        entry.mood?.let { m ->
                            AssistChip(
                                onClick = {},
                                label = { Text(MOOD_LABELS.getValue(m)) },
                                leadingIcon = { Icon(moodIcon(m), null, tint = moodColor(m, dark), modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                            )
                        }
                        if (entry.kind == EntryKind.VOICE) {
                            AssistChip(
                                onClick = {},
                                label = { Text(if (entry.durationMs > 0) "Spoken · ${Dates.duration(entry.durationMs)}" else "Spoken") },
                                leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, Modifier.size(AssistChipDefaults.IconSize)) },
                            )
                        }
                    }
                    if (!showTopBar) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            FilledTonalButton(onClick = onEdit) {
                                Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Edit")
                            }
                            OutlinedButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Delete")
                            }
                        }
                    }
                }
            }
            item {
                SectionCard(Modifier.widthIn(max = 720.dp)) {
                    SelectionContainer {
                        Text(entry.body, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f))
                    }
                }
            }
            if (entry.themes.isNotEmpty()) item {
                SectionCard(Modifier.widthIn(max = 720.dp)) {
                    SectionTitle(Icons.Rounded.AutoAwesome, "Themes in this entry")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        entry.themes.forEach { ThemeTag(it) }
                    }
                }
            }
            if (entry.reflections.isNotEmpty()) item {
                SectionCard(Modifier.widthIn(max = 720.dp)) {
                    SectionTitle(Icons.Rounded.AutoAwesome, "To think about")
                    Text(
                        "Answer now or later. Unanswered questions show up on your Journal page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    entry.reflections.forEachIndexed { i, r ->
                        ReflectionField(
                            key = "${entry.id}-$i",
                            question = r.question,
                            saved = r.answer,
                            onSave = { answer ->
                                val updated = entry.reflections.toMutableList().also { it[i] = r.copy(answer = answer) }
                                repo.saveEntry(entry.copy(reflections = updated))
                            },
                            onAddToList = { addToList(r.question) },
                        )
                    }
                }
            }
            item { TalkAboutQuick(Modifier.widthIn(max = 720.dp), addToList) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Delete this entry?") },
            text = { Text("“${entry.title}” will be permanently deleted from this phone. This can’t be undone.", textAlign = TextAlign.Center) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleted()
                    repo.deleteEntry(entry.id)
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ReflectionField(key: String, question: String, saved: String, onSave: (String) -> Unit, onAddToList: () -> Unit) {
    var text by rememberSaveable(key, saved) { mutableStateOf(saved) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(question, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            IconButton(onClick = onAddToList) { Icon(Icons.Rounded.AddTask, "Add to things to talk about", tint = MaterialTheme.colorScheme.primary) }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Your answer…") },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            minLines = 2,
        )
        AnimatedVisibility(text.trim() != saved.trim()) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { text = saved }) { Text("Cancel") }
                FilledTonalButton(onClick = { onSave(text.trim()) }) { Text("Save answer") }
            }
        }
    }
}

@Composable
private fun TalkAboutQuick(modifier: Modifier, add: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    SectionCard(modifier) {
        SectionTitle(Icons.Rounded.Checklist, "Bring this up in therapy")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Something from this entry…") },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(onClick = { add(text); text = "" }, enabled = text.isNotBlank()) {
                Icon(Icons.Rounded.AddTask, "Add")
            }
        }
    }
}
