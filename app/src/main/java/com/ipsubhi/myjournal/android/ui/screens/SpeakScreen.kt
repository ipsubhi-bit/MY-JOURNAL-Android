package com.ipsubhi.myjournal.android.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ipsubhi.myjournal.android.data.EntryKind
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.ui.components.MoodPicker
import com.ipsubhi.myjournal.android.util.Dates
import kotlinx.coroutines.delay
import java.util.Locale

private fun recognizerIntent(context: Context) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
    // Let people pause to think without the recognizer stopping right away.
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakScreen(repo: JournalRepository, onDone: (String?) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var transcript by rememberSaveable { mutableStateOf("") }
    var partial by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var mood by rememberSaveable { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var level by remember { mutableFloatStateOf(0f) }
    var spokenMs by rememberSaveable { mutableLongStateOf(0L) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    val hasPermission = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val onDeviceAvailable = remember {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
    }
    val anyAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) || onDeviceAvailable }
    var useOnDevice by remember { mutableStateOf(onDeviceAvailable) }

    // Recognizer lives as long as this screen; recreated if we fall back from on-device.
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun append(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        transcript = if (transcript.isBlank()) t.replaceFirstChar { it.titlecase(Locale.getDefault()) }
        else transcript.trimEnd() + (if (transcript.trimEnd().endsWith(".")) " " else ". ") + t.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }

    fun stopTimer() {
        if (startedAt > 0) spokenMs += SystemClock.elapsedRealtime() - startedAt
        startedAt = 0
    }

    lateinit var start: () -> Unit

    val listener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { error = null }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) { level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) {
                partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
            override fun onResults(results: Bundle?) {
                append(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
                partial = ""
                if (listening) start() // keep going: continuous dictation
            }
            override fun onError(code: Int) {
                partial = ""
                when (code) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        if (listening) start()
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> if (listening) start()
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        listening = false; stopTimer(); error = "Microphone permission is needed to speak an entry."
                    }
                    else -> {
                        // On-device model missing for this language (common right after setup on Galaxy phones):
                        // fall back to the phone's standard speech service, still preferring offline.
                        if (useOnDevice) {
                            useOnDevice = false
                            recognizer?.destroy()
                            recognizer = null
                            if (listening) start()
                        } else {
                            listening = false; stopTimer()
                            error = "Speech recognition stopped (code $code). You can keep going, or type instead."
                        }
                    }
                }
            }
        }
    }

    start = {
        val r = recognizer ?: (
            if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            else SpeechRecognizer.createSpeechRecognizer(context)
            ).also { it.setRecognitionListener(listener); recognizer = it }
        runCatching { r.startListening(recognizerIntent(context)) }.onFailure {
            listening = false; stopTimer(); error = "Couldn’t start speech recognition: ${it.message}"
        }
    }

    DisposableEffect(Unit) {
        onDispose { recognizer?.destroy() }
    }

    fun begin() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        listening = true
        startedAt = SystemClock.elapsedRealtime()
        start()
    }

    fun pause() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        listening = false
        stopTimer()
        recognizer?.stopListening()
        if (partial.isNotBlank()) { append(partial); partial = "" }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) begin() else error = "Microphone permission was denied. You can allow it in Settings › Apps › My Journal › Permissions."
    }

    // Fallback: the system voice-typing dialog (Google or Samsung), for phones without a recognition service binding.
    val voiceTyping = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            append(res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty())
        }
    }

    // Live timer
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(listening) {
        while (listening) { now = SystemClock.elapsedRealtime(); delay(250) }
    }
    val elapsed = spokenMs + if (listening && startedAt > 0) now - startedAt else 0

    val dirty = transcript.isNotBlank() || partial.isNotBlank()
    BackHandler(enabled = dirty) { confirmDiscard = true }

    val save = {
        if (listening) pause()
        val e = composeEntry(repo, null, "", transcript, mood, EntryKind.VOICE, null, elapsed)
        repo.saveEntry(e)
        onDone(e.id)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Speak") },
                navigationIcon = {
                    IconButton(onClick = { if (dirty) confirmDiscard = true else onBack() }) { Icon(Icons.Rounded.Close, "Close") }
                },
                actions = {
                    Button(onClick = save, enabled = transcript.isNotBlank() && !listening, modifier = Modifier.padding(end = 8.dp)) { Text("Save") }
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
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(if (useOnDevice) "Speech is processed on this phone" else "Uses your phone’s speech service (offline when possible)") },
                    leadingIcon = { Icon(if (useOnDevice) Icons.Rounded.Lock else Icons.Rounded.PhoneAndroid, null, Modifier.size(18.dp)) },
                )

                Orb(listening = listening, level = level, onClick = {
                    when {
                        listening -> pause()
                        !anyAvailable -> error = "No speech service found on this phone. Use voice typing or type instead."
                        hasPermission() -> begin()
                        else -> permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                })

                Text(
                    Dates.duration(elapsed),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (listening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    when {
                        listening -> "Listening… tap to pause"
                        transcript.isBlank() -> "Tap the microphone and say what’s on your mind"
                        else -> "Paused · tap to keep going, or edit below"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                AnimatedVisibility(error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }

                if (!listening) {
                    OutlinedButton(onClick = {
                        runCatching { voiceTyping.launch(recognizerIntent(context)) }
                            .onFailure { error = "Voice typing isn’t available on this phone." }
                    }) {
                        Icon(Icons.Rounded.KeyboardVoice, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Use voice typing instead")
                    }
                }

                OutlinedTextField(
                    value = if (listening && partial.isNotBlank()) (transcript + " " + partial).trim() else transcript,
                    onValueChange = { if (!listening) transcript = it },
                    readOnly = listening,
                    label = { Text("Your words") },
                    placeholder = { Text("What you say appears here.") },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp),
                )

                Text("How are you feeling?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                MoodPicker(value = mood, onChange = { mood = it })
                Spacer(Modifier.size(24.dp))
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard this entry?") },
            text = { Text("What you said hasn’t been saved.") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; if (listening) pause(); onBack() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep going") } },
        )
    }
}

@Composable
private fun Orb(listening: Boolean, level: Float, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(1f, 1.35f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "ring")
    val voice by animateFloatAsState(if (listening) 1f + level * 0.25f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "voice")
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        if (listening) {
            Box(
                Modifier
                    .size(120.dp)
                    .scale(ring * voice)
                    .alpha(0.25f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
            )
            Box(
                Modifier
                    .size(120.dp)
                    .scale(voice * 1.12f)
                    .alpha(0.35f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
            )
        }
        LargeFloatingActionButton(
            onClick = onClick,
            shape = if (listening) MaterialTheme.shapes.extraLarge else CircleShape,
            containerColor = if (listening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = if (listening) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Icon(if (listening) Icons.Rounded.Pause else Icons.Rounded.Mic, if (listening) "Pause" else "Start speaking", Modifier.size(40.dp))
        }
    }
}
