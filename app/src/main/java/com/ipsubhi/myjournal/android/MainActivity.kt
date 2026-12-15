package com.ipsubhi.myjournal.android

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ipsubhi.myjournal.android.ui.AppRoot
import com.ipsubhi.myjournal.android.ui.screens.LockScreen
import com.ipsubhi.myjournal.android.ui.theme.MyJournalTheme
import com.ipsubhi.myjournal.android.util.Biometric

class MainActivity : FragmentActivity() {
    private val repo get() = (application as JournalApp).repo

    private var locked by mutableStateOf(false)
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        locked = repo.settings.value.lock

        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle()
            // Hide the journal from Recents and block screenshots when asked.
            LaunchedEffect(settings.secureScreen) {
                if (settings.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            MyJournalTheme(mode = settings.themeMode, dynamic = settings.dynamicColor) {
                if (locked && settings.lock) LockScreen(onUnlock = ::unlock)
                else AppRoot(repo = repo)
            }
        }
        if (locked) unlock()
    }

    fun unlock() {
        if (!Biometric.available(this)) {
            // Screen lock was removed in system settings; don't lock the person out of their own journal.
            locked = false
            return
        }
        Biometric.authenticate(this, "Unlock your journal") { ok -> if (ok) locked = false }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onRestart() {
        super.onRestart()
        // A short grace period so sharing a report or answering a permission dialog doesn't re-lock.
        if (repo.settings.value.lock && !locked && SystemClock.elapsedRealtime() - stoppedAt > 60_000) {
            locked = true
            unlock()
        }
    }
}
