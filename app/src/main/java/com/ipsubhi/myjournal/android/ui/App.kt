package com.ipsubhi.myjournal.android.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ipsubhi.myjournal.android.data.JournalRepository
import com.ipsubhi.myjournal.android.ui.screens.EntryScreen
import com.ipsubhi.myjournal.android.ui.screens.JournalScreen
import com.ipsubhi.myjournal.android.ui.screens.PrivacyScreen
import com.ipsubhi.myjournal.android.ui.screens.ShareScreen
import com.ipsubhi.myjournal.android.ui.screens.SpeakScreen
import com.ipsubhi.myjournal.android.ui.screens.WriteScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val TABS = listOf(
    Tab("journal", "Journal", Icons.Outlined.Book, Icons.Rounded.Book),
    Tab("share", "Share", Icons.Outlined.IosShare, Icons.Rounded.IosShare),
    Tab("privacy", "Privacy", Icons.Outlined.Shield, Icons.Rounded.Shield),
)

/** Navigation that writes `write`, `speak` and `entry/{id}` routes. */
class Nav(private val c: NavHostController) {
    fun write(mood: Int? = null, prompt: String? = null, id: String? = null) {
        val q = buildList {
            mood?.let { add("mood=$it") }
            prompt?.let { add("prompt=${Uri.encode(it)}") }
            id?.let { add("id=$it") }
        }.joinToString("&")
        c.navigate("write" + if (q.isEmpty()) "" else "?$q")
    }

    fun speak() = c.navigate("speak")
    fun entry(id: String) = c.navigate("entry/$id")
    fun back() = c.popBackStack()
    fun tab(route: String) = c.navigate(route) {
        popUpTo(c.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Window-size aware shell:
 *  - < 600dp (phones, Galaxy Z Flip, Fold cover screen): bottom navigation bar.
 *  - ≥ 600dp (Fold inner screen, tablets, DeX, landscape): navigation rail with FABs.
 * The Journal screen itself becomes list + detail at ≥ 840dp.
 */
@Composable
fun AppRoot(repo: JournalRepository) {
    val controller = rememberNavController()
    val nav = Nav(controller)
    val backStack by controller.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTop = route in TABS.map { it.route } || route == null
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val short = LocalConfiguration.current.screenHeightDp < 480
    val entries by repo.entries.collectAsStateWithLifecycle()

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        Row {
            if (wide) {
                AnimatedVisibility(isTop, enter = fadeIn(), exit = fadeOut()) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer, header = {
                        // Short landscape screens (e.g. Galaxy A-series sideways): smaller buttons so all tabs fit.
                        Spacer(Modifier.height(if (short) 4.dp else 8.dp))
                        if (short) {
                            SmallFloatingActionButton(onClick = { nav.write() }, containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                Icon(Icons.Rounded.Edit, "Write an entry")
                            }
                            Spacer(Modifier.height(4.dp))
                            SmallFloatingActionButton(onClick = { nav.speak() }, containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                                Icon(Icons.Rounded.Mic, "Speak an entry")
                            }
                            Spacer(Modifier.height(8.dp))
                        } else {
                            FloatingActionButton(
                                onClick = { nav.write() },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ) { Icon(Icons.Rounded.Edit, "Write an entry") }
                            Spacer(Modifier.height(12.dp))
                            FloatingActionButton(
                                onClick = { nav.speak() },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            ) { Icon(Icons.Rounded.Mic, "Speak an entry") }
                            Spacer(Modifier.height(24.dp))
                        }
                    }) {
                        TABS.forEach { t ->
                            val sel = route == t.route
                            NavigationRailItem(
                                selected = sel,
                                onClick = { nav.tab(t.route) },
                                icon = { Icon(if (sel) t.selectedIcon else t.icon, null) },
                                label = { Text(t.label) },
                            )
                        }
                    }
                }
            }
            androidx.compose.material3.Scaffold(
                modifier = Modifier.weight(1f),
                // Each screen handles the status/navigation bar insets itself; this only reserves the bottom bar.
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.surface,
                bottomBar = {
                    if (!wide) AnimatedVisibility(
                        isTop,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            TABS.forEach { t ->
                                val sel = route == t.route
                                NavigationBarItem(
                                    selected = sel,
                                    onClick = { nav.tab(t.route) },
                                    icon = { Icon(if (sel) t.selectedIcon else t.icon, null) },
                                    label = { Text(t.label) },
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!wide && route == "journal" && entries.isNotEmpty()) {
                        ExtendedFloatingActionButton(
                            onClick = { nav.write() },
                            icon = { Icon(Icons.Rounded.Edit, null) },
                            text = { Text("Write") },
                        )
                    }
                },
            ) { padding ->
                NavHost(
                    navController = controller,
                    startDestination = "journal",
                    enterTransition = { slideInHorizontally(tween(300)) { it / 6 } + fadeIn(tween(300)) },
                    exitTransition = { fadeOut(tween(150)) },
                    popEnterTransition = { fadeIn(tween(300)) },
                    popExitTransition = { slideOutHorizontally(tween(250)) { it / 6 } + fadeOut(tween(200)) },
                ) {
                    composable("journal", enterTransition = { fadeIn(tween(250)) }, exitTransition = { fadeOut(tween(150)) }) {
                        JournalScreen(repo, nav, padding)
                    }
                    composable("share", enterTransition = { fadeIn(tween(250)) }, exitTransition = { fadeOut(tween(150)) }) {
                        ShareScreen(repo, padding)
                    }
                    composable("privacy", enterTransition = { fadeIn(tween(250)) }, exitTransition = { fadeOut(tween(150)) }) {
                        PrivacyScreen(repo, padding)
                    }
                    composable(
                        "write?mood={mood}&prompt={prompt}&id={id}",
                        arguments = listOf(
                            navArgument("mood") { type = NavType.IntType; defaultValue = 0 },
                            navArgument("prompt") { type = NavType.StringType; nullable = true },
                            navArgument("id") { type = NavType.StringType; nullable = true },
                        ),
                    ) { b ->
                        WriteScreen(
                            repo = repo,
                            initialMood = b.arguments?.getInt("mood")?.takeIf { it in 1..5 },
                            prompt = b.arguments?.getString("prompt"),
                            editId = b.arguments?.getString("id"),
                            onDone = { id ->
                                controller.popBackStack()
                                if (id != null && !wide) nav.entry(id)
                            },
                            onBack = { controller.popBackStack() },
                        )
                    }
                    composable("speak") {
                        SpeakScreen(
                            repo = repo,
                            onDone = { id ->
                                controller.popBackStack()
                                if (id != null && !wide) nav.entry(id)
                            },
                            onBack = { controller.popBackStack() },
                        )
                    }
                    composable("entry/{id}") { b ->
                        EntryScreen(repo, nav, b.arguments?.getString("id").orEmpty())
                    }
                }
            }
        }
    }
}
