package com.mvtv.platform

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import com.mvtv.data.PackageSource
import com.mvtv.domain.AppCategory
import com.mvtv.domain.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/**
 * Discovery through PackageManager (TV and phone launcher activities); change events through
 * LauncherApps, which needs no manifest receiver and no background service.
 */
class AndroidPackageSource(private val context: Context) : PackageSource {
    private val pm: PackageManager = context.packageManager

    override suspend fun queryAll(): List<AppEntry> = withContext(Dispatchers.IO) { discover(null) }

    override suspend fun query(packageName: String): AppEntry? =
        withContext(Dispatchers.IO) { discover(packageName).firstOrNull() }

    private fun discover(packageName: String?): List<AppEntry> {
        val tv = activities(Intent.CATEGORY_LEANBACK_LAUNCHER, packageName)
        val phone = activities(Intent.CATEGORY_LAUNCHER, packageName)
        val found = LinkedHashMap<String, AppEntry>()
        // TV activities first so they win over the phone activity of the same package.
        tv.forEach { toEntry(it, isTvApp = true)?.let { e -> found.putIfAbsent(e.packageName, e) } }
        phone.forEach { toEntry(it, isTvApp = false)?.let { e -> found.putIfAbsent(e.packageName, e) } }
        found.remove(context.packageName)
        return found.values.toList()
    }

    private fun activities(category: String, packageName: String?): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        if (packageName != null) intent.setPackage(packageName)
        return if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    private fun toEntry(info: ResolveInfo, isTvApp: Boolean): AppEntry? {
        val activity = info.activityInfo ?: return null
        if (!activity.exported || !activity.enabled) return null
        val pkg = activity.packageName
        // The package can disappear between the query and this call.
        val install = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
        return AppEntry(
            packageName = pkg,
            activityName = activity.name,
            label = info.loadLabel(pm).toString(),
            category = category(activity.applicationInfo),
            isTvApp = isTvApp,
            firstInstallTime = install?.firstInstallTime ?: 0,
            lastUpdateTime = install?.lastUpdateTime ?: 0,
        )
    }

    private fun category(info: ApplicationInfo): AppCategory {
        @Suppress("DEPRECATION")
        if (info.flags and ApplicationInfo.FLAG_IS_GAME != 0) return AppCategory.GAMES
        if (Build.VERSION.SDK_INT < 26) return AppCategory.OTHER
        return when (info.category) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_VIDEO -> AppCategory.VIDEO
            ApplicationInfo.CATEGORY_AUDIO -> AppCategory.MUSIC
            else -> AppCategory.OTHER
        }
    }

    override fun changes(): Flow<String> = callbackFlow {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val callback = object : LauncherApps.Callback() {
            private fun emit(vararg names: String) = names.forEach { trySend(it) }
            override fun onPackageRemoved(packageName: String, user: UserHandle) { emit(packageName) }
            override fun onPackageAdded(packageName: String, user: UserHandle) { emit(packageName) }
            override fun onPackageChanged(packageName: String, user: UserHandle) { emit(packageName) }
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                emit(*packageNames)
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                emit(*packageNames)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { launcherApps.unregisterCallback(callback) }
    }.buffer(Channel.UNLIMITED)
}
