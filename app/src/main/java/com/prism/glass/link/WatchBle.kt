package com.prism.glass.link

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

/** BLE discovery for boAt Ultima Prism / WA37V1. No unverified proprietary frames are sent. */
object WatchBle {
    data class Found(val device: BluetoothDevice, val name: String, val address: String, val rssi: Int)
    enum class Status { IDLE, SCANNING, CONNECTING, DISCOVERING, GATT_READY, DISCONNECTED, ERROR }

    val devices = MutableStateFlow<List<Found>>(emptyList())
    val status = MutableStateFlow(Status.IDLE)
    val message = MutableStateFlow("Bluetooth not started")
    val services = MutableStateFlow<List<String>>(emptyList())

    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null
    private var callback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null
    private val handler = Handler(Looper.getMainLooper())
    private var scanTimeout: Runnable? = null
    private var gattTimeout: Runnable? = null
    private val uartService = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
    private val knownAddress = "CB:56:00:25:8E:23"

    @SuppressLint("MissingPermission")
    fun startScan(context: Context) {
        stopScan()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter
        if (adapter == null || !adapter.isEnabled) {
            status.value = Status.ERROR
            message.value = "Turn on Bluetooth, then scan again."
            return
        }
        val leScanner = adapter.bluetoothLeScanner
        if (leScanner == null) {
            status.value = Status.ERROR
            message.value = "Bluetooth LE scanner is unavailable on this phone."
            return
        }
        scanner = leScanner
        devices.value = emptyList()
        status.value = Status.SCANNING
        message.value = "Scanning nearby Bluetooth LE devices…"
        val cb = object : ScanCallback() {
            override fun onScanResult(type: Int, result: ScanResult) {
                val d = result.device ?: return
                val n = result.scanRecord?.deviceName ?: d.name ?: "Unknown device"
                val addr = d.address ?: return
                // Only show the target boAt Ultima Prism / PRISM watch.
                // Prefer its advertised name; retain the previously observed device
                // address as a fallback for firmware that omits its local name.
                val identity = n.uppercase()
                val addressMatches = addr.equals(knownAddress, ignoreCase = true) ||
                    addr.endsWith("8E:23", ignoreCase = true)
                val nameMatches = listOf("PRISM", "BOAT", "BO\u0041T", "ULTIMA", "WA37")
                    .any { identity.contains(it) }
                if (!nameMatches && !addressMatches) return
                val displayName = if (n == "Unknown device" && addressMatches) "boAt Ultima Prism (WA37V1)" else n
                val item = Found(d, displayName, addr, result.rssi)
                devices.value = (devices.value.filterNot { it.address == addr } + item).sortedByDescending { it.rssi }
                message.value = "Found ${devices.value.size} matching PRISM watch device(s)."
            }
            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { onScanResult(0, it) }
            }
            override fun onScanFailed(errorCode: Int) {
                status.value = Status.ERROR
                message.value = "BLE scan failed (code $errorCode). Check Nearby devices permission and Bluetooth."
            }
        }
        callback = cb
        try {
            leScanner.startScan(cb)
            scanTimeout = Runnable {
                stopScan()
                if (status.value == Status.SCANNING) {
                    status.value = Status.IDLE
                    message.value = if (devices.value.isEmpty()) "No matching PRISM watch found. Keep the watch awake, disconnect it from the boAt app on other phones, then scan again. If it still does not appear, the watch may be advertising under a different or private name/address." else "Scan complete. Only matching PRISM watch devices are shown."
                }
            }.also { handler.postDelayed(it, 15000L) }
        } catch (_: SecurityException) {
            status.value = Status.ERROR
            message.value = "Bluetooth scan permission denied."
        } catch (e: Exception) {
            status.value = Status.ERROR
            message.value = "Could not start scan: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val s = scanner
        val c = callback
        if (s != null && c != null) try { s.stopScan(c) } catch (_: Exception) {}
        callback = null
        scanner = null
        scanTimeout?.let { handler.removeCallbacks(it) }
        scanTimeout = null
    }

    @SuppressLint("MissingPermission")
    fun connect(context: Context, found: Found) {
        stopScan()
        close()
        gattTimeout?.let { handler.removeCallbacks(it) }; gattTimeout = null
        status.value = Status.CONNECTING
        message.value = "Connecting to ${found.name}…"
        services.value = emptyList()
        val cb = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, statusCode: Int, newState: Int) {
                if (gatt !== g) { g.close(); return }
                if (statusCode != BluetoothGatt.GATT_SUCCESS) {
                    status.value = Status.ERROR
                    message.value = "GATT connection failed (status $statusCode). Keep the stock boAt app disconnected and retry."
                    g.close()
                    if (gatt === g) gatt = null
                    return
                }
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    gattTimeout?.let { handler.removeCallbacks(it) }; gattTimeout = null
                    status.value = Status.DISCOVERING
                    message.value = "Bluetooth connected. Discovering watch services…"
                    g.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    status.value = Status.DISCONNECTED
                    message.value = "Watch disconnected."
                    g.close()
                    if (gatt === g) gatt = null
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, statusCode: Int) {
                if (gatt !== g) return
                if (statusCode != BluetoothGatt.GATT_SUCCESS) {
                    status.value = Status.ERROR
                    message.value = "Connected, but service discovery failed (status $statusCode)."
                    return
                }
                services.value = g.services.map { service ->
                    val chars = service.characteristics.joinToString { ch ->
                        "${ch.uuid} [${properties(ch.properties)}]"
                    }
                    if (chars.isEmpty()) service.uuid.toString() else "${service.uuid}\n$chars"
                }
                val hasUart = g.services.any { it.uuid == uartService }
                status.value = Status.GATT_READY
                message.value = if (hasUart) {
                    "GATT ready • Nordic UART service found. WA37V1 authentication and data commands still need verified protocol frames."
                } else {
                    "GATT ready • services discovered, but Nordic UART was not advertised. No watch commands were sent."
                }
            }
        }
        try {
            gatt = if (Build.VERSION.SDK_INT >= 23)
                found.device.connectGatt(context.applicationContext, false, cb, BluetoothDevice.TRANSPORT_LE)
            else found.device.connectGatt(context.applicationContext, false, cb)
            gattTimeout = Runnable {
                if (status.value == Status.CONNECTING || status.value == Status.DISCOVERING) {
                    status.value = Status.ERROR
                    message.value = "Connection timed out. Close the boAt app on other phones, keep the watch awake and retry."
                    close()
                }
            }.also { handler.postDelayed(it, 20000L) }
        } catch (_: SecurityException) {
            status.value = Status.ERROR
            message.value = "Bluetooth connect permission denied."
        } catch (e: Exception) {
            status.value = Status.ERROR
            message.value = "Could not connect: ${e.message}"
        }
    }

    private fun properties(p: Int): String = buildList {
        if (p and BluetoothGattCharacteristic.PROPERTY_READ != 0) add("read")
        if (p and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) add("write")
        if (p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) add("write-no-response")
        if (p and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) add("notify")
        if (p and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) add("indicate")
    }.joinToString("/")

    @SuppressLint("MissingPermission")
    fun close() {
        gattTimeout?.let { handler.removeCallbacks(it) }; gattTimeout = null
        try { gatt?.disconnect() } catch (_: Exception) {}
        try { gatt?.close() } catch (_: Exception) {}
        gatt = null
        if (status.value != Status.ERROR) status.value = Status.DISCONNECTED
    }
}
