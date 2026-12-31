package dev.thomas_kiljanczyk.openpiano.core.midi

import dev.thomas_kiljanczyk.openpiano.core.model.MidiMessage

private const val BYTES_PER_MESSAGE = 4
private const val HEADER_BYTES = 1
private const val TIMESTAMP_MARKER = 0x80
private const val TIMESTAMP_LOW_BITS = 7
private const val TIMESTAMP_LOW_MASK = 0x7F
private const val TIMESTAMP_HIGH_MASK = 0x3F

// A receiver infers at most one wrap of the low timestamp bits between two messages of a packet.
private const val TIMESTAMP_WRAP_MS = 128L

/**
 * Pending BLE MIDI messages, packed as the BLE MIDI packet format.
 * Messages stay queued until [commit], so a failed send repeats them. Not thread-safe.
 */
internal class BleMidiSendQueue(private val capacity: Int) {
    private class Pending(
        val message: Int,
        val timeMs: Long,
    )

    private val pending = ArrayDeque<Pending>()
    private var packed = 0

    val isEmpty: Boolean get() = pending.isEmpty()

    /** Over [capacity], note-ons are dropped. Everything else is kept, so no note can stick. */
    fun add(message: Int, timeMs: Long) {
        if (pending.size >= capacity) {
            if (MidiMessage.status(message) == MidiMessage.NOTE_ON) return
            if (isQueuedAfterPacket(message)) return
        }
        pending.addLast(Pending(message, timeMs))
    }

    private fun isQueuedAfterPacket(message: Int): Boolean =
        (packed until pending.size).any { pending[it].message == message }

    /** The oldest messages that fit in [maxBytes], or null when there is nothing to send. */
    fun nextPacket(maxBytes: Int): ByteArray? {
        packed = packableCount(maxBytes)
        return if (packed == 0) null else pack(packed)
    }

    private fun packableCount(maxBytes: Int): Int {
        var previous = pending.firstOrNull()?.timeMs ?: return 0
        val limit = minOf(pending.size, (maxBytes - HEADER_BYTES) / BYTES_PER_MESSAGE)
        var count = 0
        while (count < limit && pending[count].timeMs - previous in 0 until TIMESTAMP_WRAP_MS) {
            previous = pending[count].timeMs
            count++
        }
        return count
    }

    private fun pack(count: Int): ByteArray {
        val packet = ByteArray(HEADER_BYTES + count * BYTES_PER_MESSAGE)
        packet[0] = timestampByte((pending.first().timeMs shr TIMESTAMP_LOW_BITS).toInt() and TIMESTAMP_HIGH_MASK)
        var index = HEADER_BYTES
        for (i in 0 until count) {
            val entry = pending[i]
            val message = entry.message
            packet[index++] = timestampByte(entry.timeMs.toInt() and TIMESTAMP_LOW_MASK)
            packet[index++] = (MidiMessage.status(message) or MidiMessage.channel(message)).toByte()
            packet[index++] = MidiMessage.data1(message).toByte()
            packet[index++] = MidiMessage.data2(message).toByte()
        }
        return packet
    }

    private fun timestampByte(bits: Int): Byte = (TIMESTAMP_MARKER or bits).toByte()

    /** Removes the messages of the last [nextPacket]. */
    fun commit() {
        repeat(packed) { pending.removeFirst() }
        packed = 0
    }

    fun clear() {
        pending.clear()
        packed = 0
    }
}
