package com.mvtv

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.mvtv.platform.AndroidPackageSource
import com.mvtv.ui.LauncherViewModel
import com.mvtv.ui.Screen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PackageDiscoveryTest {
    private val app = ApplicationProvider.getApplicationContext<MvTvApp>()
    private val packages = shadowOf(app.packageManager)
    private val source = AndroidPackageSource(app)

    private fun install(pkg: String, activity: String, category: String) {
        val component = ComponentName(pkg, activity)
        packages.addOrUpdateActivity(
            ActivityInfo().apply {
                packageName = pkg
                name = activity
                exported = true
                enabled = true
                applicationInfo = ApplicationInfo().apply { packageName = pkg }
            },
        )
        packages.addIntentFilterForActivity(
            component,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(category) },
        )
    }

    @Test
    fun `finds TV and phone launchers, one entry per package, preferring TV`() = runBlocking {
        install("tv.only", "tv.only.Tv", Intent.CATEGORY_LEANBACK_LAUNCHER)
        install("phone.only", "phone.only.Main", Intent.CATEGORY_LAUNCHER)
        install("both", "both.Phone", Intent.CATEGORY_LAUNCHER)
        install("both", "both.Tv", Intent.CATEGORY_LEANBACK_LAUNCHER)

        val found = source.queryAll().associateBy { it.packageName }

        assertEquals(setOf("tv.only", "phone.only", "both"), found.keys)
        assertTrue(found.getValue("tv.only").isTvApp)
        assertFalse(found.getValue("phone.only").isTvApp)
        assertEquals("both.Tv", found.getValue("both").activityName)
    }

    @Test
    fun `does not list itself`() = runBlocking {
        install(app.packageName, "${app.packageName}.MainActivity", Intent.CATEGORY_LEANBACK_LAUNCHER)
        assertNull(source.query(app.packageName))
    }

    @Test
    fun `missing and launcher-less packages yield nothing`() = runBlocking {
        packages.addActivityIfNotPresent(ComponentName("service.only", "service.only.Settings"))
        assertNull(source.query("service.only"))
        assertNull(source.query("not.installed"))
    }

    @Test
    fun `asks only for network state, and can see launchable apps`() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions.orEmpty().toSet()
        assertTrue(android.Manifest.permission.ACCESS_NETWORK_STATE in requested)
        assertFalse(android.Manifest.permission.INTERNET in requested)
        assertFalse("android.permission.QUERY_ALL_PACKAGES" in requested)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavigationStateTest {
    private val app = ApplicationProvider.getApplicationContext<MvTvApp>()

    @Test
    fun `screen survives process recreation`() {
        val saved = SavedStateHandle()
        LauncherViewModel(app.container, saved).navigate(Screen.SETTINGS)
        assertEquals(Screen.SETTINGS, LauncherViewModel(app.container, saved).screen.value)
    }

    @Test
    fun `home button returns to the home screen, and only restarts when already there`() {
        val viewModel = LauncherViewModel(app.container, SavedStateHandle())
        viewModel.navigate(Screen.ALL_APPS)
        viewModel.goHome(alreadyInFront = false)
        assertEquals(Screen.HOME, viewModel.screen.value)
        assertEquals(0, viewModel.homePresses.value)
        viewModel.goHome(alreadyInFront = true)
        assertEquals(1, viewModel.homePresses.value)
    }
}
