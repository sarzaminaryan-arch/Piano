package com.mohamadrezalak.pianoaudio.player

/**
 * سیاست واکنش به تغییر «فوکوس صدا» — خالص و تست‌پذیر.
 *
 * چرا لازم است: اگر اپ دیگری (تماس، پخش‌کنندهٔ موسیقی) فوکوس را بگیرد و ما همچنان
 * با `AudioTrack` صدا بدهیم، کاربر موسیقی و صدای پیانو را قاطی می‌شنود و باتری هم
 * هدر می‌رود. سیاست: **ducking نداریم** (کاهش صدا کافی نیست و پیانو با صدای نیمه
 * بی‌معنی است)؛ همهٔ نت‌ها قطع می‌شود.
 */
enum class AudioFocusEvent {
    /** فوکوس گرفتیم؛ می‌توان صدا داد. */
    GAINED,

    /** موقتاً از دست رفت (`AUDIOFOCUS_LOSS_TRANSIENT`)؛ برمی‌گردد. */
    LOSS_TRANSIENT,

    /** موقتاً از دست رفت و نباید برگردد تا کاربر خودش بگوید. */
    LOSS_TRANSIENT_CAN_DUCK,

    /** برای همیشه از دست رفت (اپ دیگری موسیقی پخش می‌کند). */
    LOSS,
}

/** کاری که لایهٔ صدا باید در پاسخ به هر رویداد بکند. */
enum class AudioFocusAction {
    /** هیچ کاری نکن (هنوز وصل نشده یا صدا قطع است). */
    NONE,

    /** همهٔ نت‌ها را خاموش کن و خروجی را متوقف کن. */
    SILENCE,

    /** خروجی می‌تواند دوباره شروع شود (به‌شرط داشتن نت). */
    RESUME,
}

object AudioFocus {
    /**
     * @param currentlyPlaying آیا در این لحظه صدایی در جریان است.
     */
    @Suppress("UNUSED_PARAMETER")
    fun actionFor(event: AudioFocusEvent, currentlyPlaying: Boolean): AudioFocusAction = when (event) {
        // گرفتن فوکوس به‌خودی‌خود صدا تولید نمی‌کند؛ فقط اجازه می‌دهد.
        AudioFocusEvent.GAINED -> AudioFocusAction.NONE
        // هر نوع از دست دادن فوکوس، صدا را قطع می‌کند — حتی حالت «duck».
        AudioFocusEvent.LOSS_TRANSIENT,
        AudioFocusEvent.LOSS_TRANSIENT_CAN_DUCK,
        AudioFocusEvent.LOSS,
        -> AudioFocusAction.SILENCE
    }

    /**
     * پیشنهاد می‌کند که پس از بازگشت فوکوس، صدا آزاد شود یا نه.
     * (عمداً همیشه آزاد است: کاربر روی کیبورد اپ زده = می‌خواهد صدا بشنود.)
     */
    fun shouldResumeOnGain(): Boolean = true
}
