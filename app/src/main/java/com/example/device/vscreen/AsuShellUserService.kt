package com.example.device.vscreen

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.hardware.input.InputManager
import android.media.Image
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.InputEvent
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.annotation.Keep
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Shizuku UserService running under shell privileges (uid 2000).
 * Creates and controls a hidden headless VirtualDisplay for A.S.U background tasks.
 *
 * Security: exposes strictly typed actions only; never accepts arbitrary shell strings.
 */
@Keep
class AsuShellUserService : IAsuShellService.Stub {

    private var serviceContext: Context? = null

    @Keep
    constructor()

    @Keep
    constructor(context: Context) {
        serviceContext = context
    }

    private val lock = Any()
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var readerThread: HandlerThread? = null
    private var readerHandler: Handler? = null
    private var activeDisplayId: Int = -1
    private var displayWidth: Int = 1280
    private var displayHeight: Int = 720

    override fun createVirtualDisplay(width: Int, height: Int, densityDpi: Int): Int {
        synchronized(lock) {
            releaseDisplayLocked()

            val safeWidth = width.coerceIn(480, 1920)
            val safeHeight = height.coerceIn(480, 1920)
            val safeDpi = densityDpi.coerceIn(120, 640)

            val ctx = resolveShellContext() ?: run {
                Log.e(TAG, "Cannot resolve Context in AsuShellUserService")
                return -1
            }
            val displayManager = ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                ?: run {
                    Log.e(TAG, "DisplayManager unavailable")
                    return -1
                }

            val thread = HandlerThread("AsuVirtualDisplayReader").apply { start() }
            val handler = Handler(thread.looper)
            val reader = ImageReader.newInstance(
                safeWidth,
                safeHeight,
                PixelFormat.RGBA_8888,
                2
            )

            val primaryFlags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH or
                VIRTUAL_DISPLAY_FLAG_TRUSTED

            val fallbackFlags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY

            val created = runCatching {
                displayManager.createVirtualDisplay(
                    VIRTUAL_DISPLAY_NAME,
                    safeWidth,
                    safeHeight,
                    safeDpi,
                    reader.surface,
                    primaryFlags,
                    null,
                    handler
                )
            }.getOrElse { firstError ->
                Log.w(TAG, "Primary VirtualDisplay flags failed (${firstError.message}), trying fallback")
                runCatching {
                    displayManager.createVirtualDisplay(
                        VIRTUAL_DISPLAY_NAME,
                        safeWidth,
                        safeHeight,
                        safeDpi,
                        reader.surface,
                        fallbackFlags,
                        null,
                        handler
                    )
                }.getOrElse { secondError ->
                    Log.e(TAG, "Fallback VirtualDisplay creation failed", secondError)
                    null
                }
            }

            if (created == null) {
                runCatching { reader.close() }
                runCatching { thread.quitSafely() }
                return -1
            }

            virtualDisplay = created
            imageReader = reader
            readerThread = thread
            readerHandler = handler
            displayWidth = safeWidth
            displayHeight = safeHeight
            activeDisplayId = created.display?.displayId ?: -1
            Log.i(TAG, "Created VirtualDisplay id=$activeDisplayId (${safeWidth}x$safeHeight @ ${safeDpi}dpi)")
            return activeDisplayId
        }
    }

    override fun destroyVirtualDisplay() {
        synchronized(lock) {
            releaseDisplayLocked()
        }
    }

    override fun getDisplayId(): Int = synchronized(lock) { activeDisplayId }

    override fun getShellUid(): Int = Process.myUid()

    override fun launchComponentOnDisplay(packageName: String?, className: String?, displayId: Int): Boolean {
        val pkg = packageName?.trim().orEmpty()
        val cls = className?.trim().orEmpty()
        if (displayId <= 0) return false
        if (!VirtualScreenPolicy.isValidPackageName(pkg) || !VirtualScreenPolicy.isValidClassName(cls)) {
            Log.w(TAG, "Rejected invalid component launch: $pkg/$cls")
            return false
        }
        val component = "$pkg/$cls"
        return runCommandSuccess(
            listOf(
                "am", "start",
                "--display", displayId.toString(),
                "-a", "android.intent.action.MAIN",
                "-c", "android.intent.category.LAUNCHER",
                "-f", "0x10000000",
                "-n", component
            )
        ) || runCommandSuccess(
            listOf(
                "am", "start",
                "--display", displayId.toString(),
                "-f", "0x10000000",
                "-n", component
            )
        )
    }

    override fun launchUriOnDisplay(uri: String?, displayId: Int): Boolean {
        val trimmed = uri?.trim().orEmpty()
        if (displayId <= 0 || !VirtualScreenPolicy.isValidLaunchUri(trimmed)) {
            Log.w(TAG, "Rejected invalid URI launch on display $displayId")
            return false
        }
        return runCommandSuccess(
            listOf(
                "am", "start",
                "--display", displayId.toString(),
                "-a", "android.intent.action.VIEW",
                "-f", "0x10000000",
                "-d", trimmed
            )
        )
    }

    override fun injectTap(x: Int, y: Int, displayId: Int): Boolean {
        if (displayId <= 0) return false
        val clampedX = x.coerceIn(0, displayWidth.coerceAtLeast(1)).toFloat()
        val clampedY = y.coerceIn(0, displayHeight.coerceAtLeast(1)).toFloat()
        if (injectMotionGesture(clampedX, clampedY, clampedX, clampedY, 60L, displayId)) {
            return true
        }
        return runCommandSuccess(
            listOf("input", "-d", displayId.toString(), "tap", clampedX.toInt().toString(), clampedY.toInt().toString())
        )
    }

    override fun injectLongPress(x: Int, y: Int, durationMs: Int, displayId: Int): Boolean {
        if (displayId <= 0) return false
        val clampedX = x.coerceIn(0, displayWidth.coerceAtLeast(1)).toFloat()
        val clampedY = y.coerceIn(0, displayHeight.coerceAtLeast(1)).toFloat()
        val safeDuration = durationMs.coerceIn(400, 2500).toLong()
        if (injectMotionGesture(clampedX, clampedY, clampedX, clampedY, safeDuration, displayId)) {
            return true
        }
        return runCommandSuccess(
            listOf(
                "input", "-d", displayId.toString(), "swipe",
                clampedX.toInt().toString(), clampedY.toInt().toString(),
                clampedX.toInt().toString(), clampedY.toInt().toString(),
                safeDuration.toString()
            )
        )
    }

    override fun injectSwipe(x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Int, displayId: Int): Boolean {
        if (displayId <= 0) return false
        val maxW = displayWidth.coerceAtLeast(1)
        val maxH = displayHeight.coerceAtLeast(1)
        val sx = x1.coerceIn(0, maxW).toFloat()
        val sy = y1.coerceIn(0, maxH).toFloat()
        val ex = x2.coerceIn(0, maxW).toFloat()
        val ey = y2.coerceIn(0, maxH).toFloat()
        val safeDuration = durationMs.coerceIn(100, 3000).toLong()
        if (injectMotionGesture(sx, sy, ex, ey, safeDuration, displayId)) {
            return true
        }
        return runCommandSuccess(
            listOf(
                "input", "-d", displayId.toString(), "swipe",
                sx.toInt().toString(), sy.toInt().toString(),
                ex.toInt().toString(), ey.toInt().toString(),
                safeDuration.toString()
            )
        )
    }

    override fun injectKeyEvent(keyCode: Int, displayId: Int): Boolean {
        if (displayId <= 0 || keyCode <= 0) return false
        if (injectKeyPressViaInputManager(keyCode, displayId)) {
            return true
        }
        return runCommandSuccess(
            listOf("input", "-d", displayId.toString(), "keyevent", keyCode.toString())
        )
    }

    override fun captureScreenJpeg(quality: Int): ByteArray? {
        val reader = synchronized(lock) { imageReader } ?: return null
        var image: Image? = null
        return try {
            image = reader.acquireLatestImage() ?: return null
            val plane = image.planes.firstOrNull() ?: return null
            val width = image.width
            val height = image.height
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = (rowStride - pixelStride * width).coerceAtLeast(0)
            val bufferWidth = width + rowPadding / pixelStride.coerceAtLeast(1)

            val rawBitmap = Bitmap.createBitmap(bufferWidth, height, Bitmap.Config.ARGB_8888)
            rawBitmap.copyPixelsFromBuffer(plane.buffer)
            val cropped = if (bufferWidth != width) {
                Bitmap.createBitmap(rawBitmap, 0, 0, width, height).also {
                    rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val out = ByteArrayOutputStream()
            val safeQuality = quality.coerceIn(35, 95)
            cropped.compress(Bitmap.CompressFormat.JPEG, safeQuality, out)
            cropped.recycle()
            out.toByteArray()
        } catch (t: Throwable) {
            Log.w(TAG, "captureScreenJpeg failed", t)
            null
        } finally {
            runCatching { image?.close() }
        }
    }

    override fun destroy() {
        synchronized(lock) {
            releaseDisplayLocked()
        }
        exitProcess(0)
    }

    private fun releaseDisplayLocked() {
        activeDisplayId = -1
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { readerThread?.quitSafely() }
        readerThread = null
        readerHandler = null
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun resolveShellContext(): Context? {
        val base = serviceContext ?: runCatching {
            val activityThreadClass = Class.forName("android.app.ActivityThread")
            val currentApp = activityThreadClass.getMethod("currentApplication").invoke(null) as? Context
            currentApp ?: run {
                val systemMain = activityThreadClass.getMethod("systemMain").invoke(null)
                activityThreadClass.getMethod("getSystemContext").invoke(systemMain) as? Context
            }
        }.getOrNull()

        if (base == null) return null
        if (Process.myUid() == 2000 && base.packageName != "com.android.shell") {
            val shellCtx = runCatching {
                base.createPackageContext("com.android.shell", Context.CONTEXT_IGNORE_SECURITY)
            }.getOrNull()
            if (shellCtx != null) return shellCtx
        }
        return base
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun injectMotionGesture(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        durationMs: Long,
        displayId: Int
    ): Boolean {
        return runCatching {
            val inputManager = resolveInputManager() ?: return false
            val injectMethod = InputManager::class.java.getMethod(
                "injectInputEvent",
                InputEvent::class.java,
                Int::class.javaPrimitiveType
            )
            val setDisplayIdMethod = InputEvent::class.java.getMethod(
                "setDisplayId",
                Int::class.javaPrimitiveType
            )

            val downTime = SystemClock.uptimeMillis()
            val downEvent = MotionEvent.obtain(
                downTime,
                downTime,
                MotionEvent.ACTION_DOWN,
                x1,
                y1,
                0
            ).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
                setDisplayIdMethod.invoke(this, displayId)
            }
            val downOk = injectMethod.invoke(inputManager, downEvent, INJECT_MODE_WAIT_FOR_FINISH) as? Boolean ?: false
            downEvent.recycle()
            if (!downOk) return false

            val steps = ((durationMs / 16L).toInt()).coerceIn(1, 30)
            val stepDelayMs = (durationMs / steps).coerceAtLeast(1L)
            for (step in 1..steps) {
                SystemClock.sleep(stepDelayMs)
                val t = step.toFloat() / steps.toFloat()
                val curX = x1 + (x2 - x1) * t
                val curY = y1 + (y2 - y1) * t
                val moveTime = SystemClock.uptimeMillis()
                val moveEvent = MotionEvent.obtain(
                    downTime,
                    moveTime,
                    MotionEvent.ACTION_MOVE,
                    curX,
                    curY,
                    0
                ).apply {
                    source = InputDevice.SOURCE_TOUCHSCREEN
                    setDisplayIdMethod.invoke(this, displayId)
                }
                injectMethod.invoke(inputManager, moveEvent, INJECT_MODE_WAIT_FOR_FINISH)
                moveEvent.recycle()
            }

            val upTime = SystemClock.uptimeMillis()
            val upEvent = MotionEvent.obtain(
                downTime,
                upTime,
                MotionEvent.ACTION_UP,
                x2,
                y2,
                0
            ).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
                setDisplayIdMethod.invoke(this, displayId)
            }
            val upOk = injectMethod.invoke(inputManager, upEvent, INJECT_MODE_WAIT_FOR_FINISH) as? Boolean ?: false
            upEvent.recycle()
            upOk
        }.getOrElse { err ->
            Log.d(TAG, "InputManager motion injection unavailable (${err.message}), falling back to input cmd")
            false
        }
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun injectKeyPressViaInputManager(keyCode: Int, displayId: Int): Boolean {
        return runCatching {
            val inputManager = resolveInputManager() ?: return false
            val injectMethod = InputManager::class.java.getMethod(
                "injectInputEvent",
                InputEvent::class.java,
                Int::class.javaPrimitiveType
            )
            val setDisplayIdMethod = InputEvent::class.java.getMethod(
                "setDisplayId",
                Int::class.javaPrimitiveType
            )

            val now = SystemClock.uptimeMillis()
            val down = KeyEvent(
                now,
                now,
                KeyEvent.ACTION_DOWN,
                keyCode,
                0,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                0,
                InputDevice.SOURCE_KEYBOARD
            ).apply {
                setDisplayIdMethod.invoke(this, displayId)
            }
            val downOk = injectMethod.invoke(inputManager, down, INJECT_MODE_WAIT_FOR_FINISH) as? Boolean ?: false

            val up = KeyEvent(
                now,
                SystemClock.uptimeMillis(),
                KeyEvent.ACTION_UP,
                keyCode,
                0,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                0,
                InputDevice.SOURCE_KEYBOARD
            ).apply {
                setDisplayIdMethod.invoke(this, displayId)
            }
            val upOk = injectMethod.invoke(inputManager, up, INJECT_MODE_WAIT_FOR_FINISH) as? Boolean ?: false
            downOk && upOk
        }.getOrElse { false }
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun resolveInputManager(): InputManager? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                InputManager::class.java.getMethod("getInstance").invoke(null) as? InputManager
            } else {
                serviceContext?.getSystemService(Context.INPUT_SERVICE) as? InputManager
            }
        }.getOrNull()
    }

    private fun runCommandSuccess(args: List<String>): Boolean {
        return try {
            val process = ProcessBuilder(args)
                .redirectErrorStream(true)
                .start()
            val completed = process.waitFor(8, TimeUnit.SECONDS)
            if (!completed) {
                process.destroyForcibly()
                return false
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (process.exitValue() != 0) {
                Log.w(TAG, "Command failed (${process.exitValue()}): ${args.firstOrNull()} -> $output")
                false
            } else {
                true
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Command error for ${args.firstOrNull()}", t)
            false
        }
    }

    companion object {
        private const val TAG = "AsuShellUserService"
        private const val VIRTUAL_DISPLAY_NAME = "asu_virtual_screen"
        private const val VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH = 1 shl 6
        private const val VIRTUAL_DISPLAY_FLAG_TRUSTED = 1 shl 10
        private const val INJECT_MODE_WAIT_FOR_FINISH = 2
    }
}
