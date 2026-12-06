package com.mohamadrezalak.pianolaxpartem.feature.piano

/**
 * یک دستگاه MIDI قابل‌اتصال، جدا از کلاس‌های اندروید تا انتخاب دستگاه قابل تست باشد.
 */
data class MidiDeviceCandidate(
    val id: Int,
    /** نام دستگاه؛ ممکن است خالی باشد. */
    val name: String?,
    val manufacturer: String?,
    /** ۰ = USB، ۱ = بلوتوث، ۲ = مجازی، ۳ = USB دستگاهی، بقیه ناشناخته. */
    val type: Int,
    val outputPortCount: Int,
) {
    val displayName: String
        get() = name?.takeIf { it.isNotBlank() } ?: "MIDI device #$id"
}

/**
 * انتخاب اینکه به کدام دستگاه MIDI وصل شویم.
 *
 * قاعده‌ها به ترتیب:
 * 1. دستگاه باید پورت خروجی داشته باشد (یعنی بتواند نت بفرستد).
 * 2. دستگاه USB یا بلوتوث باشد (اتصال کابلی یا بی‌سیم واقعی).
 * 3. اگر دستگاه شناخته‌شدهٔ پیانو باشد (یاماها/P-145 و…) اولویت دارد.
 * 4. بین بقیه، دستگاهی که فقط پورت خروجی MIDI دارد (سینت خالص) به دستگاه‌های
 *    با چند پورت مختلف (کارت صدا، رابط استودیویی) ترجیح داده می‌شود.
 */
object PianoDeviceSelector {

    /** نام‌هایی که نشان می‌دهند دستگاه یک پیانوی دیجیتال است. */
    private val PIANO_NAME_KEYWORDS = listOf(
        "p-145", "p145", "p-125", "p-45", "p-115", "yus", "clp", "csp", "ydp", "piano", "yamaha",
        "casio", "roland", "kawai", "korg", "nord",
    )

    /** لایه‌های نرم‌افزاری روی گوشی که معمولاً پیانو نیستند. */
    private val VIRTUAL_SOFTWARE_KEYWORDS = listOf("fluidsynth", "sonivox", "through", "mtp", "session")

    private const val TYPE_USB = 0
    private const val TYPE_BLUETOOTH = 1

    fun isUsable(candidate: MidiDeviceCandidate): Boolean {
        val hardwareType = candidate.type == TYPE_USB || candidate.type == TYPE_BLUETOOTH
        if (!hardwareType) return false
        if (candidate.outputPortCount <= 0) return false
        val text = "${candidate.name.orEmpty()} ${candidate.manufacturer.orEmpty()}".lowercase()
        return VIRTUAL_SOFTWARE_KEYWORDS.none { text.contains(it) }
    }

    /**
     * از بین دستگاه‌های موجود، بهترین گزینه را برمی‌گرداند؛ اگر هیچ‌کدام مناسب نبود null.
     * خروجی از نظر ترتیب پایدار است: بین دو گزینهٔ هم‌امتیاز، ترتیب ورودی حفظ می‌شود.
     */
    fun pickBest(candidates: List<MidiDeviceCandidate>): MidiDeviceCandidate? =
        candidates
            .filter(::isUsable)
            .maxByOrNull { score(it) }

    /** امتیاز بالاتر = مناسب‌تر. برای تست و شفافیت عمومی است. */
    fun score(candidate: MidiDeviceCandidate): Int {
        var score = 0
        if (candidate.outputPortCount == 1) score += 20
        val text = "${candidate.name.orEmpty()} ${candidate.manufacturer.orEmpty()}".lowercase()
        if (PIANO_NAME_KEYWORDS.any { text.contains(it) }) score += 100
        // دستگاه‌های USB پایدارتر از بلوتوث هستند.
        if (candidate.type == TYPE_USB) score += 10
        return score
    }
}
