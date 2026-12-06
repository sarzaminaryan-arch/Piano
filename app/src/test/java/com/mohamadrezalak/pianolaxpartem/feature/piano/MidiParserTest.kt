package com.mohamadrezalak.pianolaxpartem.feature.piano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست‌های واحد برای [MidiParser]. این‌ها بدون گوشی هم اجرا می‌شوند (`./gradlew test`).
 * اگر این تست‌ها سبز باشند، خواندن داده‌ای که Yamaha P-145 می‌فرستد قابل‌اعتماد است.
 */
class MidiParserTest {

    private fun parse(vararg bytes: Int): List<MidiMessage> {
        val out = mutableListOf<MidiMessage>()
        val parser = MidiParser { out += it }
        parser.feed(ByteArray(bytes.size) { bytes[it].toByte() })
        return out
    }

    private fun feed(parser: MidiParser, vararg bytes: Int) {
        parser.feed(ByteArray(bytes.size) { bytes[it].toByte() })
    }

    @Test
    fun `note on and note off are decoded`() {
        val messages = parse(0x90, 60, 100, 0x80, 60, 64)
        assertEquals(
            listOf(
                MidiMessage.NoteOn(channel = 0, note = 60, velocity = 100),
                MidiMessage.NoteOff(channel = 0, note = 60),
            ),
            messages,
        )
    }

    @Test
    fun `note on with zero velocity is treated as note off`() {
        val messages = parse(0x90, 62, 0)
        assertEquals(listOf(MidiMessage.NoteOff(channel = 0, note = 62)), messages)
    }

    @Test
    fun `running status keeps working across messages`() {
        // یک بایت وضعیت، بعد سه نت پشت سر هم.
        val messages = parse(0x90, 60, 90, 64, 90, 67, 90)
        assertEquals(
            listOf(
                MidiMessage.NoteOn(0, 60, 90),
                MidiMessage.NoteOn(0, 64, 90),
                MidiMessage.NoteOn(0, 67, 90),
            ),
            messages,
        )
    }

    @Test
    fun `active sensing between messages does not break anything`() {
        // 0xFE همان Active Sensing است که یاماها مرتب می‌فرستد.
        val messages = parse(0x90, 60, 90, 0xFE, 0xFE, 64, 90, 0xFE)
        assertEquals(
            listOf(MidiMessage.NoteOn(0, 60, 90), MidiMessage.NoteOn(0, 64, 90)),
            messages,
        )
    }

    @Test
    fun `real time clock does not break running status`() {
        val messages = parse(0x90, 60, 90, 0xF8, 64, 90)
        assertEquals(
            listOf(MidiMessage.NoteOn(0, 60, 90), MidiMessage.NoteOn(0, 64, 90)),
            messages,
        )
    }

    @Test
    fun `sysex is skipped and does not leak into notes`() {
        // F0 7E 7F 09 01 F7 (GM reset) و بعد یک نت واقعی.
        val messages = parse(0xF0, 0x7E, 0x7F, 0x09, 0x01, 0xF7, 0x90, 72, 80)
        assertEquals(listOf(MidiMessage.NoteOn(0, 72, 80)), messages)
    }

    @Test
    fun `sustain pedal is reported as control change`() {
        val messages = parse(0xB0, 64, 127, 0xB0, 64, 0)
        assertEquals(
            listOf(
                MidiMessage.ControlChange(0, MidiMessage.CC_SUSTAIN, 127),
                MidiMessage.ControlChange(0, MidiMessage.CC_SUSTAIN, 0),
            ),
            messages,
        )
    }

    @Test
    fun `all notes off controller is recognised`() {
        val messages = parse(0xB0, 123, 0, 0xB0, 120, 0)
        assertEquals(
            listOf(MidiMessage.AllNotesOff(0), MidiMessage.AllNotesOff(0)),
            messages,
        )
    }

    @Test
    fun `pitch bend is combined from two data bytes`() {
        // 0xE0 با LSB=0 و MSB=64 ⇒ 8192 (وسط).
        val messages = parse(0xE0, 0, 64)
        assertEquals(listOf(MidiMessage.PitchBend(0, MidiMessage.PITCH_BEND_CENTER)), messages)
    }

    @Test
    fun `program change has a single data byte`() {
        // اگر طول پیام اشتباه خوانده شود، بایت بعدی اشتباهی دادهٔ ProgramChange حساب می‌شود.
        val messages = parse(0xC0, 5, 0x90, 60, 90)
        assertEquals(
            listOf(MidiMessage.ProgramChange(0, 5), MidiMessage.NoteOn(0, 60, 90)),
            messages,
        )
    }

    @Test
    fun `channel is taken from the status byte`() {
        val messages = parse(0x93, 60, 100, 0x83, 60, 0)
        assertEquals(
            listOf(MidiMessage.NoteOn(3, 60, 100), MidiMessage.NoteOff(3, 60)),
            messages,
        )
    }

    @Test
    fun `a message split across two packets is completed`() {
        // بسته‌های USB ممکن است وسط پیام تمام شوند.
        val out = mutableListOf<MidiMessage>()
        val parser = MidiParser { out += it }
        feed(parser, 0x90, 60)
        assertTrue(out.isEmpty())
        feed(parser, 100)
        assertEquals(listOf(MidiMessage.NoteOn(0, 60, 100)), out)
    }

    @Test
    fun `reset clears a half received message`() {
        val out = mutableListOf<MidiMessage>()
        val parser = MidiParser { out += it }
        feed(parser, 0x90, 60)
        parser.reset()
        feed(parser, 100)
        assertTrue(out.isEmpty())
    }

    @Test
    fun `data bytes before any status byte are ignored`() {
        val messages = parse(60, 100, 0x90, 61, 90)
        assertEquals(listOf(MidiMessage.NoteOn(0, 61, 90)), messages)
    }

    @Test
    fun `note numbers out of range are still passed to the parser`() {
        // اعتبارسنجی دامنه در NoteInputHub است، نه اینجا.
        val messages = parse(0x90, 127, 1)
        assertFalse(messages.isEmpty())
        assertEquals(127, (messages.first() as MidiMessage.NoteOn).note)
    }
}
