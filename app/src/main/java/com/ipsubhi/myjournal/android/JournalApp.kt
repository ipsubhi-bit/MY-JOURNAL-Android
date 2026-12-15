package com.ipsubhi.myjournal.android

import android.app.Application
import com.ipsubhi.myjournal.android.data.JournalRepository

class JournalApp : Application() {
    lateinit var repo: JournalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = JournalRepository(this)
    }
}
