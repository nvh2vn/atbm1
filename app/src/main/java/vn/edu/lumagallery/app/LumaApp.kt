package vn.edu.lumagallery.app

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import vn.edu.lumagallery.core.model.TrimReason

class LumaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        val reason = when {
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE || level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> TrimReason.CRITICAL
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE || level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> TrimReason.MODERATE
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> TrimReason.UI_HIDDEN
            else -> return
        }
        container.pipeline.trimMemory(reason)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onConfigurationChanged(newConfig: Configuration) = super.onConfigurationChanged(newConfig)
}
