package com.parisara.cycle

import android.app.Application
import android.content.Context
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import org.osmdroid.config.Configuration

@HiltAndroidApp
class ParisaraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // osmdroid: set a meaningful User-Agent (required by OSM tile servers)
        // and keep tile cache inside the app's private files dir so we don't
        // need any storage permissions on modern Android.
        val prefs = getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        Configuration.getInstance().apply {
            load(this@ParisaraApp, prefs)
            userAgentValue = packageName
            osmdroidBasePath = File(filesDir, "osmdroid")
            osmdroidTileCache = File(filesDir, "osmdroid/tiles")
        }
    }
}
