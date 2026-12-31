package dev.thomas_kiljanczyk.openpiano.core.midi

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.AdvertiseCallback
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Message
import android.os.Process
import androidx.annotation.DeprecatedSinceApi
import dev.thomas_kiljanczyk.openpiano.core.common.logWarning
import dev.thomas_kiljanczyk.openpiano.core.model.MidiMessage
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

private const val TAG = "BleMidi"
private const val OUTPUT_CHANNEL = 0
private const val CONTROL_CHANGE = 0xB0
private const val CC_ALL_SOUND_OFF = 120
private const val CC_ALL_NOTES_OFF = 123

private const val DEFAULT_MTU = 23
private const val ATT_HEADER_BYTES = 3
private const val MAX_ATTRIBUTE_BYTES = 512
private const val QUEUE_CAPACITY = 256

private const val SEND_TIMEOUT_MS = 1_000L
private const val FIRST_RETRY_MS = 5L
private const val MAX_RETRY_MS = 500L

// Time for the final all-notes-off to leave before the server closes.
private const val CLOSE_DELAY_MS = 150L

private const val WHAT_MESSAGE = 1
private const val WHAT_RETRY = 2
private const val WHAT_TIMEOUT = 3
private const val WHAT_CLOSE = 4

/**
 * BLE MIDI peripheral with a single host. All state is confined to [handler].
 * [MidiOutputPort] calls are safe from any thread.
 */
// Every Bluetooth call runs under [guarded], which turns a missing permission into a state.
@SuppressLint("MissingPermission")
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = dev.zacsweers.metro.binding<BluetoothMidiController>())
@Inject
class BleMidiOutputPort(private val context: Context) :
    MidiOutputPort,
    BluetoothMidiController {

    private val handler by lazy {
        val thread = HandlerThread(TAG, Process.THREAD_PRIORITY_URGENT_AUDIO).apply { start() }
        Handler(thread.looper, ::handle)
    }
    private val bluetoothManager get() = context.getSystemService(BluetoothManager::class.java)
    private val subscribers by lazy { BleMidiSubscribers(context) }

    private val mutableState = MutableStateFlow(BluetoothMidiState.OFF)
    override val state: StateFlow<BluetoothMidiState> = mutableState.asStateFlow()

    private val mutableIsConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = mutableIsConnected.asStateFlow()

    private var running = false
    private var foreground = false
    private var receiverRegistered = false
    private var server: BluetoothGattServer? = null
    private var serviceReady = false
    private var host: BluetoothDevice? = null
    private var priorityClient: BluetoothGatt? = null
    private val mtus = mutableMapOf<String, Int>()
    private val characteristic = midiCharacteristic()
    private val queue = BleMidiSendQueue(QUEUE_CAPACITY)
    private var inFlight = false
    private var retryDelay = FIRST_RETRY_MS

    private val advertiser = BleMidiAdvertiser { errorCode -> post { onAdvertiseFailure(errorCode) } }

    private val adapterReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val adapterState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            post {
                if (!running) return@post
                if (adapterState == BluetoothAdapter.STATE_ON) {
                    open()
                } else if (adapterState == BluetoothAdapter.STATE_TURNING_OFF) {
                    close()
                    publish(BluetoothMidiState.BLUETOOTH_OFF)
                }
            }
        }
    }

    override fun start() = post {
        handler.removeMessages(WHAT_CLOSE)
        running = true
        if (!receiverRegistered) {
            context.registerReceiver(adapterReceiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
            receiverRegistered = true
        }
        if (server == null) open() else publishLinkState()
    }

    override fun stop() = post {
        running = false
        if (receiverRegistered) {
            context.unregisterReceiver(adapterReceiver)
            receiverRegistered = false
        }
        advertiser.stop()
        publish(BluetoothMidiState.OFF)
        allNotesOffNow()
        handler.sendEmptyMessageDelayed(WHAT_CLOSE, CLOSE_DELAY_MS)
    }

    override fun setForeground(foreground: Boolean) = post {
        this.foreground = foreground
        updateAdvertising()
        requestPriority()
    }

    override fun noteOn(note: Int, velocity: Int) = send(MidiMessage.NOTE_ON, note, velocity)

    override fun noteOff(note: Int) = send(MidiMessage.NOTE_OFF, note, 0)

    override fun allNotesOff() {
        send(CONTROL_CHANGE, CC_ALL_NOTES_OFF, 0)
        send(CONTROL_CHANGE, CC_ALL_SOUND_OFF, 0)
    }

    private fun send(status: Int, data1: Int, data2: Int) {
        if (!mutableIsConnected.value) return
        val message = MidiMessage.pack(status, OUTPUT_CHANNEL, data1, data2)
        handler.sendMessage(handler.obtainMessage(WHAT_MESSAGE, message, 0))
    }

    private fun allNotesOffNow() {
        if (host == null) return
        for (controller in intArrayOf(CC_ALL_NOTES_OFF, CC_ALL_SOUND_OFF)) {
            queue.add(MidiMessage.pack(CONTROL_CHANGE, OUTPUT_CHANNEL, controller, 0), now())
        }
        drain()
    }

    private fun now() = android.os.SystemClock.uptimeMillis()

    private fun post(block: () -> Unit) {
        val _ = handler.post { guarded(block) }
    }

    private fun handle(message: Message): Boolean {
        guarded {
            when (message.what) {
                WHAT_MESSAGE -> {
                    queue.add(message.arg1, message.getWhen())
                    drain()
                }

                WHAT_RETRY -> drain()

                WHAT_TIMEOUT -> {
                    inFlight = false
                    drain()
                }

                WHAT_CLOSE -> close()
            }
        }
        return true
    }

    private fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (e: SecurityException) {
            logWarning(TAG, "Bluetooth permission missing", e)
            // Closing needs the same permission, so the handles are only forgotten.
            forget()
            publish(BluetoothMidiState.PERMISSION_REQUIRED)
        }
    }

    private fun open() {
        close()
        val adapter = bluetoothManager?.adapter
        if (adapter == null) {
            publish(BluetoothMidiState.UNSUPPORTED)
            return
        }
        if (!adapter.isEnabled) {
            publish(BluetoothMidiState.BLUETOOTH_OFF)
            return
        }
        val gatt = bluetoothManager?.openGattServer(context, BleMidiServerCallback(listener, ::post))
        server = gatt
        if (gatt?.addService(midiService(characteristic)) == true) {
            publish(BluetoothMidiState.WAITING)
        } else {
            publish(BluetoothMidiState.FAILED)
        }
    }

    private fun close() {
        advertiser.stop()
        priorityClient?.close()
        host?.let { server?.cancelConnection(it) }
        server?.close()
        forget()
    }

    private fun forget() {
        server = null
        serviceReady = false
        priorityClient = null
        host = null
        mtus.clear()
        resetQueue()
        mutableIsConnected.value = false
    }

    private fun resetQueue() {
        handler.removeMessages(WHAT_RETRY)
        handler.removeMessages(WHAT_TIMEOUT)
        queue.clear()
        inFlight = false
        retryDelay = FIRST_RETRY_MS
    }

    private fun publish(state: BluetoothMidiState) {
        mutableState.value = state
    }

    private fun publishLinkState() {
        publish(if (host == null) BluetoothMidiState.WAITING else BluetoothMidiState.CONNECTED)
        updateAdvertising()
    }

    private fun updateAdvertising() {
        advertiser.stop()
        val wanted = running && foreground && serviceReady
        if (!wanted || host != null) return
        val leAdvertiser = bluetoothManager?.adapter?.bluetoothLeAdvertiser
        if (leAdvertiser == null) {
            publish(BluetoothMidiState.UNSUPPORTED)
        } else {
            advertiser.start(leAdvertiser)
        }
    }

    private fun onAdvertiseFailure(errorCode: Int) {
        when {
            errorCode == AdvertiseCallback.ADVERTISE_FAILED_DATA_TOO_LARGE && advertiser.dropName() ->
                updateAdvertising()

            errorCode == AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED ->
                publish(BluetoothMidiState.UNSUPPORTED)

            else -> publish(BluetoothMidiState.FAILED)
        }
    }

    private fun attachHost(device: BluetoothDevice) {
        if (host != null) return
        host = device
        resetQueue()
        mutableIsConnected.value = true
        publishLinkState()
        connectPriorityClient(device)
    }

    private fun detachHost() {
        priorityClient?.close()
        priorityClient = null
        host = null
        resetQueue()
        mutableIsConnected.value = false
        if (running) publishLinkState()
    }

    // Connection priority can only be requested through a client handle on the same link.
    // connectGatt with an executor needs API 37.
    @Suppress("DEPRECATION")
    private fun connectPriorityClient(device: BluetoothDevice) {
        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) post(::requestPriority)
            }
        }
        priorityClient = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
    }

    private fun requestPriority() {
        val priority = if (foreground) {
            BluetoothGatt.CONNECTION_PRIORITY_HIGH
        } else {
            BluetoothGatt.CONNECTION_PRIORITY_BALANCED
        }
        val _ = priorityClient?.requestConnectionPriority(priority)
    }

    private fun drain() {
        val device = host
        if (device == null || inFlight) return
        val mtu = mtus[device.address] ?: DEFAULT_MTU
        val packet = queue.nextPacket(minOf(mtu - ATT_HEADER_BYTES, MAX_ATTRIBUTE_BYTES)) ?: return
        handler.removeMessages(WHAT_RETRY)
        if (notify(device, packet)) {
            inFlight = true
            handler.sendEmptyMessageDelayed(WHAT_TIMEOUT, SEND_TIMEOUT_MS)
        } else {
            retryLater()
        }
    }

    private fun retryLater() {
        handler.removeMessages(WHAT_RETRY)
        handler.sendEmptyMessageDelayed(WHAT_RETRY, retryDelay)
        retryDelay = minOf(retryDelay * 2, MAX_RETRY_MS)
    }

    private fun notify(device: BluetoothDevice, value: ByteArray): Boolean {
        val gatt = server ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.notifyCharacteristicChanged(device, characteristic, false, value) ==
                BluetoothStatusCodes.SUCCESS
        } else {
            notifyLegacy(gatt, device, value)
        }
    }

    @Suppress("DEPRECATION")
    @DeprecatedSinceApi(api = Build.VERSION_CODES.TIRAMISU)
    private fun notifyLegacy(gatt: BluetoothGattServer, device: BluetoothDevice, value: ByteArray): Boolean {
        characteristic.value = value
        return gatt.notifyCharacteristicChanged(device, characteristic, false)
    }

    private fun respond(device: BluetoothDevice, requestId: Int, status: Int, value: ByteArray? = null) {
        val _ = server?.sendResponse(device, requestId, status, 0, value)
    }

    private val listener = object : BleMidiServerListener {
        override fun onServiceAdded() {
            serviceReady = true
            updateAdvertising()
        }

        override fun onConnection(device: BluetoothDevice, connected: Boolean) {
            if (!connected) {
                mtus -= device.address
                if (device == host) detachHost() else updateAdvertising()
                return
            }
            // A bonded host keeps its subscription across reconnects and may not write it again.
            if (device.bondState == BluetoothDevice.BOND_BONDED && device.address in subscribers) {
                attachHost(device)
            }
        }

        override fun onMtu(device: BluetoothDevice, mtu: Int) {
            mtus[device.address] = mtu
        }

        override fun onSubscriptionRead(device: BluetoothDevice, requestId: Int) {
            val value = if (device == host) {
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            } else {
                BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
            }
            respond(device, requestId, BluetoothGatt.GATT_SUCCESS, value)
        }

        override fun onRead(device: BluetoothDevice, requestId: Int) {
            respond(device, requestId, BluetoothGatt.GATT_SUCCESS, ByteArray(0))
        }

        override fun onWrite(device: BluetoothDevice, requestId: Int?, descriptor: UUID?, value: ByteArray?) {
            val status = when {
                value == null -> BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
                descriptor == CCCD_UUID -> writeSubscription(device, value)
                else -> BluetoothGatt.GATT_SUCCESS
            }
            if (requestId != null) respond(device, requestId, status)
        }

        private fun writeSubscription(device: BluetoothDevice, value: ByteArray): Int {
            val enable = value.contentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            val disable = value.contentEquals(BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE)
            // A second host is refused, so it cannot take over or end the session of the first.
            val refused = enable && host != null && device != host
            if ((!enable && !disable) || refused) return BluetoothGatt.GATT_WRITE_NOT_PERMITTED
            subscribers.set(device.address, enable)
            if (enable) {
                attachHost(device)
            } else if (device == host) {
                detachHost()
            }
            return BluetoothGatt.GATT_SUCCESS
        }

        override fun onSent(device: BluetoothDevice, success: Boolean) {
            if (device != host || !inFlight) return
            handler.removeMessages(WHAT_TIMEOUT)
            inFlight = false
            if (success) {
                queue.commit()
                retryDelay = FIRST_RETRY_MS
                drain()
            } else {
                retryLater()
            }
        }
    }
}
