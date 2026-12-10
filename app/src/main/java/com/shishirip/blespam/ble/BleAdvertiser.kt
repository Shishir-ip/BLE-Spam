package com.shishirip.blespam.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.AdvertisingSet
import android.bluetooth.le.AdvertisingSetCallback
import android.bluetooth.le.AdvertisingSetParameters
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * Thin wrapper over the platform BLE advertiser.
 *
 * Every spammer owns its own instance so several of them can broadcast at the
 * same time. Extended advertising is used when the radio supports it and falls
 * back to legacy advertising the moment the controller rejects a payload.
 */
@SuppressLint("MissingPermission")
class BleAdvertiser(context: Context, private val onPacket: () -> Unit) {

    private val appContext = context.applicationContext

    private val adapter: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            ?: BluetoothAdapter.getDefaultAdapter()

    private val advertiser: BluetoothLeAdvertiser? get() = adapter?.bluetoothLeAdvertiser

    private var legacyActive = false
    private var setCallback: AdvertisingSetCallback? = null

    private val legacyCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) = Unit

        override fun onStartFailure(errorCode: Int) {
            Log.w(TAG, "legacy advertising rejected: $errorCode")
        }
    }

    fun advertise(
        data: AdvertiseData,
        scanResponse: AdvertiseData? = null,
        connectable: Boolean = false,
        legacyOnly: Boolean = false
    ) {
        val adv = advertiser ?: return
        if (!legacyOnly && supportsExtended()) {
            startExtended(adv, data, connectable)
        } else {
            startLegacy(adv, data, scanResponse, connectable)
        }
    }

    fun stop() {
        val adv = advertiser
        setCallback?.let { callback ->
            runCatching { adv?.stopAdvertisingSet(callback) }
        }
        setCallback = null
        if (legacyActive) {
            runCatching { adv?.stopAdvertising(legacyCallback) }
            legacyActive = false
        }
    }

    private fun startLegacy(
        adv: BluetoothLeAdvertiser,
        data: AdvertiseData,
        scanResponse: AdvertiseData?,
        connectable: Boolean
    ) {
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(connectable)
            .setTimeout(0)
            .build()
        runCatching { adv.startAdvertising(settings, data, scanResponse, legacyCallback) }
            .onSuccess {
                legacyActive = true
                onPacket()
            }
            .onFailure { Log.w(TAG, "legacy advertising threw: ${it.message}") }
    }

    private fun startExtended(adv: BluetoothLeAdvertiser, data: AdvertiseData, connectable: Boolean) {
        val params = AdvertisingSetParameters.Builder()
            .setLegacyMode(false)
            .setInterval(AdvertisingSetParameters.INTERVAL_MIN)
            .setTxPowerLevel(AdvertisingSetParameters.TX_POWER_HIGH)
            .setConnectable(connectable)
            .setScannable(false)
            .setPrimaryPhy(BluetoothDevice.PHY_LE_1M)
            .setSecondaryPhy(BluetoothDevice.PHY_LE_1M)
            .build()

        val callback = object : AdvertisingSetCallback() {
            override fun onAdvertisingSetStarted(set: AdvertisingSet?, txPower: Int, status: Int) {
                if (status == STATUS_OK) return
                Log.w(TAG, "extended advertising rejected: $status")
                if (status == STATUS_DATA_TOO_LARGE) extendedUnsupported = true
                setCallback = null
                startLegacy(adv, data, null, connectable)
            }
        }

        setCallback = callback
        runCatching { adv.startAdvertisingSet(params, data, null, null, null, callback) }
            .onSuccess { onPacket() }
            .onFailure {
                Log.w(TAG, "extended advertising threw: ${it.message}")
                setCallback = null
                startLegacy(adv, data, null, connectable)
            }
    }

    private fun supportsExtended(): Boolean = extendedAvailable(appContext)

    companion object {
        private const val TAG = "BleAdvertiser"
        private const val STATUS_OK = 0
        private const val STATUS_DATA_TOO_LARGE = 2

        /** Mirrors the user facing "extended advertising" switch. */
        @Volatile
        var extendedAdvertisingEnabled: Boolean = true

        /** Latched once the controller reports that extended payloads do not fit. */
        @Volatile
        private var extendedUnsupported: Boolean = false

        /** True when the radio can carry payloads longer than a legacy advertisement. */
        fun extendedAvailable(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            if (!extendedAdvertisingEnabled || extendedUnsupported) return false
            val current = (context.applicationContext
                .getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
                ?: return false
            return runCatching {
                current.isLeExtendedAdvertisingSupported && current.leMaximumAdvertisingDataLength >= 62
            }.getOrDefault(false)
        }
    }
}
