package com.mvtv

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mvtv.ui.LauncherApp
import com.mvtv.ui.LauncherViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels {
        viewModelFactory {
            initializer { LauncherViewModel((application as MvTvApp).container, createSavedStateHandle()) }
        }
    }

    private val idle = MutableStateFlow(false)
    private val inputs = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val isIdle by idle.collectAsStateWithLifecycle()
            LauncherApp(viewModel, isIdle)
        }
        watchForIdle()
        if (savedInstanceState == null) handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        wake()
        handle(intent)
    }

    private fun handle(intent: Intent) {
        when {
            intent.action == Intent.ACTION_SEND -> sharedImage(intent)?.let(viewModel::importWallpaper)
            // TV settings open as translucent panels that only pause us, so window focus is the signal.
            intent.hasCategory(Intent.CATEGORY_HOME) -> viewModel.goHome(alreadyInFront = hasWindowFocus())
        }
    }

    private fun sharedImage(intent: Intent): Uri? {
        val uri = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        // Only content URIs: a file path from another app could point into our private storage.
        return uri?.takeIf { it.scheme == "content" }
    }

    /** One pending delay, restarted by each key press; nothing runs while the launcher is hidden. */
    private fun watchForIdle() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(
                    inputs,
                    viewModel.state.map { it.settings.screensaverMinutes }.distinctUntilChanged(),
                ) { _, minutes -> minutes }.collectLatest { minutes ->
                    if (minutes > 0) {
                        delay(minutes * 60_000L)
                        idle.value = true
                    }
                }
            }
        }
    }

    private fun wake() {
        idle.value = false
        inputs.value++
    }

    override fun onStop() {
        super.onStop()
        idle.value = false
    }

    // Lint false positive: this is the public Activity method, which androidx marks restricted.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Volume keys are not ours to intercept.
        if (idle.value && event.keyCode !in PASS_THROUGH) {
            // Swallow the whole press so waking never activates whatever is underneath.
            if (event.action == KeyEvent.ACTION_UP) wake()
            return true
        }
        inputs.value++
        return super.dispatchKeyEvent(event)
    }

    private companion object {
        val PASS_THROUGH = setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE)
    }
}
