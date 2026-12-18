package io.github.aniketsinghwork.drakdu.android

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import io.github.aniketsinghwork.drakdu.AndroidScratchStorage

class DrakduApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        // Sweep any orphaned temp files left behind by a killed process or crash.
        AndroidScratchStorage(applicationContext).sweepOrphans()
    }
}
