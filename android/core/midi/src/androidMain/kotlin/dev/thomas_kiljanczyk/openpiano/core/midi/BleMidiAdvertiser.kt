package dev.thomas_kiljanczyk.openpiano.core.midi

import android.annotation.SuppressLint
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.os.ParcelUuid

// The caller handles the SecurityException of a missing permission.
@SuppressLint("MissingPermission")
internal class BleMidiAdvertiser(private val onFailure: (errorCode: Int) -> Unit) {
    private var active: BluetoothLeAdvertiser? = null
    private var includeName = true

    private val callback = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) = onFailure(errorCode)
    }

    fun start(advertiser: BluetoothLeAdvertiser) {
        stop()
        active = advertiser
        advertiser.startAdvertising(
            AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setConnectable(true)
                .build(),
            AdvertiseData.Builder().addServiceUuid(ParcelUuid(MIDI_SERVICE_UUID)).build(),
            AdvertiseData.Builder().setIncludeDeviceName(includeName).build(),
            callback,
        )
    }

    /** False when the name was already left out, so the data cannot shrink further. */
    fun dropName(): Boolean = includeName.also { includeName = false }

    fun stop() {
        val advertiser = active ?: return
        active = null
        // Throws IllegalStateException once Bluetooth is off, which has stopped the advertisement anyway.
        val _ = runCatching { advertiser.stopAdvertising(callback) }
    }
}
