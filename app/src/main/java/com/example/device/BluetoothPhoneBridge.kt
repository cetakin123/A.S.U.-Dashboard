package com.example.device

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BluetoothPhoneStatus(
    val isPhoneConnected: Boolean = false,
    val connectedPhoneName: String? = null,
    val mapProfileConnected: Boolean = false,
    val hfpProfileConnected: Boolean = false,
    val activeCallInfo: String? = null,
    val latestMessageSender: String? = null,
    val latestMessagePreview: String? = null,
    val latestMessageHandle: String? = null,
    val latestDeviceAddress: String? = null,
    val lastEventAtMs: Long = 0L
)

/**
 * Head unit Bluetooth phone bridge supporting Android 7..12+ (API 24-34):
 * - Binds Bluetooth MAP Client (profile 18) and HFP Client (profile 16) via reflection-safe proxies.
 * - Captures incoming phone SMS/notifications relayed via MAP Client and HFP call state events.
 * - Allows hands-free reply dispatch back to the connected phone when MAP Client is active.
 */
class BluetoothPhoneBridge(
    context: Context,
    private val onBluetoothMessageReceived: (deviceName: String?, sender: String, body: String, handle: String?) -> Unit = { _, _, _, _ -> },
    private val onIncomingCallDetected: (deviceName: String?, callerInfo: String) -> Unit = { _, _ -> }
) {
    companion object {
        private const val TAG = "BluetoothPhoneBridge"
        private const val PROFILE_HEADSET_CLIENT = 16
        private const val PROFILE_MAP_CLIENT = 18

        private const val ACTION_HFP_CONNECTION_CHANGED =
            "android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED"
        private const val ACTION_HFP_CALL_CHANGED =
            "android.bluetooth.headsetclient.profile.action.CALL_CHANGED"
        private const val EXTRA_HFP_CALL = "android.bluetooth.headsetclient.extra.CALL"

        private const val ACTION_MAP_CONNECTION_CHANGED =
            "android.bluetooth.mapmce.profile.action.CONNECTION_STATE_CHANGED"
        private const val ACTION_MAP_MESSAGE_RECEIVED =
            "android.bluetooth.mapmce.profile.action.MESSAGE_RECEIVED"
        private const val ACTION_MAP_MESSAGE_SENT =
            "android.bluetooth.mapmce.profile.action.MESSAGE_SENT_STATUS_CHANGED"
        private const val EXTRA_MAP_SENDER_NAME =
            "android.bluetooth.mapmce.extra.SENDER_CONTACT_NAME"
        private const val EXTRA_MAP_SENDER_URI =
            "android.bluetooth.mapmce.extra.SENDER_CONTACT_URI"
        private const val EXTRA_MAP_MESSAGE_HANDLE =
            "android.bluetooth.mapmce.extra.MESSAGE_HANDLE"
    }

    private val appContext = context.applicationContext ?: context
    private val _status = MutableStateFlow(BluetoothPhoneStatus())
    val status: StateFlow<BluetoothPhoneStatus> = _status.asStateFlow()

    @Volatile
    private var hfpClientProxy: BluetoothProfile? = null

    @Volatile
    private var mapClientProxy: BluetoothProfile? = null

    @Volatile
    private var lastConnectedDevice: BluetoothDevice? = null

    @Volatile
    private var lastSenderContactUri: String? = null

    private var receiverRegistered = false

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            when (profile) {
                PROFILE_HEADSET_CLIENT -> hfpClientProxy = proxy
                PROFILE_MAP_CLIENT -> mapClientProxy = proxy
            }
            refreshStatus()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                PROFILE_HEADSET_CLIENT -> hfpClientProxy = null
                PROFILE_MAP_CLIENT -> mapClientProxy = null
            }
            refreshStatus()
        }
    }

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                ACTION_MAP_MESSAGE_RECEIVED -> handleMapMessageReceived(intent)
                ACTION_HFP_CALL_CHANGED -> handleHfpCallChanged(intent)
                ACTION_MAP_CONNECTION_CHANGED,
                ACTION_HFP_CONNECTION_CHANGED,
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    if (action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                        val device = getBluetoothDeviceExtra(intent)
                        if (device != null) {
                            lastConnectedDevice = device
                        }
                    }
                    refreshStatus()
                }
            }
        }
    }

    init {
        bindProfiles()
        registerReceivers()
        refreshStatus()
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun bluetoothAdapter(): BluetoothAdapter? {
        return runCatching {
            val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            manager?.adapter
        }.getOrNull()
    }

    private fun bindProfiles() {
        val adapter = bluetoothAdapter() ?: return
        runCatching {
            adapter.getProfileProxy(appContext, profileListener, PROFILE_HEADSET_CLIENT)
        }
        runCatching {
            adapter.getProfileProxy(appContext, profileListener, PROFILE_MAP_CLIENT)
        }
    }

    private fun registerReceivers() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_MAP_CONNECTION_CHANGED)
            addAction(ACTION_MAP_MESSAGE_RECEIVED)
            addAction(ACTION_MAP_MESSAGE_SENT)
            addAction(ACTION_HFP_CONNECTION_CHANGED)
            addAction(ACTION_HFP_CALL_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                btReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }.onFailure { err ->
            Log.w(TAG, "Failed to register Bluetooth phone broadcast receiver", err)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshStatus(): BluetoothPhoneStatus {
        val adapter = bluetoothAdapter()
        if (adapter == null || !hasBluetoothConnectPermission()) {
            val empty = BluetoothPhoneStatus(
                latestMessageSender = _status.value.latestMessageSender,
                latestMessagePreview = _status.value.latestMessagePreview,
                latestMessageHandle = _status.value.latestMessageHandle,
                lastEventAtMs = _status.value.lastEventAtMs
            )
            _status.value = empty
            return empty
        }

        val hfpDevices = runCatching { hfpClientProxy?.connectedDevices.orEmpty() }.getOrDefault(emptyList())
        val mapDevices = runCatching { mapClientProxy?.connectedDevices.orEmpty() }.getOrDefault(emptyList())
        val a2dpConnected = runCatching {
            adapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
        }.getOrDefault(false)
        val headsetConnected = runCatching {
            adapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED
        }.getOrDefault(false)

        val primaryDevice = mapDevices.firstOrNull()
            ?: hfpDevices.firstOrNull()
            ?: lastConnectedDevice?.takeIf { isDeviceLikelyConnected(it) }
            ?: runCatching {
                adapter.bondedDevices?.firstOrNull { isDeviceLikelyConnected(it) }
            }.getOrNull()

        if (primaryDevice != null) {
            lastConnectedDevice = primaryDevice
        }

        val deviceName = primaryDevice?.let { dev ->
            runCatching { dev.name }.getOrNull()?.takeIf { it.isNotBlank() }
        }
        val deviceAddress = primaryDevice?.let { dev ->
            runCatching { dev.address }.getOrNull()
        }

        val connected = mapDevices.isNotEmpty() ||
            hfpDevices.isNotEmpty() ||
            a2dpConnected ||
            headsetConnected ||
            primaryDevice != null

        val next = _status.value.copy(
            isPhoneConnected = connected,
            connectedPhoneName = deviceName ?: _status.value.connectedPhoneName?.takeIf { connected },
            mapProfileConnected = mapDevices.isNotEmpty(),
            hfpProfileConnected = hfpDevices.isNotEmpty() || headsetConnected,
            latestDeviceAddress = deviceAddress ?: _status.value.latestDeviceAddress
        )
        _status.value = next
        return next
    }

    @SuppressLint("MissingPermission")
    private fun isDeviceLikelyConnected(device: BluetoothDevice): Boolean {
        return runCatching {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun handleMapMessageReceived(intent: Intent) {
        val device = getBluetoothDeviceExtra(intent)
        if (device != null) {
            lastConnectedDevice = device
        }
        val deviceName = if (hasBluetoothConnectPermission()) {
            runCatching { device?.name }.getOrNull()?.takeIf { !it.isNullOrBlank() }
        } else null
            ?: _status.value.connectedPhoneName

        val sender = intent.getStringExtra(EXTRA_MAP_SENDER_NAME)?.trim().orEmpty()
            .ifBlank {
                intent.getStringExtra(EXTRA_MAP_SENDER_URI)
                    ?.substringAfter(":")
                    ?.trim()
                    .orEmpty()
            }
            .ifBlank { "Kontak HP" }
        val senderUri = intent.getStringExtra(EXTRA_MAP_SENDER_URI)?.trim()
        if (!senderUri.isNullOrBlank()) {
            lastSenderContactUri = senderUri
        }
        val body = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val handle = intent.getStringExtra(EXTRA_MAP_MESSAGE_HANDLE)?.trim()
        if (body.isBlank() && sender == "Kontak HP") return

        _status.value = _status.value.copy(
            isPhoneConnected = true,
            connectedPhoneName = deviceName ?: _status.value.connectedPhoneName,
            mapProfileConnected = true,
            latestMessageSender = sender,
            latestMessagePreview = body,
            latestMessageHandle = handle,
            latestDeviceAddress = runCatching { device?.address }.getOrNull() ?: _status.value.latestDeviceAddress,
            lastEventAtMs = System.currentTimeMillis()
        )
        onBluetoothMessageReceived(deviceName, sender, body, handle)
    }

    @SuppressLint("MissingPermission")
    private fun handleHfpCallChanged(intent: Intent) {
        val device = getBluetoothDeviceExtra(intent)
        if (device != null) {
            lastConnectedDevice = device
        }
        val deviceName = if (hasBluetoothConnectPermission()) {
            runCatching { device?.name }.getOrNull()?.takeIf { !it.isNullOrBlank() }
        } else null
            ?: _status.value.connectedPhoneName

        val callObj = @Suppress("DEPRECATION") intent.extras?.get(EXTRA_HFP_CALL) ?: return
        val callState = runCatching {
            val m = callObj.javaClass.getMethod("getState")
            (m.invoke(callObj) as? Int) ?: -1
        }.getOrDefault(-1)
        val number = runCatching {
            val m = callObj.javaClass.getMethod("getNumber")
            (m.invoke(callObj) as? String)?.trim().orEmpty()
        }.getOrDefault("")

        // HFP call states: 0=ACTIVE, 1=HELD, 2=DIALING, 3=ALERTING, 4=INCOMING, 5=WAITING, 7=TERMINATED
        val callSummary = when (callState) {
            4, 5 -> "Panggilan masuk: ${number.ifBlank { "Nomor tidak dikenal" }}"
            0 -> "Panggilan aktif: ${number.ifBlank { "Tersambung" }}"
            2, 3 -> "Memanggil: ${number.ifBlank { "Kontak" }}"
            7 -> null
            else -> _status.value.activeCallInfo
        }

        _status.value = _status.value.copy(
            isPhoneConnected = true,
            connectedPhoneName = deviceName ?: _status.value.connectedPhoneName,
            hfpProfileConnected = true,
            activeCallInfo = callSummary,
            lastEventAtMs = System.currentTimeMillis()
        )

        if ((callState == 4 || callState == 5) && !callSummary.isNullOrBlank()) {
            onIncomingCallDetected(deviceName, callSummary)
        }
    }

    @SuppressLint("MissingPermission")
    fun replyViaMap(replyText: String): Boolean {
        val clean = replyText.trim()
        val proxy = mapClientProxy ?: return false
        val device = lastConnectedDevice
            ?: runCatching { proxy.connectedDevices.firstOrNull() }.getOrNull()
            ?: return false
        val uriText = lastSenderContactUri ?: return false
        if (clean.isBlank() || !hasBluetoothConnectPermission()) return false

        val recipientUri = runCatching { Uri.parse(uriText) }.getOrNull() ?: return false
        return runCatching {
            val method = proxy.javaClass.getMethod(
                "sendMessage",
                BluetoothDevice::class.java,
                Array<Uri>::class.java,
                String::class.java,
                PendingIntent::class.java,
                PendingIntent::class.java
            )
            (method.invoke(proxy, device, arrayOf(recipientUri), clean, null, null) as? Boolean) == true
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun getBluetoothDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    fun release() {
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(btReceiver) }
            receiverRegistered = false
        }
        val adapter = bluetoothAdapter()
        hfpClientProxy?.let { proxy ->
            runCatching { adapter?.closeProfileProxy(PROFILE_HEADSET_CLIENT, proxy) }
        }
        mapClientProxy?.let { proxy ->
            runCatching { adapter?.closeProfileProxy(PROFILE_MAP_CLIENT, proxy) }
        }
        hfpClientProxy = null
        mapClientProxy = null
    }
}
