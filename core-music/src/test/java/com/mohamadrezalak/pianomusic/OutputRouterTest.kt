package com.mohamadrezalak.pianomusic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * منطق مسیر‌دهی صدا — خالص و بدون اندروید.
 *
 * این تست‌ها همان چیزی را می‌سنجند که در دستگاه واقعی به‌سختی قابل بازبینی است:
 * «آیا صدا به جای درست می‌رود، و آیا هنگام تغییر مسیر نتی معلق نمی‌ماند؟»
 */
class OutputRouterTest {

    /** خروجی ساختگی که هر فراخوانی را ثبت می‌کند. */
    private class RecordingOutput(val name: String) : NoteOutput {
        val calls = mutableListOf<String>()
        var active = LinkedHashSet<Int>()

        override fun noteOn(note: Int, velocity: Int) {
            calls += "$name on $note v$velocity"
            active.add(note)
        }

        override fun noteOff(note: Int) {
            calls += "$name off $note"
            active.remove(note)
        }

        override fun sustain(on: Boolean) {
            calls += "$name sustain $on"
        }

        override fun allNotesOff() {
            calls += "$name allOff"
            active.clear()
        }
    }

    @Test
    fun `healthy piano receives the notes`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        router.setPianoState(connected = true, inputHealthy = true)
        assertEquals(OutputTarget.PIANO, router.currentTarget())

        router.noteOn(60, 100)
        assertEquals(listOf("piano on 60 v100"), piano.calls)
        assertTrue("synth نباید چیزی بگیرد", synth.calls.isEmpty())
    }

    @Test
    fun `broken input port falls back to synth`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        // پیانو وصل است ولی نمی‌توان به آن فرمان داد (پورت ورودی باز نشد).
        router.setPianoState(connected = true, inputHealthy = false)
        assertEquals(OutputTarget.SYNTH, router.currentTarget())

        router.noteOn(60, 100)
        assertEquals(listOf("synth on 60 v100"), synth.calls)
        assertTrue("پیانو نباید چیزی بگیرد", piano.calls.isEmpty())
    }

    @Test
    fun `disconnected piano uses synth`() {
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano = null, synth = synth)
        router.setPianoState(connected = false, inputHealthy = false)
        assertEquals(OutputTarget.SYNTH, router.currentTarget())
        router.noteOn(64, 90)
        assertEquals(listOf("synth on 64 v90"), synth.calls)
    }

    @Test
    fun `switching from synth to piano releases the old route first`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        router.setPianoState(connected = false, inputHealthy = false)
        router.noteOn(60, 100)
        router.noteOn(64, 100)
        assertEquals(setOf(60, 64), synth.active)

        // پیانو وصل شد.
        val switched = router.setPianoState(connected = true, inputHealthy = true)

        assertTrue("باید سوئیچ می‌کرد", switched)
        assertEquals(OutputTarget.PIANO, router.currentTarget())
        assertEquals("نت‌های مسیر قبلی باید پاک شوند", emptySet<Int>(), synth.active)
        assertTrue("allNotesOff به مسیر قبلی فرستاده شود", synth.calls.contains("synth allOff"))
        assertEquals("هیچ صدا نباید روی piano معلق بماند", emptySet<Int>(), router.activeNotes())
    }

    @Test
    fun `switching from piano to synth releases piano notes`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        router.setPianoState(connected = true, inputHealthy = true)
        router.noteOn(67, 100)
        assertEquals(setOf(67), piano.active)

        // کابل کشیده شد.
        val switched = router.setPianoState(connected = false, inputHealthy = false)

        assertTrue(switched)
        assertEquals(OutputTarget.SYNTH, router.currentTarget())
        assertEquals("نت پیانو نباید تا ابد صدا بدهد", emptySet<Int>(), piano.active)
        assertTrue(piano.calls.contains("piano allOff"))
    }

    @Test
    fun `no switch means no all notes off`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = true, inputHealthy = true)
        router.noteOn(60, 100)

        // همان وضعیت دوباره اعلام می‌شود.
        val switched = router.setPianoState(connected = true, inputHealthy = true)

        assertFalse("مسیر عوض نشده", switched)
        assertFalse("نباید نت‌های در حال نواختن را قطع کند", piano.calls.contains("piano allOff"))
        assertEquals(setOf(60), piano.active)
    }

    @Test
    fun `piano notes are never echoed back to the piano`() {
        // باگ واقعی: نتی که کاربر روی پیانو زده بود به پیانو «فرستاده» می‌شد و
        // پیانو آن را بار دوم می‌زد → صدای دوبل شنیدنی.
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = true, inputHealthy = true)

        router.noteOn(60, 100, NoteSource.PIANO)
        router.noteOff(60, NoteSource.PIANO)

        assertTrue("پیانو نباید هیچ پیامی بگیرد", piano.calls.isEmpty())
        assertTrue("و synth هم چیزی نگیرد (پیش‌فرض)", synth.calls.isEmpty())
        assertTrue(router.activeNotes().isEmpty())
    }

    @Test
    fun `piano notes are played on the synth when the piano is gone`() {
        // پیانو نیست، پس اگر synth هم پخش نکند کاربر هیچ صدایی نمی‌شنود.
        val synth = RecordingOutput("synth")
        val router = OutputRouter(null, synth)
        router.setPianoState(connected = false, inputHealthy = false)

        assertTrue(router.shouldPlayFor(NoteSource.PIANO))
        router.noteOn(72, 110, NoteSource.PIANO)
        assertEquals(listOf("synth on 72 v110"), synth.calls)
    }

    @Test
    fun `piano notes stay silent on synth when the input port is broken`() {
        // پیانو وصل است (پس خودش صدا می‌دهد) ولی نمی‌توانیم به آن فرمان بدهیم.
        // مقصد roter برای نت‌های خودِ اپ synth است، ولی نت منبع پیانو نباید روی synth
        // پخش شود — وگرنه صدای دوبل شنیده می‌شود.
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = true, inputHealthy = false)

        assertEquals("مقصد برای نت‌های اپ", OutputTarget.SYNTH, router.currentTarget())
        assertFalse("نت پیانو نباید روی synth پخش شود", router.shouldPlayFor(NoteSource.PIANO))
        router.noteOn(64, 100, NoteSource.PIANO)
        assertEquals("پیانو دستور نگرفته", emptyList<String>(), piano.calls)
        assertEquals("synth هم نباید دوبل بزند", emptyList<String>(), synth.calls)

        // ولی نت کیبورد صفحه از synth شنیده می‌شود.
        router.noteOn(62, 100, NoteSource.SCREEN)
        assertEquals(listOf("synth on 62 v100"), synth.calls)
    }

    @Test
    fun `simultaneous synth playback can be enabled`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = true, inputHealthy = true)

        // روشن کردن «هم‌زمان‌پخش» مقصد را عوض نمی‌کند، فقط رفتار نت‌های پیانو را.
        assertFalse("مقصد نباید عوض شود", router.setSynthDuplicatesPiano(true))
        assertEquals(OutputTarget.PIANO, router.currentTarget())
        assertTrue("حالا باید روی synth هم پخش شود", router.shouldPlayFor(NoteSource.PIANO))
        assertTrue(router.shouldPlayFor(NoteSource.SCREEN))

        router.noteOn(60, 100, NoteSource.PIANO)
        assertEquals("پیانو نباید بزند", emptyList<String>(), piano.calls)
        assertEquals("فقط synth", listOf("synth on 60 v100"), synth.calls)
        assertTrue(router.isMirroredOnSynth(60))
    }

    @Test
    fun `turning simultaneous playback off mid-note still releases the synth`() {
        // اگر شرط `noteOff` به تنظیم نگاه می‌کرد، این نت روی synth تا ابد صدا می‌داد.
        val synth = RecordingOutput("synth")
        val router = OutputRouter(RecordingOutput("piano"), synth)
        router.setPianoState(connected = true, inputHealthy = true)
        router.setSynthDuplicatesPiano(true)

        router.noteOn(60, 100, NoteSource.PIANO)
        assertTrue(router.isMirroredOnSynth(60))
        router.setSynthDuplicatesPiano(false)

        router.noteOff(60, NoteSource.PIANO)
        assertEquals("نت باید رها شود", listOf("synth on 60 v100", "synth off 60"), synth.calls)
        assertFalse("و دیگر معلق نماند", router.isMirroredOnSynth(60))
    }

    @Test
    fun `screen notes follow the route`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        router.setPianoState(connected = true, inputHealthy = true)
        assertTrue(router.shouldPlayFor(NoteSource.SCREEN))
        router.noteOn(60, 100, NoteSource.SCREEN)
        assertEquals("کیبورد صفحه روی پیانو پخش می‌شود", listOf("piano on 60 v100"), piano.calls)

        // قطع شدن پیانو → مسیر عوض می‌شود و نت‌های مسیر قبلی پاک می‌شوند.
        router.setPianoState(connected = false, inputHealthy = false)
        assertTrue("مسیر قبلی باید پاک شود", piano.calls.contains("piano allOff"))
        router.noteOn(62, 100, NoteSource.SCREEN)
        assertEquals(listOf("synth on 62 v100"), synth.calls)
        assertEquals("پیانو دیگر چیزی نگرفت", 2, piano.calls.size)
    }

    @Test
    fun `note on and off both reach the synth when the piano is gone`() {
        val synth = RecordingOutput("synth")
        val router = OutputRouter(null, synth)
        router.setPianoState(connected = false, inputHealthy = false)

        // پیانو نیست → synth نت را می‌زند؛ رها کردن هم باید برود وگرنه نت ماندگار می‌شود.
        router.noteOn(60, 100, NoteSource.PIANO)
        router.noteOff(60, NoteSource.PIANO)
        assertEquals(listOf("synth on 60 v100", "synth off 60"), synth.calls)
    }

    @Test
    fun `note started on synth is released on synth even after the route moved`() {
        // سناریو: کیبورد صفحه روی synth صدا می‌دهد، بعد در همان لحظه پیانو وصل می‌شود
        // (مسیر به پیانو می‌رود) و بعد انگشت از کلید برداشته می‌شود. رها کردن باید
        // به synth برسد، وگرنه نت تا ابد صدا می‌دهد.
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = false, inputHealthy = false)

        router.noteOn(60, 100, NoteSource.SCREEN)
        assertTrue(router.isMirroredOnSynth(60))

        // پیانو وصل می‌شود: نت ۶۰ روی synth «پاک» می‌شود (allNotesOff) — پس رها کردنش
        // دیگر لازم نیست. نت ۶۴ روی پیانو شروع می‌شود.
        router.setPianoState(connected = true, inputHealthy = true)
        assertTrue("مسیر قبلی پاک شد", synth.calls.contains("synth allOff"))
        assertFalse("و دیگر روی synth روشن نیست", router.isMirroredOnSynth(60))

        router.noteOn(64, 100, NoteSource.SCREEN)
        router.noteOff(64, NoteSource.SCREEN)
        // رها کردن نتی که قبلاً پاک شده، نباید پیام اضافه بفرستد.
        router.noteOff(60, NoteSource.SCREEN)

        assertEquals("پیانو باید allOff + نت ۶۴ را گرفته باشد", 3, piano.calls.size)
        assertTrue("هیچ نت معلقی نماند", piano.active.isEmpty() && synth.active.isEmpty())
    }

    @Test
    fun `sustain follows the active route`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        router.setPianoState(connected = false, inputHealthy = false)
        router.sustain(true)
        assertEquals(listOf("synth sustain true"), synth.calls)

        router.setPianoState(connected = true, inputHealthy = true)
        router.sustain(false)
        assertEquals(listOf("piano sustain false"), piano.calls)
    }

    @Test
    fun `release all clears every route`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = true, inputHealthy = true)
        router.setSynthDuplicatesPiano(true)
        router.noteOn(60, 100, NoteSource.PIANO)

        router.releaseAll()

        assertTrue("پیانوها هم باید خاموش شوند", piano.calls.contains("piano allOff"))
        assertTrue("synth هم باید پاک شود", synth.calls.contains("synth allOff"))
        assertTrue(router.activeNotes().isEmpty())
    }

    @Test
    fun `missing synth never crashes the router`() {
        val router = OutputRouter(piano = null, synth = null)
        router.setPianoState(connected = false, inputHealthy = false)
        // هیچ‌کدام از این‌ها نباید استثنا بدهند.
        router.noteOn(60, 100)
        router.noteOff(60)
        router.sustain(true)
        router.releaseAll()
        assertEquals(OutputTarget.SYNTH, router.currentTarget())
    }

    @Test
    fun `piano note while duet is off never reaches either output`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)
        router.setPianoState(connected = true, inputHealthy = true)

        // ۱۰ نت پیانو، بدون هم‌زمان‌پخش.
        repeat(10) { router.noteOn(60 + it, 100, NoteSource.PIANO) }
        repeat(10) { router.noteOff(60 + it, NoteSource.PIANO) }

        assertTrue("هیچ صدای دوبلی", piano.calls.isEmpty() && synth.calls.isEmpty())
    }

    @Test
    fun `round trip piano to synth and back`() {
        val piano = RecordingOutput("piano")
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano, synth)

        router.setPianoState(true, true)
        assertEquals(OutputTarget.PIANO, router.currentTarget())

        router.setPianoState(false, false)
        assertEquals(OutputTarget.SYNTH, router.currentTarget())

        router.setPianoState(true, true)
        assertEquals(OutputTarget.PIANO, router.currentTarget())

        // مسیر نهایی باید درست کار کند.
        router.noteOn(60, 100)
        assertEquals(setOf(60), piano.active)
        assertEquals("synth نباید هنوز نتی داشته باشد", emptySet<Int>(), synth.active)
    }

    @Test
    fun `connected piano with null output is not used`() {
        // پیانو در وضعیت «وصل» ولی خروجی‌اش ساخته نشده (مثلاً بعد از خطا).
        val synth = RecordingOutput("synth")
        val router = OutputRouter(piano = null, synth = synth)
        router.setPianoState(connected = true, inputHealthy = true)
        assertEquals("اگر خروجی پیانو نیست، synth", OutputTarget.SYNTH, router.currentTarget())
    }
}
