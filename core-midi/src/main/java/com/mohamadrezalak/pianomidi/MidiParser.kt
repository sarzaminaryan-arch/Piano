package com.mohamadrezalak.pianomidi

/** پیام‌های MIDI که اپ به آن‌ها اهمیت می‌دهد. بقیهٔ پیام‌ها (Aftertouch و…) نادیده گرفته می‌شوند. */
sealed interface MidiMessage {

    data class NoteOn(val channel: Int, val note: Int, val velocity: Int) : MidiMessage

    data class NoteOff(val channel: Int, val note: Int) : MidiMessage

    /** پیام کنترل (CC). مهم‌ترینش CC64 است: پدال نگه‌دارنده. */
    data class ControlChange(val channel: Int, val controller: Int, val value: Int) : MidiMessage

    data class ProgramChange(val channel: Int, val program: Int) : MidiMessage

    /** چرخش پیچ (Bend). مقدار ۰ تا ۱۶۳۸۳ و نقطهٔ وسط ۸۱۹۲ است. */
    data class PitchBend(val channel: Int, val value: Int) : MidiMessage

    /** CC123 (All Notes Off) یا CC120 (All Sound Off): همهٔ نت‌های کانال باید رها شوند. */
    data class AllNotesOff(val channel: Int) : MidiMessage

    companion object {
        const val CC_SUSTAIN = 64
        const val CC_ALL_SOUND_OFF = 120
        const val CC_ALL_NOTES_OFF = 123
        const val PITCH_BEND_CENTER = 8192
    }
}

/**
 * خواندن بایت‌های خام MIDI و تبدیل آن‌ها به [MidiMessage].
 *
 * - «Running status» پشتیبانی می‌شود (چند پیام پشت سر هم بدون تکرار بایت وضعیت).
 * - پیام‌های لحظه‌ای مثل Active Sensing (0xFE) و Clock (0xF8) نادیده گرفته می‌شوند؛
 *   یاماها این‌ها را مرتب می‌فرستد و اگر درست مدیریت نشوند، نت‌ها خراب می‌شوند.
 * - SysEx رد می‌شود.
 * - NoteOn با شدت صفر به NoteOff تبدیل می‌شود.
 * - پیام‌های سیستمی رایج (System Common) طول درستشان رعایت می‌شود تا بایت‌های داده‌شان
 *   اشتباهی به‌عنوان نت تفسیر نشوند.
 *
 * هر اتصال باید نمونهٔ مخصوص خودش را داشته باشد (از چند نخ همزمان استفاده نشود).
 */
class MidiParser(private val onMessage: (MidiMessage) -> Unit) {

    /** تعداد پیام‌های لحظه‌ای Real-Time (مثل Active Sensing یاماها) که نادیده گرفته شده‌اند. */
    var realTimeMessages: Long = 0L
        private set

    private var status = 0
    private var inSysEx = false
    private var dataCount = 0
    private val data = IntArray(2)

    fun feed(bytes: ByteArray, offset: Int = 0, count: Int = bytes.size) {
        val end = offset + count
        var i = offset
        while (i < end) {
            val b = bytes[i].toInt() and 0xFF
            i++
            when {
                // Real-Time: هر جا و بین هر بایتی می‌آید؛ هیچ حالتی را عوض نمی‌کند.
                b >= 0xF8 -> {
                    realTimeMessages++
                    continue
                }

                // SysEx و System Common: وضعیت قبلی پاک می‌شود.
                b >= 0xF0 -> {
                    inSysEx = b == 0xF0
                    status = 0
                    dataCount = 0
                    continue
                }

                b >= 0x80 -> {
                    status = b
                    inSysEx = false
                    dataCount = 0
                    continue
                }
            }
            // بایت داده
            if (inSysEx || status == 0) continue
            data[dataCount] = b
            dataCount++
            if (dataCount >= expectedDataBytes(status)) {
                dispatch(status, data[0], data[1])
                dataCount = 0
            }
        }
    }

    /** پاک کردن حالت داخلی؛ مثلاً بعد از قطع و وصل دوبارهٔ کابل. */
    fun reset() {
        status = 0
        inSysEx = false
        dataCount = 0
        realTimeMessages = 0L
    }

    private fun expectedDataBytes(statusByte: Int): Int = when (statusByte and 0xF0) {
        0xC0, 0xD0 -> 1
        else -> 2
    }

    private fun dispatch(statusByte: Int, d1: Int, d2: Int) {
        val channel = statusByte and 0x0F
        when (statusByte and 0xF0) {
            0x80 -> onMessage(MidiMessage.NoteOff(channel, d1))
            0x90 -> if (d2 == 0) {
                onMessage(MidiMessage.NoteOff(channel, d1))
            } else {
                onMessage(MidiMessage.NoteOn(channel, d1, d2))
            }

            0xB0 -> {
                val message = when (d1) {
                    MidiMessage.CC_ALL_SOUND_OFF, MidiMessage.CC_ALL_NOTES_OFF ->
                        MidiMessage.AllNotesOff(channel)

                    else -> MidiMessage.ControlChange(channel, d1, d2)
                }
                onMessage(message)
            }

            0xC0 -> onMessage(MidiMessage.ProgramChange(channel, d1))
            0xE0 -> onMessage(MidiMessage.PitchBend(channel, (d2 shl 7) or d1))
            // Aftertouch (0xA0, 0xD0) فعلاً استفاده نمی‌شود.
            else -> Unit
        }
    }
}
