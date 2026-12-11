package com.rain.browser

import android.app.Application
import android.os.Build
import android.webkit.WebView
import com.rain.core.hub.RainHub

/**
 * Application composition root.
 *
 * The HUB is initialized here. Feature modules are registered in this class
 * before start() as they are introduced in their implementation phases.
 */
class RainApplication : Application() {
    var rainHub: RainHub? = null
        private set

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            Application.getProcessName() == "$packageName:private"
        ) {
            WebView.setDataDirectorySuffix(PRIVATE_DATA_DIRECTORY_SUFFIX)
        }
    }

    override fun onCreate() {
        super.onCreate()

        // The private WebView process must not start the application-wide module graph.
        if (Application.getProcessName() != packageName) return

        val hub = RainHub(this)
        registerFeatureModules(hub)
        hub.start()
        rainHub = hub
    }

    private fun registerFeatureModules(hub: RainHub) {
        // Feature modules are registered here when their implementation is added.
    }

    private companion object {
        const val PRIVATE_DATA_DIRECTORY_SUFFIX = "rain_private"
    }
}
