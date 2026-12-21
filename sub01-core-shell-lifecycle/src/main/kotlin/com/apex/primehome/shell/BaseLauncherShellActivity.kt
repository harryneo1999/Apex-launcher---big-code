package com.apex.primehome.shell

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

/**
 * Drop-in base Activity for the host launcher's CATEGORY_HOME Activity.
 * Wires insets, refresh-rate pacing, wallpaper contrast/parallax, cold-start timing,
 * Home back-button suppression, and the optional live FramePacingOverlayView HUD.
 */
abstract class BaseLauncherShellActivity : AppCompatActivity() {

    lateinit var shell: ShellLifecycleCoordinator
        private set

    private var rootContainer: FrameLayout? = null
    private var hudOverlay: FramePacingOverlayView? = null

    /** Subclasses return the primary workspace/launcher content view. */
    protected abstract fun onCreateLauncherContent(): View

    /** Invoked when the user presses Back while on the Home screen. */
    protected open fun onHomeBackPressed() = Unit

    /** Invoked when the Home button is tapped while this launcher is already foregrounded. */
    protected open fun onHomeReentered() = Unit

    /** Invoked when Android issues a memory trim callback. */
    protected open fun onMemoryPressure(snapshot: MemoryPressureSnapshot) = Unit

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shell = ShellLifecycleCoordinator(applicationContext)
        shell.onCreate(this)

        val container = FrameLayout(this)
        val content = onCreateLauncherContent()
        container.addView(
            content,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val hud = FramePacingOverlayView(this).apply {
            visibility = if (shell.policy.value.showFramePacingHud) View.VISIBLE else View.GONE
        }
        val hudParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply {
            topMargin = 96
            marginEnd = 24
        }
        container.addView(hud, hudParams)

        rootContainer = container
        hudOverlay = hud
        setContentView(container)

        container.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                container.viewTreeObserver.removeOnPreDrawListener(this)
                shell.recordFirstFrameDrawn()
                runCatching { reportFullyDrawn() }
                return true
            }
        })

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (shell.policy.value.blockBackOnHome) {
                    onHomeBackPressed()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })

        observeShellStreams()
    }

    private fun observeShellStreams() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    shell.events.collect { event ->
                        when (event) {
                            ShellEvent.HomeIntentReentered -> onHomeReentered()
                            is ShellEvent.MemoryTrimmed -> onMemoryPressure(event.snapshot)
                            else -> Unit
                        }
                    }
                }
                launch {
                    shell.policy.collect { policy ->
                        hudOverlay?.visibility = if (policy.showFramePacingHud) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    shell.frameReport.collect { report ->
                        val hud = hudOverlay
                        if (hud != null && hud.visibility == View.VISIBLE) {
                            hud.updateTelemetry(
                                newReport = report,
                                buffer = shell.refreshRate.ringBuffer,
                                coldMs = shell.buildDiagnostics().coldStartMs
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        shell.onStart()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        shell.onWindowFocusChanged(hasFocus)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shell.onNewIntent(intent)
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        shell.onMultiWindowModeChanged(isInMultiWindowMode)
    }

    override fun onStop() {
        shell.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        shell.onDestroy()
        hudOverlay = null
        rootContainer = null
        super.onDestroy()
    }
}
