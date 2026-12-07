package com.mohamadrezalak.pianolaxpartem.feature.piano

sealed interface MidiMessage {
    data class NoteOn(val channel: Int, val note: Int, val velocity: Int) : MidiMessage
    data class NoteOff(val channel: Int, val note: Int) : MidiMessage
}

/**
 * خواندن بایت‌های خام MIDI و تبدیل آنها به پیام‌های نت.
 * - «Running status» را پشتیبانی می‌کند (چند نت پشت سر هم بدون تکرار بایت وضعیت).
 * - پیام‌های لحظه‌ای مثل Active Sensing (0xFE) که یاماها مرتب می‌فرستد را نادیده می‌گیرد.
 * - پیام‌های SysEx را رد می‌کند.
 * - NoteOn با شدت صفر را NoteOff حساب می‌کند.
 * هر اتصال باید نمونهٔ مخصوص خودش را داشته باشد (از چند نخ همزمان استفاده نشود).
 */
class MidiParser(private val onMessage: (MidiMessage) -> Unit) {
    private var status = 0
    private var inSysEx = false
    private var dataCount = 0
    private val data = IntArray(2)

    fun feed(bytes: ByteArray, offset: Int, count: Int) {
        val end = offset + count
        var i = offset
        while (i < end) {
            val b = bytes[i].toInt() and 0xFF
            i++
            if (b >= 0xF8) {
                // پیام‌های لحظه‌ای: بین پیام‌های دیگر هم می‌آیند و نباید چیزی را خراب کنند.
                continue
            }
            if (b >= 0xF0) {
                // SysEx و پیام‌های سیستمی: وضعیت قبلی پاک می‌شود.
                inSysEx = (b == 0xF0)
                status = 0
                dataCount = 0
                continue
            }
            if (b >= 0x80) {
                status = b
                inSysEx = false
                dataCount = 0
                continue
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

    private fun expectedDataBytes(statusByte: Int): Int {
        val type = statusByte and 0xF0
        return if (type == 0xC0 || type == 0xD0) 1 else 2
    }

    private fun dispatch(statusByte: Int, d1: Int, d2: Int) {
        val channel = statusByte and 0x0F
        when (statusByte and 0xF0) {
            0x90 -> {
                if (d2 == 0) onMessage(MidiMessage.NoteOff(channel, d1))
                else onMessage(MidiMessage.NoteOn(channel, d1, d2))
            }
            0x80 -> onMessage(MidiMessage.NoteOff(channel, d1))
            else -> Unit
        }
    }
}
