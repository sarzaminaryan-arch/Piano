package com.mohamadrezalak.pianolaxpartem.feature.songs

/**
 * آهنگ‌های آهنگ‌آموز — ملودی از خودم، خیلی ساده، فقط دست راست.
 *
 * هر سه ملودی در محدودهٔ پنج انگشت دست راست (دو تا سل، شمارهٔ ۶۰ تا ۶۷) نوشته شده‌اند.
 * دلیل عمدی: در این نسخه فقط حالت «صبر کن تا بزنم» داریم و کاربر نباید برای پیدا
 * کردن نت‌های دور دستش را جابه‌جا کند.
 *
 * شمارهٔ نت‌ها استاندارد MIDI است (۶۰ = دو میانی). هیچ‌جا نام نت به‌صورت رشته
 * نوشته نشده تا یک منبع حقیقت بماند: `NoteNaming`.
 */
data class Song(
    val id: String,
    /** نام فارسی. */
    val title: String,
    /** توضیح یک‌خطی. */
    val subtitle: String,
    /** نت‌های ملودی به ترتیب. */
    val notes: List<Int>,
)

object SongContent {

    val songs: List<Song> = listOf(
        Song(
            id = "ode_to_joy",
            title = "شادی (Ode to Joy)",
            subtitle = "چهار نت، ساده‌ترین قطعه",
            // می می فا سل | سل فا می ر | دو دو ر می | می ر ر
            notes = listOf(
                64, 64, 65, 67,
                67, 65, 64, 62,
                60, 60, 62, 64,
                64, 62, 62,
            ),
        ),
        Song(
            id = "twinkle",
            title = "تویینکل (Twinkle Twinkle)",
            subtitle = "پنج نت، تکرارِ الگو",
            // دو دو سل سل لا لا سل | فا فا می می ر ر دو
            notes = listOf(
                60, 60, 67, 67, 69, 69, 67,
                65, 65, 64, 64, 62, 62, 60,
            ),
        ),
        Song(
            id = "mary_lamb",
            title = "برهٔ مری (Mary Had a Little Lamb)",
            subtitle = "سه نت، مناسب تمرین اول",
            // می ر دو ر | می می می | ر ر ر | می سل سل
            notes = listOf(
                64, 62, 60, 62,
                64, 64, 64,
                62, 62, 62,
                64, 67, 67,
            ),
        ),
    )

    fun song(id: String): Song? = songs.firstOrNull { it.id == id }

    /**
     * آستانهٔ ستاره برای آهنگ‌ها — عمداً یک‌جاست تا با تمرین درس‌ها یکی بماند.
     */
    const val STARS_THREE = 95
    const val STARS_TWO = 80

    /** ستاره بر اساس دقت. صفر یعنی هنوز نواخته نشده. */
    fun starsFor(accuracy: Int): Int = when {
        accuracy >= STARS_THREE -> 3
        accuracy >= STARS_TWO -> 2
        accuracy > 0 -> 1
        else -> 0
    }
}
