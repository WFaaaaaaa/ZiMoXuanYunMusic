package com.youyun.zymusic

import android.Manifest
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object BluetoothAudio {
    data class BtDevice(
        val name: String,
        val address: String,
        val bonded: Boolean,
        val connected: Boolean,
        val audio: Boolean
    )

    private var a2dp: BluetoothA2dp? = null
    private var proxyRequested = false

    fun adapter(context: Context): BluetoothAdapter? =
        (context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE)
            as? BluetoothManager)?.adapter

    fun isSupported(context: Context): Boolean = adapter(context) != null

    fun isEnabled(context: Context): Boolean =
        runCatching { adapter(context)?.isEnabled == true }.getOrDefault(false)

    fun requiredPermissions(): List<String> = when {
        Build.VERSION.SDK_INT >= 31 -> listOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
        )
        else -> listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    fun hasPermissions(context: Context): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureProxy(context: Context) {
        if (a2dp != null || proxyRequested) return
        val adapter = adapter(context) ?: return
        proxyRequested = true
        runCatching {
            adapter.getProfileProxy(
                context.applicationContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        if (profile == BluetoothProfile.A2DP) a2dp = proxy as? BluetoothA2dp
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        if (profile == BluetoothProfile.A2DP) {
                            a2dp = null
                            proxyRequested = false
                        }
                    }
                },
                BluetoothProfile.A2DP
            )
        }
    }

    private fun isAudio(device: BluetoothDevice): Boolean {
        val major = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
        return major == BluetoothClass.Device.Major.AUDIO_VIDEO ||
            major == BluetoothClass.Device.Major.WEARABLE ||
            major == null || major == BluetoothClass.Device.Major.MISC ||
            major == BluetoothClass.Device.Major.UNCATEGORIZED
    }

    private fun connectedAddresses(context: Context): Set<String> {
        ensureProxy(context)
        val fromProfile = runCatching {
            a2dp?.connectedDevices?.map { it.address }?.toSet()
        }.getOrNull().orEmpty()
        if (fromProfile.isNotEmpty()) return fromProfile
        return runCatching {
            adapter(context)?.bondedDevices.orEmpty()
                .filter { device ->
                    runCatching {
                        val method = device.javaClass.getMethod("isConnected")
                        method.invoke(device) as? Boolean == true
                    }.getOrDefault(false)
                }
                .map { it.address }
                .toSet()
        }.getOrDefault(emptySet())
    }

    private fun toBtDevice(device: BluetoothDevice, connected: Set<String>): BtDevice =
        BtDevice(
            name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: "蓝牙设备",
            address = device.address,
            bonded = runCatching { device.bondState == BluetoothDevice.BOND_BONDED }
                .getOrDefault(false),
            connected = device.address in connected,
            audio = isAudio(device)
        )

    fun bondedDevices(context: Context): List<BtDevice> {
        if (!hasPermissions(context)) return emptyList()
        val connected = connectedAddresses(context)
        return runCatching {
            adapter(context)?.bondedDevices.orEmpty()
                .map { toBtDevice(it, connected) }
                .filter { it.audio }
                .sortedWith(compareByDescending<BtDevice> { it.connected }.thenBy { it.name })
        }.getOrDefault(emptyList())
    }

    class Discovery(
        private val context: Context,
        private val onUpdate: (List<BtDevice>, Boolean) -> Unit
    ) {
        private val found = linkedMapOf<String, BluetoothDevice>()
        private var receiver: BroadcastReceiver? = null

        fun start() {
            stop()
            val adapter = adapter(context) ?: run {
                onUpdate(emptyList(), false)
                return
            }
            if (!isEnabled(context) || !hasPermissions(context)) {
                onUpdate(emptyList(), false)
                return
            }
            val appContext = context.applicationContext
            val r = object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    when (intent.action) {
                        BluetoothDevice.ACTION_FOUND -> {
                            val device = if (Build.VERSION.SDK_INT >= 33) {
                                intent.getParcelableExtra(
                                    BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                            }
                            if (device != null) {
                                found[device.address] = device
                                emit(true)
                            }
                        }
                        BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> emit(false)
                        BluetoothDevice.ACTION_BOND_STATE_CHANGED,
                        BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                        BluetoothDevice.ACTION_ACL_CONNECTED,
                        BluetoothDevice.ACTION_ACL_DISCONNECTED -> emit(isDiscovering())
                    }
                }
            }
            receiver = r
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            }
            runCatching { appContext.registerReceiver(r, filter) }
            runCatching { if (adapter.isDiscovering) adapter.cancelDiscovery() }
            val started = runCatching { adapter.startDiscovery() }.getOrDefault(false)
            AppLog.event(AppLog.SYSTEM, "bluetooth_discovery_start", "started" to started)
            emit(started)
        }

        private fun isDiscovering(): Boolean =
            runCatching { adapter(context)?.isDiscovering == true }.getOrDefault(false)

        private fun emit(discovering: Boolean) {
            val connected = connectedAddresses(context)
            val list = found.values
                .map { toBtDevice(it, connected) }
                .filter { it.audio }
                .sortedWith(
                    compareByDescending<BtDevice> { it.connected }
                        .thenByDescending { it.bonded }
                        .thenBy { it.name }
                )
            onUpdate(list, discovering)
        }

        fun stop() {
            val r = receiver ?: return
            receiver = null
            runCatching { context.applicationContext.unregisterReceiver(r) }
            runCatching {
                val adapter = adapter(context)
                if (adapter?.isDiscovering == true) adapter.cancelDiscovery()
            }
        }
    }

    private fun profileCall(context: Context, address: String, methodName: String): Boolean {
        ensureProxy(context)
        val device = runCatching { adapter(context)?.getRemoteDevice(address) }
            .getOrNull() ?: return false
        val proxy = a2dp ?: return false
        return runCatching {
            val method = proxy.javaClass.getMethod(methodName, BluetoothDevice::class.java)
            method.invoke(proxy, device) as? Boolean ?: true
        }.getOrDefault(false)
    }

    fun connect(context: Context, address: String): String {
        if (!isEnabled(context)) return "蓝牙未开启"
        if (!hasPermissions(context)) return "缺少蓝牙权限"
        val device = runCatching { adapter(context)?.getRemoteDevice(address) }
            .getOrNull() ?: return "找不到这个蓝牙设备"
        val bonded = runCatching { device.bondState == BluetoothDevice.BOND_BONDED }
            .getOrDefault(false)
        if (!bonded) {
            val started = runCatching { device.createBond() }.getOrDefault(false)
            AppLog.event(AppLog.SYSTEM, "bluetooth_bond", "address" to address,
                "started" to started)
            return if (started) "正在配对，请在弹窗中确认，配对后会自动连接"
            else "配对失败，请确认设备在配对模式"
        }
        runCatching {
            val adapter = adapter(context)
            if (adapter?.isDiscovering == true) adapter.cancelDiscovery()
        }
        val ok = profileCall(context, address, "connect")
        AppLog.event(AppLog.SYSTEM, "bluetooth_connect", "address" to address, "ok" to ok)
        return if (ok) "正在连接蓝牙设备…" else "连接请求没发出去，请确认设备已开机并在附近"
    }

    fun disconnect(context: Context, address: String): String {
        val ok = profileCall(context, address, "disconnect")
        AppLog.event(AppLog.SYSTEM, "bluetooth_disconnect", "address" to address, "ok" to ok)
        return if (ok) "正在断开蓝牙设备…" else "断开失败，请稍后再试"
    }
}
