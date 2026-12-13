package com.mvtv.platform

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.mvtv.MainActivity

/**
 * Opt-in fallback for TVs that ignore the chosen home app: when the stock home screen appears,
 * bring MvTV to the front. Off until the user enables it in the TV's accessibility settings.
 *
 * It only receives window changes from the packages listed in res/xml/home_redirect.xml and
 * cannot read window content.
 */
class HomeRedirectService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        // Only the home screen itself: profile pickers and sign-in pages stay reachable.
        if (event.className?.toString() !in STOCK_HOME_SCREENS) return
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun onInterrupt() = Unit

    private companion object {
        val STOCK_HOME_SCREENS = setOf(
            "com.google.android.apps.tv.launcherx.home.HomeActivity",
            "com.google.android.tvlauncher.MainActivity",
        )
    }
}
