package app.airctl.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import app.airctl.protocol.BleAdvert

/**
 * Listens for Libratone BLE advertisements (batteries + lid without a connection), like the official app does while
 * it is open. The filter on the manufacturer id runs in the Bluetooth chip, so no other devices reach the app.
 * The caller checks the BLUETOOTH_SCAN permission (requested with neverForLocation).
 */
@SuppressLint("MissingPermission")
class BleScanner(private val adapter: BluetoothAdapter?, private val onAdvert: (BleAdvert) -> Unit) {
    private var running = false

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val data = result.scanRecord?.getManufacturerSpecificData(BleAdvert.COMPANY) ?: return
            BleAdvert.parse(data)?.let(onAdvert)
        }
    }

    fun start() {
        val scanner = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner ?: return
        if (running) return
        val filter = ScanFilter.Builder().setManufacturerData(BleAdvert.COMPANY, ByteArray(0)).build()
        // Balanced: the earbuds advertise several times a second while the lid is open, a few hits are enough
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_BALANCED).build()
        runCatching { scanner.startScan(listOf(filter), settings, callback) }.onSuccess { running = true }
    }

    fun stop() {
        if (!running) return
        running = false
        runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
    }
}
