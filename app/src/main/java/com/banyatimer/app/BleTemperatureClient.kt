package com.banyatimer.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import java.util.UUID

/** Reads the Bluetooth SIG Environmental Sensing temperature characteristic (0x2A6E). */
internal class BleTemperatureClient(
    context: Context,
    private val onStatus: (String) -> Unit,
    private val onReading: (Float, String) -> Unit
) {
    companion object {
        val SERVICE_UUID: UUID = UUID.fromString("0000181A-0000-1000-8000-00805f9b34fb")
        val TEMPERATURE_UUID: UUID = UUID.fromString("00002A6E-0000-1000-8000-00805f9b34fb")
    }

    private val appContext = context.applicationContext
    private val adapter: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private val handler = Handler(Looper.getMainLooper())
    private var scannerCallback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null
    private var closed = false
    private val scanTimeout = Runnable { stopScan(); if (!closed && gatt == null) onStatus("No compatible BLE thermometer found.") }

    @SuppressLint("MissingPermission")
    fun start() {
        if (closed) return
        val bluetooth = adapter
        if (bluetooth == null || !bluetooth.isEnabled) {
            onStatus("Turn on Bluetooth and try again.")
            return
        }
        val scanner = bluetooth.bluetoothLeScanner
        if (scanner == null) {
            onStatus("Bluetooth LE scanning is unavailable on this device.")
            return
        }
        stopScan()
        onStatus("Searching for standard BLE thermometers…")
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (closed || gatt != null) return
                val device = result.device ?: return
                stopScan()
                connect(device)
            }
            override fun onScanFailed(errorCode: Int) {
                onStatus("Bluetooth scan failed (code $errorCode).")
            }
        }
        scannerCallback = callback
        try {
            scanner.startScan(
                listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE_UUID)).build()),
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                callback
            )
            handler.postDelayed(scanTimeout, 15_000L)
        } catch (security: SecurityException) {
            onStatus("Bluetooth permission is required to scan.")
        } catch (failure: RuntimeException) {
            onStatus("Could not start Bluetooth scan.")
        }
    }

    @SuppressLint("MissingPermission")
    private fun connect(device: BluetoothDevice) {
        if (closed) return
        onStatus("Thermometer found. Connecting…")
        try {
            gatt = device.connectGatt(appContext, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(client: BluetoothGatt, status: Int, newState: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        onStatus("Thermometer connection failed (code $status).")
                        closeGatt()
                    } else if (newState == BluetoothProfile.STATE_CONNECTED) {
                        onStatus("Connected. Reading temperature…")
                        client.discoverServices()
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        onStatus("Thermometer disconnected.")
                        closeGatt()
                    }
                }

                override fun onServicesDiscovered(client: BluetoothGatt, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        onStatus("Could not inspect thermometer services.")
                        closeGatt()
                        return
                    }
                    val characteristic = client.getService(SERVICE_UUID)?.getCharacteristic(TEMPERATURE_UUID)
                    if (characteristic == null || characteristic.properties and BluetoothGattCharacteristic.PROPERTY_READ == 0) {
                        onStatus("Device does not expose a readable standard temperature characteristic.")
                        closeGatt()
                        return
                    }
                    if (!client.readCharacteristic(characteristic)) {
                        onStatus("Could not request a temperature reading.")
                        closeGatt()
                    }
                }

                @Deprecated("Deprecated by Android 13; retained for API 23–35 compatibility")
                override fun onCharacteristicRead(
                    client: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    status: Int
                ) {
                    if (characteristic.uuid != TEMPERATURE_UUID) return
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        onStatus("Temperature read failed (code $status).")
                    } else {
                        val raw = characteristic.value
                        val value = BleTemperatureProtocol.decodeHundredthsCelsius(raw)
                        if (value == null) onStatus("Thermometer returned an invalid temperature value.")
                        else if (value !in -30f..100f) onStatus("Reading is outside the supported recording range (-30 to 100 °C).")
                        else onReading(value, "Bluetooth LE · Environmental Sensing Service")
                    }
                    closeGatt()
                }
            })
        } catch (security: SecurityException) {
            onStatus("Bluetooth connect permission is required.")
            closeGatt()
        } catch (failure: RuntimeException) {
            onStatus("Could not connect to the thermometer.")
            closeGatt()
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScan() {
        handler.removeCallbacks(scanTimeout)
        val callback = scannerCallback ?: return
        scannerCallback = null
        try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: Exception) { }
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        val current = gatt
        gatt = null
        try { current?.disconnect() } catch (_: Exception) { }
        try { current?.close() } catch (_: Exception) { }
    }

    fun close() {
        closed = true
        stopScan()
        closeGatt()
    }
}

internal object BleTemperatureProtocol {
    /** Bluetooth SIG Temperature characteristic: signed 16-bit little-endian, 0.01 °C. */
    fun decodeHundredthsCelsius(value: ByteArray?): Float? {
        if (value == null || value.size < 2) return null
        val raw = ((value[1].toInt() shl 8) or (value[0].toInt() and 0xff)).toShort().toInt()
        val decoded = raw / 100f
        return decoded.takeIf { it.isFinite() }
    }
}
