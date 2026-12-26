package com.example

import android.app.Application
import com.example.data.parser.DocumentExtractor

class AnchorMathApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        DocumentExtractor.initPdfBox(this)
        container = AppContainer(this)
    }
}
