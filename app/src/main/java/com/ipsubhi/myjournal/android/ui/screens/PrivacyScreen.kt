package com.ipsubhi.myjournal.android.ui.screens

import android.os.Build
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.data.ThemeMode
import com.ipsubhi.myjournal.android.ui.components.IconBadgeRow
import com.ipsubhi.myjournal.android.ui.components.SectionCard
import com.ipsubhi.myjournal.android.ui.components.SectionTitle
import com.ipsubhi.myjournal.android.util.Biometric
import com.ipsubhi.myjournal.android.util.Reports

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(repo: JournalRepository, outer: PaddingValues) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = { AppTopBar("Privacy", scroll) },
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
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PromiseCard(); LockCard(repo); SupportCard()
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppearanceCard(repo); DataCard(repo)
                    }
                }
            } else {
                item { Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PromiseCard(); LockCard(repo); AppearanceCard(repo); DataCard(repo); SupportCard()
                } }
            }
        }
    }
}

@Composable
private fun PromiseCard() {
    SectionCard {
        SectionTitle(Icons.Rounded.Shield, "Stays on this phone")
        IconBadgeRow(Icons.Rounded.Storage, "Entries are stored only in My Journal’s private storage on this phone.")
        IconBadgeRow(Icons.Rounded.CloudOff, "The app has no internet permission. It can’t upload anything, even by mistake.")
        IconBadgeRow(Icons.Rounded.Backup, "Left out of Google and Samsung Cloud backups and phone-to-phone transfer (Smart Switch).")
        IconBadgeRow(Icons.Rounded.Mic, "Speaking uses your phone’s speech service, on-device whenever the phone supports it.")
        IconBadgeRow(Icons.Rounded.IosShare, "Your therapist report leaves the phone only when you share it yourself.")
    }
}

@Composable
private fun LockCard(repo: JournalRepository) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val settings by repo.settings.collectAsStateWithLifecycle()
    val canLock = activity != null && Biometric.available(activity)
    SectionCard {
        SectionTitle(Icons.Rounded.Lock, "Lock & screen privacy")
        ToggleRow(
            "App lock",
            if (canLock) "Fingerprint, face unlock, or your PIN / pattern to open My Journal"
            else "Set up a screen lock in your phone’s Settings to use this",
            settings.lock,
        ) { on ->
            if (activity == null || !canLock) return@ToggleRow
            // Confirm it's really you before changing the lock.
            Biometric.authenticate(activity, if (on) "Turn on app lock" else "Turn off app lock") { ok ->
                if (ok) repo.setFlag("lock", on)
            }
        }
        ToggleRow(
            "Hide in Recents",
            "Blanks the app in the Recents screen and blocks screenshots and screen recording",
            settings.secureScreen,
        ) { repo.setFlag("secureScreen", it) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Fingerprint, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(
                "After 1 minute away, the app locks again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard(repo: JournalRepository) {
    val settings by repo.settings.collectAsStateWithLifecycle()
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    SectionCard {
        SectionTitle(Icons.Rounded.Palette, "Appearance")
        val modes = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { i, (mode, label) ->
                SegmentedButton(
                    selected = settings.themeMode == mode,
                    onClick = { repo.setRaw("themeMode", mode.name) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                    label = { Text(label) },
                )
            }
        }
        ToggleRow(
            "Wallpaper colors",
            if (dynamicSupported) "Match your wallpaper (Material You on Pixel, Color palette on Galaxy)"
            else "Needs Android 12 or later",
            settings.dynamicColor && dynamicSupported,
        ) { if (dynamicSupported) repo.setFlag("dynamicColor", it) }
    }
}

@Composable
private fun DataCard(repo: JournalRepository) {
    val context = LocalContext.current
    val entries by repo.entries.collectAsStateWithLifecycle()
    val settings by repo.settings.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    val size = Formatter.formatShortFileSize(context, repo.storageBytes(context))

    SectionCard {
        SectionTitle(Icons.Rounded.Storage, "Your data")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DataStat("${entries.size}", "entries", Modifier.weight(1f))
            DataStat(size, "on this phone", Modifier.weight(1f))
        }
        OutlinedButton(
            onClick = {
                runCatching {
                    val f = Reports.writeText(context, "my-journal-export.json", repo.exportJson())
                    Reports.shareFile(context, f, "application/json", "Save a copy of your journal")
                }.onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_LONG).show() }
            },
            enabled = entries.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Export a copy (JSON)")
        }
        Text(
            "Save it to My Files, Files by Google, or a USB drive. It isn’t encrypted, so keep it somewhere safe.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { confirm = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.DeleteForever, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Delete everything")
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            icon = { Icon(Icons.Rounded.DeleteForever, null) },
            title = { Text("Delete everything?") },
            text = {
                Text(
                    "All ${entries.size} entries, your answers, your “to talk about” list and settings will be permanently erased from this phone. This can’t be undone.",
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    val wipe = { repo.wipeAll(); Toast.makeText(context, "Everything was deleted", Toast.LENGTH_SHORT).show() }
                    val activity = context as? FragmentActivity
                    if (settings.lock && activity != null && Biometric.available(activity)) {
                        Biometric.authenticate(activity, "Delete everything") { ok -> if (ok) wipe() }
                    } else wipe()
                }) { Text("Delete everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DataStat(value: String, label: String, modifier: Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SupportCard() {
    SectionCard {
        SectionTitle(Icons.Rounded.Favorite, "If things feel like too much", tint = MaterialTheme.colorScheme.tertiary)
        Text(
            "My Journal isn’t a therapist and can’t help in an emergency. If you’re thinking about harming yourself or someone else, " +
                "please contact your therapist, your local emergency number, or a crisis line right away.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(32.dp)) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(88.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(40.dp))
                    }
                }
                Text("My Journal is locked", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Use your fingerprint, face, or screen lock to open your journal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onUnlock, modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Rounded.Fingerprint, null); Spacer(Modifier.width(8.dp)); Text("Unlock")
                }
            }
        }
    }
}
