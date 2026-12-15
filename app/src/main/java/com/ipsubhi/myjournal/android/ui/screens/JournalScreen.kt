package com.ipsubhi.myjournal.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ipsubhi.myjournal.android.data.Entry
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.ui.Nav
import com.ipsubhi.myjournal.android.ui.components.DayMood
import com.ipsubhi.myjournal.android.ui.components.EntryCard
import com.ipsubhi.myjournal.android.ui.components.IconBadgeRow
import com.ipsubhi.myjournal.android.ui.components.MoodPicker
import com.ipsubhi.myjournal.android.ui.components.MoodStrip
import com.ipsubhi.myjournal.android.ui.components.SectionCard
import com.ipsubhi.myjournal.android.ui.components.SectionTitle
import com.ipsubhi.myjournal.android.util.Dates
import com.ipsubhi.myjournal.android.util.Reflect

/**
 * Pixel's large collapsing title on normal screens; a compact bar on short ones
 * (phones in landscape such as the Galaxy A11, Z Flip cover/landscape) so content isn't squeezed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, scroll: androidx.compose.material3.TopAppBarScrollBehavior) {
    val colors = TopAppBarDefaults.largeTopAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    )
    if (LocalConfiguration.current.screenHeightDp < 480) {
        androidx.compose.material3.TopAppBar(
            title = { Text(title) },
            scrollBehavior = scroll,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
    } else {
        LargeTopAppBar(title = { Text(title) }, scrollBehavior = scroll, colors = colors)
    }
}

/** Bottom space so content clears the bottom bar (phones) or the gesture/3-button bar (wide). */
@Composable
fun bottomSpace(outer: PaddingValues, extra: Dp = 24.dp): Dp {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return maxOf(outer.calculateBottomPadding(), nav) + extra
}

private fun groupByDay(entries: List<Entry>): List<Pair<String, List<Entry>>> =
    entries.groupBy { Dates.startOfDay(it.createdAt) }.toList().map { (day, items) -> Dates.dayLabel(day) to items }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(repo: JournalRepository, nav: Nav, outer: PaddingValues) {
    val entries by repo.entries.collectAsStateWithLifecycle()
    val width = LocalConfiguration.current.screenWidthDp
    // Galaxy Z Fold inner screen / tablets / DeX: list and the open entry side by side.
    if (width >= 840 && entries.isNotEmpty()) {
        SplitJournal(repo, nav, entries, outer)
        return
    }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = { AppTopBar("Journal", scroll) },
    ) { inner ->
        val dir = LocalLayoutDirection.current
        LazyColumn(
            contentPadding = PaddingValues(
                start = inner.calculateStartPadding(dir) + 16.dp,
                end = inner.calculateEndPadding(dir) + 16.dp,
                top = inner.calculateTopPadding(),
                bottom = bottomSpace(outer, 96.dp),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            val twoColumn = width >= 600
            item(key = "today") {
                if (twoColumn) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TodayCard(entries, nav, Modifier.weight(1f))
                        PromptsCard(entries, nav, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TodayCard(entries, nav)
                        PromptsCard(entries, nav)
                    }
                }
            }
            if (entries.isEmpty()) item(key = "welcome") { Welcome() }
            groupByDay(entries).forEach { (label, items) ->
                item(key = "h-$label") {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp),
                    )
                }
                items(items, key = { it.id }) { e ->
                    EntryCard(e, onClick = { nav.entry(e.id) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun SplitJournal(repo: JournalRepository, nav: Nav, entries: List<Entry>, outer: PaddingValues) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val current = entries.firstOrNull { it.id == selectedId } ?: entries.first()
    val dir = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    Row(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .width(400.dp)
                .fillMaxHeight(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 12.dp,
                top = safe.calculateTopPadding() + 16.dp,
                bottom = bottomSpace(outer),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("Journal", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)) }
            item { TodayCard(entries, nav) }
            item { PromptsCard(entries, nav, compact = true) }
            groupByDay(entries).forEach { (label, items) ->
                item(key = "h-$label") {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
                }
                items(items, key = { it.id }) { e ->
                    EntryCard(e, selected = e.id == current.id, onClick = { selectedId = e.id }, modifier = Modifier.animateItem())
                }
            }
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(end = safe.calculateEndPadding(dir))
        ) {
            AnimatedContent(current.id, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "pane") { id ->
                val e = entries.firstOrNull { it.id == id }
                if (e != null) EntryDetail(
                    repo = repo,
                    entry = e,
                    onEdit = { nav.write(id = e.id) },
                    onDeleted = { selectedId = null },
                    contentPadding = PaddingValues(
                        start = 24.dp, end = 24.dp,
                        top = safe.calculateTopPadding() + 16.dp,
                        bottom = bottomSpace(outer),
                    ),
                    showTopBar = false,
                )
            }
        }
    }
}

@Composable
private fun TodayCard(entries: List<Entry>, nav: Nav, modifier: Modifier = Modifier) {
    val now = remember { System.currentTimeMillis() }
    val today = Dates.startOfDay(now)
    val streak = Dates.streak(entries.map { it.createdAt })
    val wroteToday = entries.any { it.createdAt >= today }
    val week = (0 until 7).map { i ->
        val day = Dates.addDays(today, i - 6)
        val items = entries.filter { Dates.startOfDay(it.createdAt) == day }
        val moods = items.mapNotNull { it.mood }
        DayMood(
            label = Dates.weekdayLetter(day),
            hasEntry = items.isNotEmpty(),
            mood = if (moods.isEmpty()) null else Math.round(moods.average()).toInt(),
            isToday = i == 6,
        )
    }
    SectionCard(modifier) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(Dates.longDate(now), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (wroteToday) "Anything else on your mind?" else "How are you today?",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            if (streak > 0) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "$streak ${if (streak == 1) "day" else "days"}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }
        MoodPicker(value = null, onChange = { m -> if (m != null) nav.write(mood = m) })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { nav.write() },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(Icons.Rounded.Edit, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(8.dp))
                Text("Write", style = MaterialTheme.typography.titleSmall)
            }
            FilledTonalButton(
                onClick = { nav.speak() },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
            ) {
                Icon(Icons.Rounded.Mic, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(8.dp))
                Text("Speak", style = MaterialTheme.typography.titleSmall)
            }
        }
        if (entries.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            MoodStrip(week)
        }
    }
}

@Composable
private fun PromptsCard(entries: List<Entry>, nav: Nav, modifier: Modifier = Modifier, compact: Boolean = false) {
    val prompts = Reflect.prompts(entries, if (compact) 2 else 3)
    if (prompts.isEmpty()) return
    SectionCard(modifier) {
        SectionTitle(
            Icons.Rounded.QuestionAnswer,
            if (prompts.any { it.second != null }) "Questions from your journal" else "Something to write about",
        )
        // Pixel-settings style grouped list: big outer corners, small inner ones, 2dp gaps.
        Column(Modifier.clip(MaterialTheme.shapes.large), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            prompts.forEach { (text, _) ->
                ListItem(
                    headlineContent = { Text(text, style = MaterialTheme.typography.bodyLarge) },
                    trailingContent = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Write about this", tint = MaterialTheme.colorScheme.primary) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable { nav.write(prompt = text) },
                )
            }
        }
    }
}

@Composable
private fun Welcome() {
    SectionCard {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onPrimary) }
        }
        Text("Your private daily journal", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Everything stays on this phone. No account, no cloud, no internet access at all. Nothing is shared unless you share it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        IconBadgeRow(Icons.Rounded.Edit, "Write or speak a few minutes each day — whatever is on your mind.")
        IconBadgeRow(Icons.Rounded.AutoAwesome, "Get gentle questions to think about next time.")
        IconBadgeRow(Icons.Rounded.Insights, "Watch your moods and themes over the week.")
        IconBadgeRow(Icons.Rounded.IosShare, "Share a report with your therapist — only when you choose to.")
    }
}
