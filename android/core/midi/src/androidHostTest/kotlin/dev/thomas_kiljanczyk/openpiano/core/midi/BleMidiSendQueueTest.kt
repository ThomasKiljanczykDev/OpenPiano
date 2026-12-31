package dev.thomas_kiljanczyk.openpiano.core.midi

import dev.thomas_kiljanczyk.openpiano.core.model.MidiMessage
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val SMALLEST_PAYLOAD = 20

class BleMidiSendQueueTest {
    private val queue = BleMidiSendQueue(capacity = 4)

    private fun on(note: Int) = MidiMessage.pack(MidiMessage.NOTE_ON, 0, note, 100)

    private fun off(note: Int) = MidiMessage.pack(MidiMessage.NOTE_OFF, 0, note, 0)

    private fun notes(packet: ByteArray?) = packet!!.drop(1).chunked(4).map { it[2].toInt() }

    @Test
    fun `packet holds a header and a timestamp per message`() {
        queue.add(on(60), timeMs = 0x85)
        queue.add(off(60), timeMs = 0x86)

        assertArrayEquals(
            byteArrayOf(-127, -123, -112, 60, 100, -122, -128, 60, 0),
            queue.nextPacket(SMALLEST_PAYLOAD),
        )
    }

    @Test
    fun `packet fits the payload limit and the rest follows`() {
        val large = BleMidiSendQueue(capacity = 16)
        repeat(6) { large.add(on(60 + it), timeMs = 0) }

        assertEquals(listOf(60, 61, 62, 63), notes(large.nextPacket(SMALLEST_PAYLOAD)))
        large.commit()
        assertEquals(listOf(64, 65), notes(large.nextPacket(SMALLEST_PAYLOAD)))
    }

    @Test
    fun `messages stay queued until committed`() {
        queue.add(on(60), timeMs = 0)

        assertArrayEquals(queue.nextPacket(SMALLEST_PAYLOAD), queue.nextPacket(SMALLEST_PAYLOAD))
        queue.commit()
        assertNull(queue.nextPacket(SMALLEST_PAYLOAD))
    }

    @Test
    fun `a gap the timestamp cannot express starts a new packet`() {
        queue.add(on(60), timeMs = 100)
        queue.add(off(60), timeMs = 227)
        queue.add(on(61), timeMs = 355)

        assertEquals(listOf(60, 60), notes(queue.nextPacket(SMALLEST_PAYLOAD)))
        queue.commit()
        assertEquals(listOf(61), notes(queue.nextPacket(SMALLEST_PAYLOAD)))
    }

    @Test
    fun `a full queue drops note-ons and keeps note-offs once`() {
        repeat(4) { queue.add(on(60 + it), timeMs = 0) }
        queue.add(on(70), timeMs = 0)
        queue.add(off(60), timeMs = 0)
        queue.add(off(60), timeMs = 0)

        queue.nextPacket(SMALLEST_PAYLOAD)
        queue.commit()
        assertEquals(listOf(60), notes(queue.nextPacket(SMALLEST_PAYLOAD)))
    }
}
