package com.jeda.android.ui.intervention

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.jeda.android.monitoring.PauseRender
import com.jeda.android.monitoring.intervention.AppPauseCoordinator
import com.jeda.android.ui.theme.JEDATheme
import kotlinx.coroutines.flow.StateFlow

/**
 * Injects the intervention UI above the target app via WindowManager.
 * Supports both SoftIntervention (FDS) and HardIntervention (RRS).
 */
object InterventionOverlay {

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)
        private val appViewModelStore = ViewModelStore()

        init {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        override val viewModelStore: ViewModelStore
            get() = appViewModelStore

        fun destroy() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
            appViewModelStore.clear()
        }
    }

    fun canDraw(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    internal fun show(
        context: Context,
        model: StateFlow<PauseRender?>,
        onDrawn: (AppPauseCoordinator.Pause) -> Unit,
        onLeave: (AppPauseCoordinator.Pause) -> Unit,
        onStop: () -> Unit,
        qaLabel: String? = null
    ): Boolean {
        if (composeView != null) return true
        if (!canDraw(context)) return false
        val manager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val lifecycleOwner = OverlayLifecycleOwner()
        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setContent {
                JEDATheme {
                    val current by model.collectAsState()
                    current?.let { state ->
                        LaunchedEffect(state.pause) {
                            withFrameNanos { }
                            withFrameNanos { }
                            if (this@apply.isShown && this@apply.windowVisibility == android.view.View.VISIBLE) onDrawn(state.pause)
                        }
                        PauseScreen(state, { onLeave(state.pause) }, onStop, qaLabel = qaLabel)
                    }
                }
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_SECURE or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.OPAQUE
        )

        try {
            manager.addView(view, params)
            windowManager = manager
            composeView = view
            overlayLifecycleOwner = lifecycleOwner
            return true
        } catch (_: RuntimeException) {
            lifecycleOwner.destroy()
            return false
        }
    }

    fun hide() {
        val view = composeView ?: return
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: IllegalArgumentException) {
            // The system may have removed the window on permission loss.
        } finally {
            overlayLifecycleOwner?.destroy()
            overlayLifecycleOwner = null
            composeView = null
            windowManager = null
        }
    }
}
