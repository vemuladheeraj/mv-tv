package com.mvtv

import android.view.KeyEvent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mvtv.domain.Favourites
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Drives the real activity with remote-control key events. Assumes a TV without Netflix installed
 * (true for the stock Android TV emulator image) and resets the launcher's preferences.
 */
@RunWith(AndroidJUnit4::class)
class RemoteNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<MvTvApp>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launch() {
        runBlocking { app.container.settings.reset() }
        // A TV has no touch screen; in touch mode nothing can take focus.
        instrumentation.setInTouchMode(false)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForFocus("Netflix")
    }

    @After
    fun close() {
        scenario.close()
    }

    private fun press(vararg keys: Int) = keys.forEach {
        instrumentation.sendKeyDownUpSync(it)
        compose.waitForIdle()
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The focused node is the element itself or an ancestor of its label. */
    private fun focused(label: String) =
        isFocused() and (hasContentDescription(label) or androidx.compose.ui.test.hasText(label) or
            androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText(label)))

    private fun waitForFocus(label: String) = waitFor(focused(label))

    @Test
    fun leftAndRightWalkTheFavouritesAndStopAtTheEnds() {
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        waitForFocus("Netflix")
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        waitForFocus("Prime Video")
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT)
        waitForFocus("YouTube")
    }

    @Test
    fun upReachesTheTopBarAndDownReturns() {
        press(KeyEvent.KEYCODE_DPAD_UP)
        waitForFocus("All apps")
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        waitForFocus("Netflix")
    }

    @Test
    fun panelTrapsFocusAndBackRestoresTheCard() {
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        waitForFocus("Get from Play Store")
        press(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT)
        waitForFocus("Get from Play Store")
        press(KeyEvent.KEYCODE_BACK)
        waitForFocus("Netflix")
    }

    @Test
    fun menuKeyOpensOptionsAndRemovingMovesFocusToTheNeighbour() {
        press(KeyEvent.KEYCODE_MENU)
        waitForFocus("Get from Play Store")
        // Get, use installed, move left, move right, remove.
        repeat(4) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        waitForFocus("Remove from favourites")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        waitForFocus("Prime Video")
        val stored = runBlocking { app.container.settings.settings.first().favourites }
        assert(stored == Favourites.defaults - "shortcut:netflix") { stored.toString() }
    }

    /** Uses the emulator image's first two apps by name. */
    @Test
    fun hidingAnAppInTheGridFocusesTheOneThatTakesItsPlace() {
        val apps = runBlocking { app.container.apps.apps.first { it != null }!! }
            .sortedBy { it.label.lowercase() }
        press(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER)
        waitForFocus(apps[0].label)
        press(KeyEvent.KEYCODE_MENU)
        waitForFocus("Open")
        // Open, add to favourites, hide.
        press(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)
        waitForFocus(apps[1].label)
    }

    @Test
    fun allAppsOpensAndBackReturnsToTheSameButton() {
        press(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER)
        waitFor(hasTestTag("all-apps"))
        press(KeyEvent.KEYCODE_BACK)
        waitForFocus("All apps")
        compose.onNodeWithTag("home").assertIsDisplayed()
    }

    @Test
    fun settingsCanBeUsedEntirelyWithTheRemote() {
        press(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER)
        waitForFocus("Appearance")
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        waitForFocus("Theme")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithText("Onyx").assertIsDisplayed()
        press(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)
        waitForFocus("Appearance")
        press(KeyEvent.KEYCODE_BACK)
        waitForFocus("Settings")
    }

    @Test
    fun focusSurvivesActivityRecreation() {
        press(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER)
        waitFor(hasTestTag("all-apps"))
        scenario.recreate()
        waitFor(hasTestTag("all-apps"))
        waitFor(isFocused())
    }

    private companion object {
        const val TIMEOUT = 20_000L
    }
}
