package com.example.device.vscreen

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.KeyEvent
import android.view.WindowManager
import com.example.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.net.URI

enum class SwitchScreenMode {
    BACKGROUND,
    MAIN,
    CLOSE
}

data class VirtualScreenStatus(
    val featureEnabled: Boolean = false,
    val androidSupported: Boolean = true,
    val shizukuInstalled: Boolean = false,
    val shizukuBinderAlive: Boolean = false,
    val shizukuPermissionGranted: Boolean = false,
    val shizukuUid: Int = -1,
    val isRootModeWarning: Boolean = false,
    val serviceBound: Boolean = false,
    val virtualDisplayActive: Boolean = false,
    val targetingBackground: Boolean = false,
    val displayId: Int = Display.INVALID_DISPLAY,
    val width: Int = 1280,
    val height: Int = 720,
    val summaryText: String = "Layar latar belakang nonaktif.",
    val detailText: String = "",
    val lastError: String? = null
)

/**
 * Pure-Kotlin compatibility, timeout, and input validation policy for VirtualScreenManager.
 * Kept framework-free so JVM unit tests can exercise all branching logic.
 */
object VirtualScreenPolicy {
    const val IDLE_TIMEOUT_MS: Long = 10L * 60L * 1000L
    const val SHIZUKU_PACKAGE_NAME: String = "moe.shizuku.privileged.api"
    const val MIN_ANDROID_SDK: Int = Build.VERSION_CODES.R

    private val packageRegex = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    private val classRegex = Regex("^[A-Za-z0-9_$.]+$")

    fun isAndroidSupported(sdkInt: Int): Boolean = sdkInt >= MIN_ANDROID_SDK

    fun isRootModeUid(uid: Int): Boolean = uid == 0

    fun isValidPackageName(packageName: String): Boolean =
        packageName.length in 3..160 && packageRegex.matches(packageName)

    fun isValidClassName(className: String): Boolean =
        className.isNotEmpty() && className.length <= 240 && classRegex.matches(className)

    fun isValidLaunchUri(rawUri: String): Boolean {
        if (rawUri.isBlank() || rawUri.length > 2048) return false
        if (rawUri.any { it.isWhitespace() || it.isISOControl() }) return false
        val parsed = runCatching { URI(rawUri) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        if (scheme == "http" || scheme == "https") {
            val host = parsed.host ?: return false
            if (host.isBlank() || host.any { it == ';' || it == '`' || it == '|' || it == '$' }) {
                return false
            }
            return true
        }
        return scheme == "market"
    }

    fun parseSwitchScreenMode(raw: String?): SwitchScreenMode? {
        return when (raw?.trim()?.lowercase()) {
            "background", "bg", "virtual", "latar", "latar_belakang" -> SwitchScreenMode.BACKGROUND
            "main", "primary", "default", "utama" -> SwitchScreenMode.MAIN
            "close", "off", "stop", "tutup", "matikan" -> SwitchScreenMode.CLOSE
            else -> null
        }
    }

    fun shouldAutoShutdown(
        lastActivityEpochMs: Long,
        nowEpochMs: Long,
        timeoutMs: Long = IDLE_TIMEOUT_MS
    ): Boolean {
        if (lastActivityEpochMs <= 0L || nowEpochMs < lastActivityEpochMs) return false
        return (nowEpochMs - lastActivityEpochMs) >= timeoutMs
    }

    fun buildStatusSummary(
        featureEnabled: Boolean,
        androidSupported: Boolean,
        shizukuInstalled: Boolean,
        shizukuBinderAlive: Boolean,
        shizukuPermissionGranted: Boolean,
        isRootMode: Boolean,
        virtualDisplayActive: Boolean,
        targetingBackground: Boolean,
        displayId: Int,
        lastError: String?
    ): Pair<String, String> {
        if (!androidSupported) {
            return "Butuh Android 11+" to
                "Perangkat berada di bawah Android 11; kontrol tetap memakai layar utama."
        }
        if (virtualDisplayActive && displayId > 0) {
            val modeLabel = if (targetingBackground) "agen bekerja di layar ini" else "siaga (kontrol di layar utama)"
            val rootNote = if (isRootMode) " • Peringatan: Shizuku berjalan dalam mode root." else ""
            return "Layar latar belakang aktif (#$displayId)" to
                "Siap ($modeLabel)$rootNote"
        }
        if (!featureEnabled) {
            return "Layar latar belakang nonaktif" to
                "Nyalakan toggle agar A.S.U bisa menjalankan tugas di layar virtual tersembunyi."
        }
        if (!shizukuInstalled) {
            return "Shizuku belum terpasang" to
                "Pasang aplikasi Shizuku lalu jalankan lewat Wireless debugging atau ADB."
        }
        if (!shizukuBinderAlive) {
            return "Shizuku belum berjalan" to
                "Buka aplikasi Shizuku dan mulai layanan lewat Wireless debugging / ADB."
        }
        if (!shizukuPermissionGranted) {
            return "Izin Shizuku diperlukan" to
                "Ketuk Minta Izin Shizuku lalu setujui dialog izin untuk A.S.U."
        }
        if (isRootMode) {
            return "Siap (Mode Root terdeteksi)" to
                "Shizuku berjalan sebagai root (uid 0). Pembuatan layar virtual bisa gagal di sebagian ROM — lebih stabil lewat Wireless debugging/ADB."
        }
        if (!lastError.isNullOrBlank()) {
            return "Gagal menyiapkan layar latar" to lastError
        }
        return "Siap diuji atau dipakai agen" to
            "Shizuku aktif (shell uid 2000). Tekan Uji nyalakan atau minta agen bekerja di latar belakang."
    }
}

/**
 * Manages Shizuku permissions, UserService lifecycle, VirtualDisplay start/stop,
 * 10-minute idle shutdown, and display/input operations for A.S.U background execution.
 */
class VirtualScreenManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow(VirtualScreenStatus())
    val status: StateFlow<VirtualScreenStatus> = _status.asStateFlow()

    @Volatile
    private var shellService: IAsuShellService? = null

    @Volatile
    private var pendingBindDeferred: CompletableDeferred<IAsuShellService?>? = null

    @Volatile
    private var lastActivityMs: Long = 0L

    private var idleWatchdogJob: Job? = null
    private var listenersRegistered: Boolean = false

    private val serviceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(appContext.packageName, AsuShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("vscreen")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
            .tag(USER_SERVICE_TAG)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val stub = service?.let { IAsuShellService.Stub.asInterface(it) }
            shellService = stub
            pendingBindDeferred?.complete(stub)
            pendingBindDeferred = null
            _status.update { it.copy(serviceBound = stub != null) }
            refreshStatus()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            pendingBindDeferred?.complete(null)
            pendingBindDeferred = null
            idleWatchdogJob?.cancel()
            idleWatchdogJob = null
            _status.update {
                it.copy(
                    serviceBound = false,
                    virtualDisplayActive = false,
                    targetingBackground = false,
                    displayId = Display.INVALID_DISPLAY
                )
            }
            refreshStatus()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        idleWatchdogJob?.cancel()
        idleWatchdogJob = null
        _status.update {
            it.copy(
                serviceBound = false,
                virtualDisplayActive = false,
                targetingBackground = false,
                displayId = Display.INVALID_DISPLAY
            )
        }
        refreshStatus()
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                _status.update { it.copy(lastError = null) }
            }
            refreshStatus()
        }
    }

    init {
        registerShizukuListeners()
        refreshStatus()
    }

    private fun registerShizukuListeners() {
        if (listenersRegistered) return
        listenersRegistered = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }.onFailure { err ->
            Log.w(TAG, "Failed registering Shizuku listeners", err)
        }
    }

    fun setFeatureEnabled(enabled: Boolean) {
        _status.update { it.copy(featureEnabled = enabled, lastError = null) }
        if (!enabled) {
            scope.launch { closeVirtualDisplay() }
        } else {
            refreshStatus()
        }
    }

    fun refreshStatus() {
        val androidSupported = VirtualScreenPolicy.isAndroidSupported(Build.VERSION.SDK_INT)
        val shizukuInstalled = isPackageInstalled(VirtualScreenPolicy.SHIZUKU_PACKAGE_NAME)
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val uid = if (binderAlive) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1
        val isRoot = binderAlive && VirtualScreenPolicy.isRootModeUid(uid)
        val permGranted = if (binderAlive) {
            runCatching {
                !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }

        val service = shellService
        val activeId = if (service != null) {
            runCatching { service.displayId }.getOrDefault(-1)
        } else {
            Display.INVALID_DISPLAY
        }
        val active = activeId > 0

        _status.update { prev ->
            val targeting = if (active) prev.targetingBackground else false
            val (summary, detail) = VirtualScreenPolicy.buildStatusSummary(
                featureEnabled = prev.featureEnabled,
                androidSupported = androidSupported,
                shizukuInstalled = shizukuInstalled,
                shizukuBinderAlive = binderAlive,
                shizukuPermissionGranted = permGranted,
                isRootMode = isRoot,
                virtualDisplayActive = active,
                targetingBackground = targeting,
                displayId = activeId,
                lastError = prev.lastError
            )
            prev.copy(
                androidSupported = androidSupported,
                shizukuInstalled = shizukuInstalled,
                shizukuBinderAlive = binderAlive,
                shizukuPermissionGranted = permGranted,
                shizukuUid = uid,
                isRootModeWarning = isRoot,
                serviceBound = service != null,
                virtualDisplayActive = active,
                targetingBackground = targeting,
                displayId = if (active) activeId else Display.INVALID_DISPLAY,
                summaryText = summary,
                detailText = detail
            )
        }
    }

    fun requestShizukuPermission(): Boolean {
        refreshStatus()
        val snap = _status.value
        if (!snap.androidSupported || !snap.shizukuBinderAlive) return false
        return runCatching {
            if (Shizuku.isPreV11()) {
                _status.update { it.copy(lastError = "Versi Shizuku terlalu lama (butuh v11+).") }
                refreshStatus()
                return false
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                refreshStatus()
                return true
            }
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            true
        }.getOrElse { err ->
            _status.update { it.copy(lastError = err.message ?: "Gagal meminta izin Shizuku.") }
            refreshStatus()
            false
        }
    }

    fun activeDisplayIdForAgent(): Int? {
        val snap = _status.value
        return if (snap.featureEnabled && snap.virtualDisplayActive && snap.targetingBackground && snap.displayId > 0) {
            snap.displayId
        } else {
            null
        }
    }

    fun activeVirtualDisplayId(): Int? {
        val snap = _status.value
        return if (snap.virtualDisplayActive && snap.displayId > 0) snap.displayId else null
    }

    fun touchActivity() {
        if (_status.value.virtualDisplayActive) {
            lastActivityMs = System.currentTimeMillis()
        }
    }

    suspend fun switchToBackground(): Result<Int> {
        val started = startVirtualDisplay(targetForAgent = true)
        if (started.isSuccess) {
            touchActivity()
        }
        return started
    }

    fun switchToMain(): Boolean {
        val wasTargeting = _status.value.targetingBackground
        _status.update { it.copy(targetingBackground = false) }
        refreshStatus()
        return wasTargeting
    }

    suspend fun startVirtualDisplay(targetForAgent: Boolean = true): Result<Int> = withContext(Dispatchers.IO) {
        refreshStatus()
        val snap = _status.value
        if (!snap.featureEnabled) {
            return@withContext Result.failure(IllegalStateException("Layar latar belakang belum diaktifkan di Pengaturan."))
        }
        if (!snap.androidSupported) {
            return@withContext Result.failure(UnsupportedOperationException("Membutuhkan Android 11 ke atas."))
        }
        if (!snap.shizukuInstalled) {
            return@withContext Result.failure(IllegalStateException("Aplikasi Shizuku belum terpasang."))
        }
        if (!snap.shizukuBinderAlive) {
            return@withContext Result.failure(IllegalStateException("Layanan Shizuku belum berjalan."))
        }
        if (!snap.shizukuPermissionGranted) {
            return@withContext Result.failure(IllegalStateException("Izin Shizuku untuk A.S.U belum disetujui."))
        }

        val service = ensureUserServiceBound() ?: run {
            val msg = "Gagal menghubungkan layanan UserService Shizuku."
            _status.update { it.copy(lastError = msg) }
            refreshStatus()
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val existingId = runCatching { service.displayId }.getOrDefault(-1)
        if (existingId > 0) {
            lastActivityMs = System.currentTimeMillis()
            startIdleWatchdog()
            _status.update {
                it.copy(
                    virtualDisplayActive = true,
                    targetingBackground = targetForAgent,
                    displayId = existingId,
                    lastError = null
                )
            }
            refreshStatus()
            return@withContext Result.success(existingId)
        }

        val (targetW, targetH, targetDpi) = computeVirtualDisplaySpec()
        val createdId = runCatching {
            service.createVirtualDisplay(targetW, targetH, targetDpi)
        }.getOrElse { err ->
            Log.e(TAG, "createVirtualDisplay IPC error", err)
            -1
        }

        if (createdId <= 0) {
            val msg = if (snap.isRootModeWarning) {
                "Gagal membuat layar virtual (Shizuku mode root sering ditolak sistem — coba Wireless debugging/ADB)."
            } else {
                "ROM menolak pembuatan layar virtual."
            }
            _status.update { it.copy(lastError = msg, targetingBackground = false) }
            refreshStatus()
            return@withContext Result.failure(IllegalStateException(msg))
        }

        lastActivityMs = System.currentTimeMillis()
        startIdleWatchdog()
        _status.update {
            it.copy(
                virtualDisplayActive = true,
                targetingBackground = targetForAgent,
                displayId = createdId,
                width = targetW,
                height = targetH,
                lastError = null
            )
        }
        refreshStatus()
        Result.success(createdId)
    }

    suspend fun closeVirtualDisplay() = withContext(Dispatchers.IO) {
        idleWatchdogJob?.cancel()
        idleWatchdogJob = null
        lastActivityMs = 0L

        val service = shellService
        if (service != null) {
            runCatching { service.destroyVirtualDisplay() }
        }
        runCatching {
            if (service != null && Shizuku.pingBinder()) {
                Shizuku.unbindUserService(serviceArgs, serviceConnection, true)
            }
        }
        shellService = null
        _status.update {
            it.copy(
                serviceBound = false,
                virtualDisplayActive = false,
                targetingBackground = false,
                displayId = Display.INVALID_DISPLAY
            )
        }
        refreshStatus()
    }

    suspend fun launchComponent(packageName: String, className: String): Boolean = withContext(Dispatchers.IO) {
        val displayId = activeDisplayIdForAgent() ?: return@withContext false
        val service = shellService ?: return@withContext false
        touchActivity()
        runCatching { service.launchComponentOnDisplay(packageName, className, displayId) }
            .getOrDefault(false)
    }

    suspend fun launchUri(uri: String): Boolean = withContext(Dispatchers.IO) {
        val displayId = activeDisplayIdForAgent() ?: return@withContext false
        val service = shellService ?: return@withContext false
        touchActivity()
        runCatching { service.launchUriOnDisplay(uri, displayId) }
            .getOrDefault(false)
    }

    suspend fun injectTap(x: Int, y: Int): Boolean = withContext(Dispatchers.IO) {
        val displayId = activeDisplayIdForAgent() ?: return@withContext false
        val service = shellService ?: return@withContext false
        touchActivity()
        runCatching { service.injectTap(x, y, displayId) }.getOrDefault(false)
    }

    suspend fun injectLongPress(x: Int, y: Int, durationMs: Int = 650): Boolean = withContext(Dispatchers.IO) {
        val displayId = activeDisplayIdForAgent() ?: return@withContext false
        val service = shellService ?: return@withContext false
        touchActivity()
        runCatching { service.injectLongPress(x, y, durationMs, displayId) }.getOrDefault(false)
    }

    suspend fun injectSwipe(x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Int = 350): Boolean = withContext(Dispatchers.IO) {
        val displayId = activeDisplayIdForAgent() ?: return@withContext false
        val service = shellService ?: return@withContext false
        touchActivity()
        runCatching { service.injectSwipe(x1, y1, x2, y2, durationMs, displayId) }.getOrDefault(false)
    }

    suspend fun injectBack(): Boolean = withContext(Dispatchers.IO) {
        val displayId = activeDisplayIdForAgent() ?: return@withContext false
        val service = shellService ?: return@withContext false
        touchActivity()
        runCatching { service.injectKeyEvent(KeyEvent.KEYCODE_BACK, displayId) }.getOrDefault(false)
    }

    suspend fun captureBitmap(): Bitmap? = withContext(Dispatchers.IO) {
        if (activeDisplayIdForAgent() == null) return@withContext null
        val service = shellService ?: return@withContext null
        touchActivity()
        val jpeg = runCatching { service.captureScreenJpeg(78) }.getOrNull() ?: return@withContext null
        if (jpeg.isEmpty()) return@withContext null
        runCatching { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }.getOrNull()
    }

    private suspend fun ensureUserServiceBound(): IAsuShellService? {
        shellService?.let { return it }
        pendingBindDeferred?.let { inFlight ->
            return withTimeoutOrNull(BIND_TIMEOUT_MS) { inFlight.await() }
        }
        val deferred = CompletableDeferred<IAsuShellService?>()
        pendingBindDeferred = deferred
        val requested = runCatching {
            Shizuku.bindUserService(serviceArgs, serviceConnection)
            true
        }.getOrElse { err ->
            Log.e(TAG, "bindUserService threw", err)
            pendingBindDeferred = null
            deferred.complete(null)
            false
        }
        if (!requested) return null
        val bound = withTimeoutOrNull(BIND_TIMEOUT_MS) { deferred.await() }
        if (bound == null) {
            pendingBindDeferred = null
        }
        return bound
    }

    private fun startIdleWatchdog() {
        idleWatchdogJob?.cancel()
        idleWatchdogJob = scope.launch {
            while (true) {
                delay(30_000L)
                val snap = _status.value
                if (!snap.virtualDisplayActive) break
                val now = System.currentTimeMillis()
                if (VirtualScreenPolicy.shouldAutoShutdown(lastActivityMs, now)) {
                    Log.i(TAG, "Auto-closing VirtualDisplay after 10 minutes of idle")
                    closeVirtualDisplay()
                    break
                }
            }
        }
    }

    private fun computeVirtualDisplaySpec(): Triple<Int, Int, Int> {
        val dm = DisplayMetrics()
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.maximumWindowMetrics.bounds
            val realW = bounds.width().coerceAtLeast(480)
            val realH = bounds.height().coerceAtLeast(480)
            val dpi = appContext.resources.displayMetrics.densityDpi.coerceIn(160, 480)
            val scale = if (maxOf(realW, realH) > 1280) {
                1280f / maxOf(realW, realH).toFloat()
            } else {
                1f
            }
            val w = ((realW * scale).toInt() / 2) * 2
            val h = ((realH * scale).toInt() / 2) * 2
            return Triple(w.coerceAtLeast(480), h.coerceAtLeast(480), dpi)
        }
        @Suppress("DEPRECATION")
        wm?.defaultDisplay?.getRealMetrics(dm)
        val w = (dm.widthPixels.takeIf { it > 0 } ?: 1280).coerceIn(480, 1280)
        val h = (dm.heightPixels.takeIf { it > 0 } ?: 720).coerceIn(480, 1280)
        val dpi = dm.densityDpi.takeIf { it > 0 } ?: 240
        return Triple(w, h, dpi)
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val TAG = "VirtualScreenManager"
        private const val USER_SERVICE_TAG = "asu_virtual_screen_service"
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 4201
        private const val BIND_TIMEOUT_MS = 8_000L
    }
}
