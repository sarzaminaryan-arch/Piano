package com.mohamadrezalak.pianomusic

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NoteInputState(
    /** نت‌هایی که الان روی پیانو نگه داشته شده‌اند (شمارهٔ نت به شدت ضربه). */
    val pianoNotes: Map<Int, Int> = emptyMap(),
    /** نت‌هایی که الان روی کیبورد صفحه نگه داشته شده‌اند. */
    val screenNotes: Map<Int, Int> = emptyMap(),
    /** نت‌هایی که الان از میکروفون تشخیص داده شده‌اند. */
    val micNotes: Map<Int, Int> = emptyMap(),
    /** آخرین نتی که زده شد (حتی بعد از رها شدن). */
    val lastNoteOn: NoteEvent? = null,
    /** تعداد کل نت‌هایی که از پیانو دریافت شده است. */
    val pianoNoteCount: Int = 0,
    /** آیا پدال نگه‌دارنده پایین است. */
    val sustainOn: Boolean = false,
) {
    val activeNotes: Set<Int> get() = pianoNotes.keys + screenNotes.keys + micNotes.keys
}

/**
 * مرکز عبور همهٔ نت‌ها، چه از پیانو، کیبورد روی صفحه یا میکروفون.
 * بخش‌های بعدی (یادگیری، آهنگ‌آموز، مربی، ضبط) فقط به [events]، [controlEvents] یا [state]
 * گوش می‌دهند و لازم نیست چیزی دربارهٔ MIDI یا صدا بدانند. روی هر نخی قابل استفاده است.
 *
 * @param clock منبع زمان بر حسب نانوثانیه (پیش‌فرض `System.nanoTime`).
 */
class NoteInputHub(
    private val clock: () -> Long = System::nanoTime,
) {
    private val _state = MutableStateFlow(NoteInputState())
    val state: StateFlow<NoteInputState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<NoteEvent>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<NoteEvent> = _events.asSharedFlow()

    private val _controlEvents = MutableSharedFlow<ControlEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val controlEvents: SharedFlow<ControlEvent> = _controlEvents.asSharedFlow()

    fun noteOn(source: NoteSource, note: Int, velocity: Int, timestampNs: Long = clock()) {
        if (note !in 0..127) return
        val v = velocity.coerceIn(1, 127)
        val event = NoteEvent(source, note, v, true, timestampNs)
        _state.update { s ->
            when (source) {
                NoteSource.PIANO -> s.copy(
                    pianoNotes = s.pianoNotes + (note to v),
                    lastNoteOn = event,
                    pianoNoteCount = s.pianoNoteCount + 1,
                )
                NoteSource.SCREEN -> s.copy(
                    screenNotes = s.screenNotes + (note to v),
                    lastNoteOn = event,
                )
                NoteSource.MIC -> s.copy(
                    micNotes = s.micNotes + (note to v),
                    lastNoteOn = event,
                )
            }
        }
        _events.tryEmit(event)
    }

    fun noteOff(source: NoteSource, note: Int, timestampNs: Long = clock()) {
        if (note !in 0..127) return
        _state.update { s ->
            when (source) {
                NoteSource.PIANO -> s.copy(pianoNotes = s.pianoNotes - note)
                NoteSource.SCREEN -> s.copy(screenNotes = s.screenNotes - note)
                NoteSource.MIC -> s.copy(micNotes = s.micNotes - note)
            }
        }
        _events.tryEmit(NoteEvent(source, note, 0, false, timestampNs))
    }

    /** همهٔ نت‌های یک منبع را رها می‌کند (مثلاً وقتی کابل کشیده می‌شود). */
    fun releaseAll(source: NoteSource) {
        _state.update { s ->
            when (source) {
                NoteSource.PIANO -> s.copy(pianoNotes = emptyMap())
                NoteSource.SCREEN -> s.copy(screenNotes = emptyMap())
                NoteSource.MIC -> s.copy(micNotes = emptyMap())
            }
        }
    }

    fun setSustain(on: Boolean, timestampNs: Long = clock()) {
        if (_state.value.sustainOn == on) return
        _state.update { it.copy(sustainOn = on) }
        _controlEvents.tryEmit(ControlEvent.Sustain(on, timestampNs))
    }

    /** پیانو همهٔ نت‌ها را خاموش کرد؛ پدال هم به‌طور منطقی آزاد می‌شود. */
    fun allNotesOff(timestampNs: Long = clock()) {
        _state.update {
            it.copy(pianoNotes = emptyMap(), micNotes = emptyMap(), sustainOn = false)
        }
        _controlEvents.tryEmit(ControlEvent.AllNotesOff(timestampNs))
    }
}
