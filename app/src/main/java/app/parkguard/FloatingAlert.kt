package app.parkguard

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.parkguard.ui.FloatActions
import app.parkguard.ui.FloatModel
import app.parkguard.ui.FloatingCard
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.paletteFor

/**
 * The app's own floating alert, drawn over other apps at the top of the screen.
 * Used only when the phone is unlocked and "display over other apps" is allowed;
 * otherwise the regular notification (and the full screen on the lock screen) is used.
 */
object FloatingAlert {
    private var view: ComposeView? = null
    private var owner: Owner? = null
    private var shownEnd: Boolean? = null
    private var shownState: androidx.compose.runtime.MutableState<Boolean>? = null
    private var pendingRemove: Runnable? = null
    private val main = Handler(Looper.getMainLooper())
    private val autoHide = Runnable { view?.context?.let { hide(it) } }
    private const val SHOW_MS = 90_000L

    fun allowed(c: Context): Boolean = Settings.canDrawOverlays(c)

    /** Can it show right now: allowed, on the main thread, screen on and unlocked. */
    fun canShowNow(c: Context): Boolean {
        if (!allowed(c) || Looper.myLooper() != Looper.getMainLooper()) return false
        val km = c.getSystemService(KeyguardManager::class.java)
        val pm = c.getSystemService(PowerManager::class.java)
        return pm?.isInteractive == true && km?.isKeyguardLocked != true
    }

    private fun dark(c: Context): Boolean = when (Prefs(c).themeMode) {
        "dark" -> true
        "light" -> false
        else -> (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    /** Returns false if it could not be shown; the caller then uses the regular notification. */
    fun show(context: Context, m: FloatModel): Boolean {
        val c = context.applicationContext
        if (!canShowNow(c)) return false
        hide(c, now = true)
        val shown = androidx.compose.runtime.mutableStateOf(true)
        val wm = c.getSystemService(WindowManager::class.java) ?: return false
        val o = Owner().also { it.start() }
        val dark = dark(c)
        val a = FloatActions(
            openPango = {
                hide(c)
                c.startActivity(Intent(c, OpenPangoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            stopped = { hide(c); send(c, if (m.test) ActionReceiver.TEST_DISMISS else ActionReceiver.STOPPED) },
            stillParked = { hide(c); send(c, if (m.test) ActionReceiver.TEST_DISMISS else ActionReceiver.STILL_PARKED) },
            ok = { hide(c); send(c, ActionReceiver.END_OK) },
            dismiss = { hide(c) },
        )
        val v = ComposeView(c).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                ParkGuardTheme(paletteFor(if (dark) "dark" else "light")) {
                    val top = with(androidx.compose.ui.platform.LocalDensity.current) { statusBarHeight(c).toDp() }
                    Box(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = top + 8.dp, bottom = 22.dp)) {
                        FloatingCard(m, dark, a, shown = shown.value)
                    }
                }
            }
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            y = 0
            // No system fade: the card itself glides in from under the status bar.
            windowAnimations = 0
        }
        return try {
            wm.addView(v, lp)
            view = v; owner = o; shownEnd = m.end; shownState = shown
            main.removeCallbacks(autoHide)
            main.postDelayed(autoHide, SHOW_MS)
            true
        } catch (e: Exception) {
            o.stop()
            false
        }
    }

    /** Hide it: it glides back up, then the window goes. With [end] given, only if the shown alert is of that kind. */
    fun hide(context: Context, end: Boolean? = null, now: Boolean = false) {
        val app = context.applicationContext
        val run = Runnable {
            val v = view ?: return@Runnable
            if (end != null && shownEnd != end) return@Runnable
            main.removeCallbacks(autoHide)
            val o = owner
            val remove = Runnable {
                try { app.getSystemService(WindowManager::class.java)?.removeViewImmediate(v) } catch (e: Exception) { }
                o?.stop()
            }
            view = null; owner = null; shownEnd = null
            pendingRemove?.let { main.removeCallbacks(it); it.run() }
            pendingRemove = null
            val st = shownState
            shownState = null
            if (now || st == null) remove.run()
            else {
                st.value = false
                pendingRemove = Runnable { remove.run(); pendingRemove = null }
                main.postDelayed(pendingRemove!!, 300)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) run.run() else main.post(run)
    }

    private fun send(c: Context, action: String) {
        c.sendBroadcast(Intent(c, ActionReceiver::class.java).setAction(action))
    }

    private fun statusBarHeight(c: Context): Int {
        val id = c.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) c.resources.getDimensionPixelSize(id) else 0
    }

    /** A window outside any screen still needs a lifecycle for Compose. */
    private class Owner : SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
        fun start() {
            saved.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }
        fun stop() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }
}
