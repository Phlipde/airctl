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
 * it is open. The filter on the Libratone manufacturer id runs in the Bluetooth chip; other Libratone devices
 * (speakers) still arrive and are dropped by the MAC match in Earbuds.
 * The caller checks the BLUETOOTH_SCAN permission (requested with neverForLocation).
 */
@SuppressLint("MissingPermission")
class BleScanner(
    private val adapter: BluetoothAdapter?,
    private val onAdvert: (BleAdvert) -> Unit,
    /** Every Libratone payload (parsed or not) and scan errors, for the log while the format is unconfirmed. */
    private val log: (String) -> Unit = {},
) {
    /** Payloads already logged, so the log is not flooded (several adverts per second). */
    private val seen = HashSet<String>()
    private var running = false

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val data = result.scanRecord?.getManufacturerSpecificData(BleAdvert.COMPANY) ?: return
            val hex = data.joinToString(" ") { "%02X".format(it) }
            if (seen.size < 100 && seen.add(hex)) log("BLE ${result.device.address}: $hex")
            BleAdvert.parse(data)?.let(onAdvert)
        }

        override fun onScanFailed(errorCode: Int) {
            running = false
            log("BLE-Scan fehlgeschlagen: Code $errorCode")
        }
    }

    fun start() {
        if (running) return
        val scanner = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner ?: return log("BLE-Scan: Bluetooth aus")
        val filter = ScanFilter.Builder().setManufacturerData(BleAdvert.COMPANY, ByteArray(0)).build()
        // Balanced: the earbuds advertise several times a second while the lid is open, a few hits are enough
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_BALANCED).build()
        runCatching { scanner.startScan(listOf(filter), settings, callback) }
            .onSuccess { running = true; log("BLE-Scan gestartet") }
            .onFailure { log("BLE-Scan nicht gestartet: ${it.message}") }
    }

    fun stop() {
        if (!running) return
        running = false
        runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
    }
}
