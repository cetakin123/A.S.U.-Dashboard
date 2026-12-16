package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.OrbCharacter
import com.example.core.OrbMood
import org.json.JSONObject

/**
 * Centered 3D Robot Cat Assistant avatar rendered via bundled local Three.js/WebGL asset
 * (`file:///android_asset/robot_cat_avatar.html`).
 *
 * Includes automatic fallback to [LiveCyberEyesCanvas] while WebGL initializes, inside headless
 * unit tests, or if a legacy Android <= 12 head unit lacks WebGL support.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RobotCatAvatarView(
    character: OrbCharacter,
    mood: OrbMood,
    isListening: Boolean,
    isSpeaking: Boolean,
    voiceRms: Float,
    manualGazeTarget: GazeTarget?,
    paletteMode: LiveEyePaletteMode,
    autoGazeEnabled: Boolean,
    blinkTriggerNonce: Int,
    isLowRamMode: Boolean,
    isPaused: Boolean,
    onAvatarTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isWebGlReady by remember { mutableStateOf(false) }
    var webGlFailed by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mappedMood = remember(mood) {
        when (mood) {
            OrbMood.HAPPY, OrbMood.PROUD, OrbMood.SUCCESS -> "happy"
            OrbMood.THINKING, OrbMood.CONFUSED, OrbMood.FOCUSED -> "think"
            OrbMood.SURPRISED, OrbMood.ALERT, OrbMood.ERROR -> "surprise"
            else -> "idle"
        }
    }

    val stateJson = remember(
        mappedMood,
        isSpeaking,
        isListening,
        voiceRms,
        mood,
        autoGazeEnabled,
        paletteMode,
        manualGazeTarget,
        isLowRamMode,
        isPaused
    ) {
        JSONObject().apply {
            put("mood", mappedMood)
            put("speaking", isSpeaking)
            put("listening", isListening)
            put("voiceRms", voiceRms.toDouble().coerceIn(0.0, 1.0))
            put("sleepy", mood == OrbMood.SLEEPY)
            put("autoGaze", autoGazeEnabled)
            put("eyeTheme", if (paletteMode == LiveEyePaletteMode.SIGNATURE_VISOR) "visor" else "cyan")
            if (manualGazeTarget != null) {
                put("gazeX", manualGazeTarget.x.toDouble())
                put("gazeY", manualGazeTarget.y.toDouble())
            } else {
                put("clearGaze", true)
            }
            put("lowRamMode", isLowRamMode)
            put("paused", isPaused)
        }.toString()
    }

    LaunchedEffect(isWebGlReady, stateJson) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isWebGlReady && !webGlFailed) {
            wv.evaluateJavascript("window.asuSetState && window.asuSetState($stateJson);", null)
        }
    }

    LaunchedEffect(isWebGlReady, blinkTriggerNonce) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isWebGlReady && !webGlFailed && blinkTriggerNonce > 0) {
            wv.evaluateJavascript("window.asuBlink && window.asuBlink();", null)
        }
    }

    LaunchedEffect(isPaused) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isPaused) {
            wv.onPause()
        } else {
            wv.onResume()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                wv.stopLoading()
                wv.removeJavascriptInterface("AndroidBridge")
                wv.loadUrl("about:blank")
                wv.clearHistory()
                wv.onPause()
                wv.destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("live_robot_cat_avatar")
    ) {
        if (!webGlFailed) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        overScrollMode = View.OVER_SCROLL_NEVER
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            allowFileAccess = true
                            cacheMode = WebSettings.LOAD_NO_CACHE
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                        }
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onAvatarReady() {
                                    post {
                                        isWebGlReady = true
                                        evaluateJavascript(
                                            "window.asuSetState && window.asuSetState($stateJson);",
                                            null
                                        )
                                    }
                                }

                                @JavascriptInterface
                                fun onWebGlError(reason: String) {
                                    post {
                                        webGlFailed = true
                                    }
                                }

                                @JavascriptInterface
                                fun onAvatarTap() {
                                    post { onAvatarTap() }
                                }
                            },
                            "AndroidBridge"
                        )
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    webGlFailed = true
                                }
                            }
                        }
                        loadUrl("file:///android_asset/robot_cat_avatar.html")
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Smooth zero-flash underlay + automatic fallback when WebGL isn't ready/supported
        if (!isWebGlReady || webGlFailed) {
            LiveCyberEyesCanvas(
                character = character,
                mood = mood,
                isListening = isListening,
                isSpeaking = isSpeaking,
                voiceRms = voiceRms,
                manualGazeTarget = manualGazeTarget,
                paletteMode = paletteMode,
                autoGazeEnabled = autoGazeEnabled,
                isDemoSpeaking = false,
                blinkTriggerNonce = blinkTriggerNonce,
                isLowRamMode = isLowRamMode,
                isAnimationsPaused = isPaused,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_cyber_eyes_canvas")
            )
        }
    }
}
