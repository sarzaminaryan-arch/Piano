package com.mohamadrezalak.pianolaxpartem.feature.piano

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteInputHubTest {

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
}
