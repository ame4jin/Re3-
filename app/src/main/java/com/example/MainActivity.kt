package com.example

import android.graphics.PixelFormat
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.GameEngine
import com.example.game.GameSettings
import com.example.game.HudSnapshot
import com.example.game.SandboxRenderer
import com.example.game.SoundEffects
import com.example.ui.SettingsOverlay
import com.example.ui.StealthHud
import com.example.ui.theme.ShadeStepTheme
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

class MainActivity : ComponentActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val engine = GameEngine()
    private var hudSnapshot by mutableStateOf(HudSnapshot())
    private var settings by mutableStateOf(GameSettings())
    private var showSettings by mutableStateOf(false)

    private lateinit var glView: GLSurfaceView
    private lateinit var insetsController: WindowInsetsControllerCompat
    private var glPaused = false

    private val hideSystemBarsRunnable = Runnable {
        if (!isFinishing && !isDestroyed && hasWindowFocus()) {
            val sysVisible = ViewCompat.getRootWindowInsets(window.decorView)
                ?.isVisible(WindowInsetsCompat.Type.systemBars()) ?: true
            if (sysVisible) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SoundEffects.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.setBackgroundColor(0xFF12151B.toInt())

        insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        val renderer = SandboxRenderer(
            engine = engine,
            assets = applicationContext.assets,
            onHudUpdate = { snapshot ->
                mainHandler.post { hudSnapshot = snapshot }
            }
        )
        renderer.startPreloadNow()

        glView = GLSurfaceView(this).apply {
            holder.setFormat(PixelFormat.OPAQUE)
            setEGLContextClientVersion(2)
            setEGLConfigChooser(createDepthPreferredChooser())
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }

        val hudOverlay = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShadeStepTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        StealthHud(
                            engine = engine,
                            snapshot = hudSnapshot,
                            settings = settings,
                            onToggleWeapons = {
                                val updated = settings.copy(weaponsDrawn = !settings.weaponsDrawn)
                                settings = updated
                                engine.updateSettings(updated)
                            },
                            onOpenSettings = { showSettings = true }
                        )

                        AnimatedVisibility(
                            visible = showSettings,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            SettingsOverlay(
                                settings = settings,
                                playerTriangleCount = engine.playerTriangleCount,
                                dummyTriangleCount = engine.dummyTriangleCount,
                                onSettingsChange = { updated ->
                                    settings = updated
                                    engine.updateSettings(updated)
                                },
                                onDismiss = { showSettings = false }
                            )
                        }
                    }
                }
            }
        }

        val rootLayout = FrameLayout(this).apply {
            setBackgroundColor(0xFF12151B.toInt())
            val fullScreen = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addView(glView, fullScreen)
            addView(
                hudOverlay,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        setContentView(rootLayout)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        mainHandler.removeCallbacks(hideSystemBarsRunnable)
        if (hasFocus) {
            mainHandler.postDelayed(hideSystemBarsRunnable, 300L)
        }
    }

    override fun onResume() {
        super.onResume()
        if (glPaused) {
            glPaused = false
            glView.onResume()
        }
        SoundEffects.startBackgroundMusic(this)
    }

    override fun onPause() {
        mainHandler.removeCallbacks(hideSystemBarsRunnable)
        SoundEffects.pauseBackgroundMusic()
        if (!glPaused) {
            glPaused = true
            glView.onPause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        if (isFinishing) {
            SoundEffects.releaseBackgroundMusic()
        }
        if (!glPaused) {
            glPaused = true
            glView.onPause()
        }
        super.onDestroy()
    }
}

private fun createDepthPreferredChooser(): GLSurfaceView.EGLConfigChooser {
    return object : GLSurfaceView.EGLConfigChooser {
        override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
            val depthPrefs = intArrayOf(24, 16)
            for (depth in depthPrefs) {
                val spec = intArrayOf(
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 0,
                    EGL10.EGL_DEPTH_SIZE, depth,
                    EGL10.EGL_STENCIL_SIZE, 0,
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_NONE
                )
                val numConfig = IntArray(1)
                if (egl.eglChooseConfig(display, spec, null, 0, numConfig) && numConfig[0] > 0) {
                    val configs = arrayOfNulls<EGLConfig>(numConfig[0])
                    if (egl.eglChooseConfig(display, spec, configs, numConfig[0], numConfig)) {
                        configs.firstOrNull()?.let { return it }
                    }
                }
            }
            throw IllegalStateException("No compatible ES2 EGLConfig found")
        }
    }
}
