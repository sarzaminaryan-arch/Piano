package com.mohamadrezalak.pianomidi

/**
 * سازندهٔ پیام‌های MIDI برای **فرستادن** به پیانو (MIDI Out).
 *
 * عمداً خالص و بدون اندروید است تا بایت‌ها دقیقاً تست شوند؛ لایهٔ اندروید فقط این آرایه‌ها را
 * روی `MidiInputPort` می‌نویسد.
 *
 * انتخاب کانال: پیام روی کانال صفر (۰) فرستاده می‌شود، همان کانالی که P-145 پیش‌فرض
 * روی آن گوش می‌دهد. اگر کاربر کانال دیگری بگذارد، همان استفاده می‌شود.
 */
object MidiOut {

    const val DEFAULT_CHANNEL = 0

    /** بازهٔ نت‌های پیانوی ۸۸ کلیدی. */
    const val LOWEST_NOTE = 21
    const val HIGHEST_NOTE = 108

    private const val STATUS_NOTE_OFF = 0x80
    private const val STATUS_NOTE_ON = 0x90
    private const val STATUS_CONTROL_CHANGE = 0xB0
    private const val STATUS_PROGRAM_CHANGE = 0xC0

    const val CC_SUSTAIN = 64
    const val CC_ALL_SOUND_OFF = 120
    const val CC_ALL_NOTES_OFF = 123

    /** آیا این شمارهٔ نت روی پیانوی ۸۸ کلیدی قابل نواختن است؟ */
    fun isPlayableNote(note: Int): Boolean = note in LOWEST_NOTE..HIGHEST_NOTE

    /**
     * زدن یک نت.
     *
     * @throws IllegalArgumentException اگر کانال خارج از ۰..۱۵ یا نت خارج از ۲۱..۱۰۸ باشد.
     *   عمداً استثنا می‌دهد: فرستادن نت نامعتبر به پیانو، صدای نامفهوم یا رفتار غیرمنتظره
     *   می‌دهد و بهتر است در تست/توسعه فوراً دیده شود.
     */
    fun noteOn(note: Int, velocity: Int, channel: Int = DEFAULT_CHANNEL): ByteArray {
        requireChannel(channel)
        requirePlayableNote(note)
        require(velocity in 1..127) { "velocity must be 1..127, was $velocity" }
        return byteArrayOf(
            (STATUS_NOTE_ON or channel).toByte(),
            note.toByte(),
            velocity.toByte(),
        )
    }

    /**
     * رها کردن یک نت.
     *
     * عمداً از `0x80` (Note Off) استفاده می‌کنیم، نه `0x90` با شدت صفر:
     * بعضی دستگاه‌ها این دو را یکسان نمی‌گیرند و رفتارشان با پدال فرق می‌کند.
     */
    fun noteOff(note: Int, channel: Int = DEFAULT_CHANNEL): ByteArray {
        requireChannel(channel)
        requirePlayableNote(note)
        return byteArrayOf(
            (STATUS_NOTE_OFF or channel).toByte(),
            note.toByte(),
            0x40, // سرعت رها کردن؛ مطابق رسم رایج، ۶۴
        )
    }

    /** پدال نگه‌دارنده. `on = true` یعنی پدال پایین. */
    fun sustain(on: Boolean, channel: Int = DEFAULT_CHANNEL): ByteArray {
        requireChannel(channel)
        return byteArrayOf(
            (STATUS_CONTROL_CHANGE or channel).toByte(),
            CC_SUSTAIN.toByte(),
            if (on) 0x7F else 0x00,
        )
    }

    /** تغییر ساز روی پیانو (۰..۱۲۷). */
    fun programChange(program: Int, channel: Int = DEFAULT_CHANNEL): ByteArray {
        requireChannel(channel)
        require(program in 0..127) { "program must be 0..127, was $program" }
        return byteArrayOf(
            (STATUS_PROGRAM_CHANGE or channel).toByte(),
            program.toByte(),
        )
    }

    /**
     * خاموش کردن فوری همهٔ صداها (CC120) — برای توقف بحرانی.
     * `CC123` (All Notes Off) نسخهٔ ملایم‌تر است که پدال را هم آزاد می‌کند.
     */
    fun allSoundOff(channel: Int = DEFAULT_CHANNEL): ByteArray = controlChange(CC_ALL_SOUND_OFF, 0, channel)

    fun allNotesOff(channel: Int = DEFAULT_CHANNEL): ByteArray = controlChange(CC_ALL_NOTES_OFF, 0, channel)

    fun controlChange(controller: Int, value: Int, channel: Int = DEFAULT_CHANNEL): ByteArray {
        requireChannel(channel)
        require(controller in 0..127) { "controller must be 0..127, was $controller" }
        require(value in 0..127) { "value must be 0..127, was $value" }
        return byteArrayOf(
            (STATUS_CONTROL_CHANGE or channel).toByte(),
            controller.toByte(),
            value.toByte(),
        )
    }

    /** دنبالهٔ «همه‌چیز خاموش» برای وقتی اپ می‌بندد یا اتصال قطع می‌شود. */
    fun panic(channel: Int = DEFAULT_CHANNEL): List<ByteArray> = listOf(
        allNotesOff(channel),
        allSoundOff(channel),
        sustain(false, channel),
    )

    private fun requireChannel(channel: Int) {
        require(channel in 0..15) { "channel must be 0..15, was $channel" }
    }

    private fun requirePlayableNote(note: Int) {
        require(isPlayableNote(note)) {
            "note must be ${LOWEST_NOTE}..${HIGHEST_NOTE} (piano range), was $note"
        }
    }
}
