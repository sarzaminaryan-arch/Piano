package com.mohamadrezalak.pianomidi

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست بایت‌به‌بایت فرستادن MIDI.
 * این‌ها همان چیزی هستند که روی کابل USB به P-145 می‌رود، پس دقیق بودنشان اهمیت دارد.
 */
class MidiOutTest {

    private fun hex(bytes: ByteArray): String =
        bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }

    @Test
    fun `note on on channel 0`() {
        assertArrayEquals(
            byteArrayOf(0x90.toByte(), 60, 100),
            MidiOut.noteOn(note = 60, velocity = 100),
        )
    }

    @Test
    fun `note off uses 0x80 and not note-on-with-zero-velocity`() {
        val bytes = MidiOut.noteOff(note = 60)
        assertEquals(0x80.toByte(), bytes[0])
        assertEquals(60.toByte(), bytes[1])
        // سرعت رها کردن ۶۴ است (رسم رایج)، ولی مهم‌تر بایت وضعیت است.
        assertEquals(0x40.toByte(), bytes[2])
    }

    @Test
    fun `channel is encoded in the low nibble`() {
        assertEquals(0x93.toByte(), MidiOut.noteOn(60, 100, channel = 3)[0])
        assertEquals(0x8F.toByte(), MidiOut.noteOff(60, channel = 15)[0])
        assertEquals(0xB5.toByte(), MidiOut.sustain(true, channel = 5)[0])
        assertEquals(0xC2.toByte(), MidiOut.programChange(7, channel = 2)[0])
    }

    @Test
    fun `sustain on and off are 127 and 0`() {
        assertArrayEquals(
            byteArrayOf(0xB0.toByte(), 64, 0x7F),
            MidiOut.sustain(true),
        )
        assertArrayEquals(
            byteArrayOf(0xB0.toByte(), 64, 0x00),
            MidiOut.sustain(false),
        )
    }

    @Test
    fun `all notes off uses CC123`() {
        assertArrayEquals(byteArrayOf(0xB0.toByte(), 123, 0), MidiOut.allNotesOff())
    }

    @Test
    fun `all sound off uses CC120`() {
        assertArrayEquals(byteArrayOf(0xB0.toByte(), 120, 0), MidiOut.allSoundOff())
    }

    @Test
    fun `panic sends notes off, sound off and pedal up in that order`() {
        val messages = MidiOut.panic()
        assertEquals(3, messages.size)
        assertEquals(123, messages[0][1].toInt())
        assertEquals(120, messages[1][1].toInt())
        assertEquals(64, messages[2][1].toInt())
        assertEquals(0, messages[2][2].toInt())
    }

    @Test
    fun `program change has two bytes`() {
        assertArrayEquals(byteArrayOf(0xC0.toByte(), 5), MidiOut.programChange(5))
    }

    @Test
    fun `piano range boundaries are accepted`() {
        assertTrue(MidiOut.isPlayableNote(21))
        assertTrue(MidiOut.isPlayableNote(108))
        assertArrayEquals(byteArrayOf(0x90.toByte(), 21, 1), MidiOut.noteOn(21, 1))
        assertArrayEquals(byteArrayOf(0x90.toByte(), 108, 127), MidiOut.noteOn(108, 127))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `note below piano range is rejected`() {
        MidiOut.noteOn(20, 100)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `note above piano range is rejected`() {
        MidiOut.noteOn(109, 100)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `velocity zero is rejected for note on`() {
        // اگر بخواهیم نت را خاموش کنیم، باید noteOff بفرستیم، نه noteOn با صفر.
        MidiOut.noteOn(60, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `velocity above 127 is rejected`() {
        MidiOut.noteOn(60, 128)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `channel above 15 is rejected`() {
        MidiOut.noteOn(60, 100, channel = 16)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative channel is rejected`() {
        MidiOut.noteOff(60, channel = -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `program above 127 is rejected`() {
        MidiOut.programChange(128)
    }

    @Test
    fun `all bytes are within midi 7-bit data range`() {
        // بایت داده نباید بیت ۷ داشته باشد، وگرنه دستگاه آن را «وضعیت» می‌خواند.
        val messages = listOf(
            MidiOut.noteOn(60, 127),
            MidiOut.noteOff(60),
            MidiOut.sustain(true),
            MidiOut.programChange(127),
        )
        for (message in messages) {
            for (index in 1 until message.size) {
                assertFalse(
                    "data byte 0x${hex(byteArrayOf(message[index]))} has the high bit set",
                    message[index].toInt() and 0x80 != 0,
                )
            }
        }
    }

    @Test
    fun `messages match the hex seen in midi tools`() {
        assertEquals("90 3C 64", hex(MidiOut.noteOn(60, 100)))
        assertEquals("80 3C 40", hex(MidiOut.noteOff(60)))
        assertEquals("B0 40 7F", hex(MidiOut.sustain(true)))
        assertEquals("B0 7B 00", hex(MidiOut.allNotesOff()))
    }
}
