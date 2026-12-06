package com.mohamadrezalak.pianolaxpartem.feature.piano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PianoDeviceSelectorTest {

    private fun usb(
        id: Int,
        name: String?,
        manufacturer: String? = null,
        outputPorts: Int = 1,
    ) = MidiDeviceCandidate(id, name, manufacturer, type = 0, outputPortCount = outputPorts)

    private fun bluetooth(id: Int, name: String?, outputPorts: Int = 1) =
        MidiDeviceCandidate(id, name, null, type = 1, outputPortCount = outputPorts)

    @Test
    fun `no devices gives null`() {
        assertNull(PianoDeviceSelector.pickBest(emptyList()))
    }

    @Test
    fun `virtual devices are rejected`() {
        val virtual = MidiDeviceCandidate(1, "FluidSynth", null, type = 2, outputPortCount = 1)
        assertNull(PianoDeviceSelector.pickBest(listOf(virtual)))
        assertTrue(!PianoDeviceSelector.isUsable(virtual))
    }

    @Test
    fun `device without output port is rejected`() {
        // دستگاه فقط ورودی دارد (مثلاً پدال یا کنترلر) و نمی‌تواند نت بفرستد.
        val noOutput = usb(1, "Some Controller", outputPorts = 0)
        assertNull(PianoDeviceSelector.pickBest(listOf(noOutput)))
    }

    @Test
    fun `yamaha p-145 is preferred over an audio interface`() {
        val interface_ = usb(1, "USB Audio CODEC", "Generic", outputPorts = 3)
        val piano = usb(2, "Digital Piano", "Yamaha")
        val best = PianoDeviceSelector.pickBest(listOf(interface_, piano))
        assertEquals(2, best?.id)
    }

    @Test
    fun `explicit p-145 name wins`() {
        val other = usb(1, "Some Synth")
        val p145 = usb(2, "YAMAHA P-145")
        assertEquals(2, PianoDeviceSelector.pickBest(listOf(other, p145))?.id)
    }

    @Test
    fun `usb is preferred over bluetooth for the same piano`() {
        val bt = bluetooth(1, "Yamaha P-145")
        val usb = usb(2, "Yamaha P-145")
        assertEquals(2, PianoDeviceSelector.pickBest(listOf(bt, usb))?.id)
    }

    @Test
    fun `single output port is preferred over multi port interface`() {
        val multi = usb(1, "Studio Interface", outputPorts = 4)
        val simple = usb(2, "Generic Keyboard")
        assertEquals(2, PianoDeviceSelector.pickBest(listOf(multi, simple))?.id)
    }

    @Test
    fun `selection is stable for equal scores`() {
        val a = usb(10, "Same Keyboard")
        val b = usb(20, "Same Keyboard")
        assertEquals(10, PianoDeviceSelector.pickBest(listOf(a, b))?.id)
    }

    @Test
    fun `blank name still produces a display name`() {
        val device = usb(7, "   ")
        assertEquals("MIDI device #7", device.displayName)
    }
}
