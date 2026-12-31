package dev.thomas_kiljanczyk.openpiano.core.midi

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import java.util.UUID

internal val MIDI_SERVICE_UUID: UUID = UUID.fromString("03b80e5a-ede8-4b33-a751-6ce34ec4c700")
private val MIDI_CHARACTERISTIC_UUID = UUID.fromString("7772e5db-3868-4112-a1a9-f2669d106bf3")
internal val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

// Encrypted permissions make the host pair before it can subscribe.
internal fun midiCharacteristic() = BluetoothGattCharacteristic(
    MIDI_CHARACTERISTIC_UUID,
    BluetoothGattCharacteristic.PROPERTY_READ or
        BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE or
        BluetoothGattCharacteristic.PROPERTY_NOTIFY,
    BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED or
        BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED,
).apply {
    addDescriptor(
        BluetoothGattDescriptor(
            CCCD_UUID,
            BluetoothGattDescriptor.PERMISSION_READ_ENCRYPTED or
                BluetoothGattDescriptor.PERMISSION_WRITE_ENCRYPTED,
        ),
    )
}

internal fun midiService(characteristic: BluetoothGattCharacteristic) =
    BluetoothGattService(MIDI_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        .apply { addCharacteristic(characteristic) }

internal interface BleMidiServerListener {
    fun onServiceAdded()

    fun onConnection(device: BluetoothDevice, connected: Boolean)

    fun onMtu(device: BluetoothDevice, mtu: Int)

    fun onSubscriptionRead(device: BluetoothDevice, requestId: Int)

    /** [value] is null for a request that is not supported. */
    fun onWrite(device: BluetoothDevice, requestId: Int?, descriptor: UUID?, value: ByteArray?)

    fun onRead(device: BluetoothDevice, requestId: Int)

    fun onSent(device: BluetoothDevice, success: Boolean)
}

/** Forwards binder-thread callbacks to [listener] through [dispatch]. */
internal class BleMidiServerCallback(
    private val listener: BleMidiServerListener,
    private val dispatch: (() -> Unit) -> Unit,
) : BluetoothGattServerCallback() {
    override fun onServiceAdded(status: Int, service: BluetoothGattService) =
        dispatch { listener.onServiceAdded() }

    override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) =
        dispatch { listener.onConnection(device, newState == android.bluetooth.BluetoothProfile.STATE_CONNECTED) }

    override fun onMtuChanged(device: BluetoothDevice, mtu: Int) =
        dispatch { listener.onMtu(device, mtu) }

    override fun onNotificationSent(device: BluetoothDevice, status: Int) =
        dispatch { listener.onSent(device, status == android.bluetooth.BluetoothGatt.GATT_SUCCESS) }

    override fun onDescriptorReadRequest(
        device: BluetoothDevice,
        requestId: Int,
        offset: Int,
        descriptor: BluetoothGattDescriptor,
    ) = dispatch { listener.onSubscriptionRead(device, requestId) }

    override fun onCharacteristicReadRequest(
        device: BluetoothDevice,
        requestId: Int,
        offset: Int,
        characteristic: BluetoothGattCharacteristic,
    ) = dispatch { listener.onRead(device, requestId) }

    override fun onDescriptorWriteRequest(
        device: BluetoothDevice,
        requestId: Int,
        descriptor: BluetoothGattDescriptor,
        preparedWrite: Boolean,
        responseNeeded: Boolean,
        offset: Int,
        value: ByteArray,
    ) {
        val supported = !preparedWrite && offset == 0
        dispatch {
            listener.onWrite(
                device,
                requestId.takeIf { responseNeeded },
                descriptor.uuid,
                value.takeIf { supported },
            )
        }
    }

    override fun onCharacteristicWriteRequest(
        device: BluetoothDevice,
        requestId: Int,
        characteristic: BluetoothGattCharacteristic,
        preparedWrite: Boolean,
        responseNeeded: Boolean,
        offset: Int,
        value: ByteArray,
    ) {
        val supported = !preparedWrite && offset == 0
        dispatch {
            listener.onWrite(device, requestId.takeIf { responseNeeded }, null, value.takeIf { supported })
        }
    }

    override fun onExecuteWrite(device: BluetoothDevice, requestId: Int, execute: Boolean) =
        dispatch { listener.onWrite(device, requestId, null, null) }
}
