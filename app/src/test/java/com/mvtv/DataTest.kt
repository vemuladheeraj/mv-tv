package com.mvtv

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.mvtv.data.AppRepository
import com.mvtv.data.PackageSource
import com.mvtv.data.SettingsRepository
import com.mvtv.domain.AccentId
import com.mvtv.domain.AppEntry
import com.mvtv.domain.BuiltInWallpaper
import com.mvtv.domain.CardSize
import com.mvtv.domain.LauncherSettings
import com.mvtv.domain.MotionLevel
import com.mvtv.domain.SortOrder
import com.mvtv.domain.ThemeId
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private class FakePackages(vararg initial: String) : PackageSource {
    val installed = initial.associateWith { entry(it) }.toMutableMap()
    val events = MutableSharedFlow<String>(extraBufferCapacity = 16)

    override suspend fun queryAll() = installed.values.toList()
    override suspend fun query(packageName: String) = installed[packageName]
    override fun changes() = events

    fun entry(pkg: String, label: String = pkg) = AppEntry(pkg, "$pkg.Main", label)
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppRepositoryTest {
    @Test
    fun `list follows installs, updates and removals without a rescan`() = runTest(UnconfinedTestDispatcher()) {
        val source = FakePackages("one")
        val scope = CoroutineScope(coroutineContext + Job())
        val repository = AppRepository(source, scope)
        assertNull(repository.apps.value)
        repository.start()
        advanceUntilIdle()
        fun labels() = repository.apps.value!!.map { it.label }.sorted()
        assertEquals(listOf("one"), labels())

        source.installed["two"] = source.entry("two")
        source.events.emit("two")
        assertEquals(listOf("one", "two"), labels())

        source.installed["two"] = source.entry("two", "two v2")
        source.events.emit("two")
        assertEquals(listOf("one", "two v2"), labels())

        source.installed.remove("one")
        source.events.emit("one")
        assertEquals(listOf("two v2"), labels())
        scope.coroutineContext.job.cancelAndJoin()
    }
}

class SettingsPersistenceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private suspend fun TestScope.withRepository(file: File, block: suspend (SettingsRepository) -> Unit) {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(coroutineContext + job)) { file }
        block(SettingsRepository(store))
        // DataStore allows one active instance per file.
        job.cancelAndJoin()
    }

    private val custom = LauncherSettings(
        theme = ThemeId.LINEN,
        accent = AccentId.MINT,
        wallpaper = BuiltInWallpaper.EMBER,
        customWallpaper = "w.jpg",
        favourites = listOf("app:x", "shortcut:youtube"),
        hidden = setOf("a", "b"),
        shortcutLinks = mapOf("netflix" to "com.vendor.netflix"),
        sortOrder = SortOrder.MOST_USED,
        cardSize = CardSize.LARGE,
        motion = MotionLevel.OFF,
        showClock = false,
        showDate = false,
        showGreeting = false,
        showRecents = false,
        showPhoneApps = false,
        screensaverMinutes = 30,
        recents = listOf("x", "y"),
        launchCounts = mapOf("x" to 3),
    )

    @Test
    fun `every setting survives a restart`() = runTest {
        val file = File(folder.root, "s.preferences_pb")
        withRepository(file) { repo -> repo.update { custom } }
        withRepository(file) { repo -> assertEquals(custom, repo.settings.first()) }
    }

    @Test
    fun `removing every favourite stays removed`() = runTest {
        val file = File(folder.root, "f.preferences_pb")
        withRepository(file) { repo -> repo.update { it.copy(favourites = emptyList()) } }
        withRepository(file) { repo -> assertEquals(emptyList<String>(), repo.settings.first().favourites) }
    }

    /** In memory, because DataStore cannot overwrite its own file on a Windows build machine. */
    private class MemoryStore : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }

    @Test
    fun `reset returns to defaults`() = runTest {
        val repo = SettingsRepository(MemoryStore())
        repo.update { custom }
        assertEquals(custom, repo.settings.first())
        repo.reset()
        assertEquals(LauncherSettings(), repo.settings.first())
    }
}
