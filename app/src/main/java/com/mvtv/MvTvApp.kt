package com.mvtv

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.datastore.preferences.preferencesDataStore
import com.mvtv.data.AppRepository
import com.mvtv.data.SettingsRepository
import com.mvtv.platform.AndroidPackageSource
import com.mvtv.platform.AppLauncher
import com.mvtv.platform.IconLoader
import com.mvtv.platform.WallpaperStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val android.content.Context.settingsStore by preferencesDataStore("settings")

/** Hand-wired dependencies; the graph is small enough not to need a DI framework. */
class AppContainer(app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(app.settingsStore)
    val apps = AppRepository(AndroidPackageSource(app), scope)
    val launcher = AppLauncher(app)
    val icons = IconLoader(app)
    val wallpapers = WallpaperStore(app)
}

class MvTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.apps.start()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Release artwork once the launcher is off screen; it is cheap to decode again.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) container.icons.trim()
    }
}
