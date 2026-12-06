package com.mohamadrezalak.pianomusic

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteInputHubTest {

    /** ساعت ساختگی تا زمان‌ها قطعی و قابل تست باشند. */
    private fun hubWithClock(): Pair<NoteInputHub, () -> Unit> {
        var now = 1_000_000_000L
        val hub = NoteInputHub(clock = { now })
        return hub to { now += 1_000_000L }
    }

    @Test
    fun `piano and screen notes are tracked separately`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.PIANO, 60, 100)
        hub.noteOn(NoteSource.SCREEN, 64, 90)

        val state = hub.state.value
        assertEquals(setOf(60), state.pianoNotes.keys)
        assertEquals(setOf(64), state.screenNotes.keys)
        assertEquals(setOf(60, 64), state.activeNotes)
    }

    @Test
    fun `mic notes are their own source`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.MIC, 69, 80)
        assertEquals(setOf(69), hub.state.value.micNotes.keys)
        assertEquals(setOf(69), hub.state.value.activeNotes)
        // نت میکروفون نباید شمارندهٔ نت‌های پیانو را بالا ببرد.
        assertEquals(0, hub.state.value.pianoNoteCount)
    }

    @Test
    fun `releasing piano notes does not release screen notes`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.PIANO, 60, 100)
        hub.noteOn(NoteSource.SCREEN, 64, 90)
        hub.releaseAll(NoteSource.PIANO)

        assertTrue(hub.state.value.pianoNotes.isEmpty())
        assertEquals(setOf(64), hub.state.value.screenNotes.keys)
    }

    @Test
    fun `piano note count only counts piano notes`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.PIANO, 60, 100)
        hub.noteOn(NoteSource.PIANO, 62, 100)
        hub.noteOn(NoteSource.SCREEN, 64, 100)
        assertEquals(2, hub.state.value.pianoNoteCount)
    }

    @Test
    fun `out of range notes are ignored`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.PIANO, 128, 100)
        hub.noteOn(NoteSource.PIANO, -1, 100)
        assertTrue(hub.state.value.pianoNotes.isEmpty())
    }

    @Test
    fun `velocity is clamped into valid midi range`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.PIANO, 60, 0)
        assertEquals(1, hub.state.value.pianoNotes[60]!!)
        hub.noteOn(NoteSource.PIANO, 61, 200)
        assertEquals(127, hub.state.value.pianoNotes[61]!!)
    }

    @Test
    fun `event timestamp comes from the injected clock`() {
        val (hub, advance) = hubWithClock()
        hub.noteOn(NoteSource.PIANO, 60, 100)
        val first = hub.state.value.lastNoteOn!!
        assertEquals(1_000_000_000L, first.timestampNs)
        assertEquals(1000L, first.timestampMs)

        advance()
        hub.noteOn(NoteSource.PIANO, 62, 100)
        assertEquals(1_001_000_000L, hub.state.value.lastNoteOn!!.timestampNs)
    }

    @Test
    fun `explicit timestamp is respected`() {
        // در لایهٔ MIDI، زمان دستگاه (اگر صفر نبود) همین‌جا می‌نشیند.
        val hub = NoteInputHub(clock = { 0L })
        hub.noteOn(NoteSource.PIANO, 60, 100, timestampNs = 42_000_000L)
        assertEquals(42_000_000L, hub.state.value.lastNoteOn!!.timestampNs)
    }

    @Test
    fun `sustain state is tracked and emitted once per change`() = runTest {
        val hub = NoteInputHub()
        val seen = mutableListOf<ControlEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            hub.controlEvents.toList(seen)
        }

        hub.setSustain(true)
        hub.setSustain(true) // تکراری؛ نباید رویداد جدید بفرستد
        hub.setSustain(false)
        job.cancel()

        assertEquals(2, seen.size)
        assertTrue((seen[0] as ControlEvent.Sustain).on)
        assertFalse((seen[1] as ControlEvent.Sustain).on)
    }

    @Test
    fun `all notes off clears piano notes and sustain`() {
        val hub = NoteInputHub()
        hub.noteOn(NoteSource.PIANO, 60, 100)
        hub.setSustain(true)
        hub.allNotesOff()

        val state = hub.state.value
        assertTrue(state.pianoNotes.isEmpty())
        assertFalse(state.sustainOn)
    }

    @Test
    fun `note events are emitted in order`() = runTest {
        val hub = NoteInputHub()
        val seen = mutableListOf<NoteEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            hub.events.toList(seen)
        }

        hub.noteOn(NoteSource.PIANO, 60, 100)
        hub.noteOff(NoteSource.PIANO, 60)
        job.cancel()

        assertEquals(2, seen.size)
        assertTrue(seen[0].isOn)
        assertFalse(seen[1].isOn)
    }

    @Test
    fun `note off does not fabricate a last note`() {
        val hub = NoteInputHub()
        hub.noteOff(NoteSource.PIANO, 60)
        assertNull(hub.state.value.lastNoteOn)
    }
}
