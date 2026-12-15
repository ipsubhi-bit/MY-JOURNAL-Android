package com.ipsubhi.myjournal.android.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ipsubhi.myjournal.android.data.Entry
import com.ipsubhi.myjournal.android.data.EntryKind
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.data.Reflection
import com.ipsubhi.myjournal.android.ui.components.MoodPicker
import com.ipsubhi.myjournal.android.util.Dates
import com.ipsubhi.myjournal.android.util.Reflect

/** Builds/updates an entry: themes and questions are worked out on the phone. */
fun composeEntry(
    repo: JournalRepository,
    existing: Entry?,
    title: String,
    body: String,
    mood: Int?,
    kind: EntryKind,
    prompt: String?,
    durationMs: Long = 0,
): Entry {
    val now = System.currentTimeMillis()
    val text = body.trim()
    val themes = Reflect.themesOf(text)
    val fresh = Reflect.questionsFor(text, mood, themes)
    // Keep questions you already answered when editing.
    val answered = existing?.reflections?.filter { it.answer.isNotBlank() }.orEmpty()
    val reflections: List<Reflection> = (answered + fresh.filter { f -> answered.none { it.question == f.question } }).take(4)
    val fallbackTitle = prompt?.trimEnd('?')?.take(40) ?: "Journal · ${Dates.shortDate(existing?.createdAt ?: now)}"
    return Entry(
        id = existing?.id ?: repo.newId(),
        title = title.trim().ifEmpty { Reflect.titleFrom(text, fallbackTitle) },
        createdAt = existing?.createdAt ?: now,
        kind = existing?.kind ?: kind,
        mood = mood,
        body = if (prompt != null && existing == null) "$prompt\n\n$text" else text,
        themes = themes,
        reflections = reflections,
        durationMs = existing?.durationMs ?: durationMs,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteScreen(
    repo: JournalRepository,
    initialMood: Int?,
    prompt: String?,
    editId: String?,
    onDone: (String?) -> Unit,
    onBack: () -> Unit,
) {
    val existing = remember(editId) { editId?.let { repo.entry(it) } }
    var mood by rememberSaveable { mutableStateOf(existing?.mood ?: initialMood) }
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var body by rememberSaveable { mutableStateOf(existing?.body.orEmpty()) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val dirty = body.isNotBlank() && body != existing?.body || title != existing?.title.orEmpty() && existing != null
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BackHandler(enabled = dirty) { confirmDiscard = true }

    val save = {
        val e = composeEntry(repo, existing, title, body, mood, EntryKind.TEXT, prompt)
        repo.saveEntry(e)
        onDone(if (existing == null) e.id else null)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing != null) "Edit entry" else "New entry") },
                navigationIcon = {
                    IconButton(onClick = { if (dirty) confirmDiscard = true else onBack() }) { Icon(Icons.Rounded.Close, "Close") }
                },
                actions = {
                    Button(onClick = save, enabled = body.isNotBlank(), modifier = Modifier.padding(end = 8.dp)) { Text("Save") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    Dates.longDate(existing?.createdAt ?: System.currentTimeMillis()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("How are you feeling?", style = MaterialTheme.typography.titleMedium)
                MoodPicker(value = mood, onChange = { mood = it })
                if (prompt != null && existing == null) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QuestionAnswer, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(12.dp))
                            Text(prompt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
                val plain = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                )
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Title (optional)", style = MaterialTheme.typography.headlineSmall) },
                    textStyle = MaterialTheme.typography.headlineSmall,
                    singleLine = true,
                    colors = plain,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = { Text("Write whatever is on your mind…") },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = plain,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp)
                        .focusRequester(focus),
                )
                Text(
                    "${body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }} words · saved only on this phone",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, bottom = 24.dp),
                )
                Spacer(Modifier.size(8.dp))
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard this entry?") },
            text = { Text("What you wrote hasn’t been saved.") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; onBack() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep writing") } },
        )
    }
}
