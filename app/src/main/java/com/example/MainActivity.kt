package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.GameEngine
import com.example.game.GameSettings
import com.example.game.HudSnapshot
import com.example.game.SandboxRenderer
import com.example.ui.SettingsOverlay
import com.example.ui.StealthHud
import com.example.ui.theme.ShadeStepTheme
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Immersive sticky bars for uninterrupted 3D stealth play
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            ShadeStepTheme {
                ShadeStepGameScreen()
            }
        }
    }
}

@Composable
private fun ShadeStepGameScreen() {
    val engine = remember { GameEngine() }
    var hudSnapshot by remember { mutableStateOf(HudSnapshot()) }
    var settings by remember { mutableStateOf(GameSettings()) }
    var showSettings by remember { mutableStateOf(false) }

    val appAssets = LocalContext.current.applicationContext.assets
    val lifecycleOwner = LocalLifecycleOwner.current
    val glViewHolder = remember { arrayOfNulls<GLSurfaceView>(1) }
    val renderer = remember {
        SandboxRenderer(
            engine = engine,
            assets = appAssets,
            onHudUpdate = { snapshot ->
                glViewHolder[0]?.post { hudSnapshot = snapshot }
            }
        )
    }

    DisposableEffect(lifecycleOwner) {
        var paused = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (paused) {
                    paused = false
                    glViewHolder[0]?.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> if (!paused) {
                    paused = true
                    glViewHolder[0]?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                GLSurfaceView(context).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(createDepthPreferredChooser())
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewHolder[0] = this
                }
            }
        )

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
