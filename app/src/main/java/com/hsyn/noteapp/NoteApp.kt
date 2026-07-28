package com.hsyn.noteapp

import android.app.Application
import com.hsyn.noteapp.di.ServiceLocator

/**
 * Uygulama basladiginda bir kez calisir.
 * Veritabani ve depolar burada kurulur ki ekranlar hazir bulsun.
 */
class NoteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
