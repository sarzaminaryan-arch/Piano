package com.mohamadrezalak.pianolaxpartem.core.practice

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohamadrezalak.pianolog.DiagnosticsLog
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * پیشرفت کاربر — **فقط DataStore**، بدون Room (طبق قانون این نسخه).
 *
 * ## قرارداد خطا (مهم)
 *
 * ذخیرهٔ پیشرفت هرگز نباید اپ را بیندازد و هرگز نباید بی‌صدا شکست بخورد:
 * - خواندن: هر خطای IO به مقدار پیش‌فرض تبدیل می‌شود و یک هشدار در لاگ می‌نشیند.
 * - نوشتن: استثنا گرفته و به شکل [SaveResult.Failed] برگردانده می‌شود تا UI پیام
 *   فارسی نشان دهد («پیشرفت ذخیره نشد»).
 *
 * ## مدل داده
 *
 * - `completedLessons`: مجموعهٔ شناسهٔ درس‌هایی که کوییزشان قبول شده است.
 * - `bestStars_<songId>`: بهترین ستارهٔ هر آهنگ (۰..۳).
 * - `practiceDates`: تاریخ‌های تمرین (روز شمسی میلادی به‌صورت `yyyy-MM-dd`) برای streak.
 *
 * عمداً همه‌چیز در یک فایل Preferences است: این نسخه «سبک» است و به schema
 * و Migration نیاز ندارد. اگر بعداً Room لازم شد، در نقشهٔ راه ثبت شده است.
 */
class ProgressStore(
    private val context: Context,
    private val log: DiagnosticsLog,
) {

    private val dataStore: DataStore<Preferences> get() = context.progressDataStore

    // کلیدها یک بار ساخته می‌شوند؛ ساختن مکررشان در هر نوشتن هم بی‌دلیل است و هم
    // بررسی نوع را از چشم دور می‌کند (باگ واقعی: کلید String با مقدار Int).
    private val keyCompleted = stringPreferencesKey(KEY_COMPLETED)
    private val keyPracticeDates = stringPreferencesKey(KEY_PRACTICE_DATES)

    /** وضعیت پیشرفت برای UI. */
    data class Progress(
        val completedLessons: Set<Int> = emptySet(),
        /** شناسهٔ آهنگ → بهترین ستاره. */
        val bestStars: Map<String, Int> = emptyMap(),
        /** تاریخ‌های تمرین (مرتب، بدون تکرار). */
        val practiceDates: Set<String> = emptySet(),
        /** آخرین خطای ذخیره، برای نمایش پیام فارسی. `null` یعنی سالم. */
        val lastError: String? = null,
    ) {
        /** بالاترین درس باز‌شده: اولی همیشه باز است، هر درس بعدی بعد از قبولی درس قبل. */
        fun unlockedLessons(total: Int): Int {
            var unlocked = 1
            while (unlocked < total && completedLessons.contains(unlocked)) unlocked++
            // درس ۰ نداریم؛ درس‌ها از ۱ شروع می‌شوند.
            return unlocked.coerceAtMost(total)
        }

        fun isLessonUnlocked(lessonId: Int, total: Int): Boolean =
            lessonId <= unlockedLessons(total)

        fun starsOf(songId: String): Int = bestStars[songId] ?: 0
    }

    /** نتیجهٔ یک تلاش برای ذخیره. */
    sealed interface SaveResult {
        data object Saved : SaveResult
        data class Failed(val messageFa: String) : SaveResult
    }

    /**
     * جریان پیشرفت. هیچ‌وقت استثنا نمی‌دهد: خطای خواندن → پیشرفت پیش‌فرض + لاگ.
     */
    val progress: Flow<Progress> = dataStore.data
        .catch { throwable ->
            // خرابی فایل DataStore نباید اپ را از کار بیندازد.
            log.warn(TAG, "Reading progress failed, using defaults: ${throwable.message}")
            emit(emptyPreferences())
        }
        .map { prefs -> prefs.toProgress() }

    /** خواندن یک‌باره (برای جاهایی که Flow لازم نیست). */
    suspend fun snapshot(): Progress = progress.first()

    // ------------------------------------------------------------------ نوشتن

    /** درس را «تمام‌شده» علامت می‌زند. */
    suspend fun markLessonCompleted(lessonId: Int, today: String): SaveResult =
        write { prefs ->
            val current = prefs.toProgress()
            val done = current.completedLessons + lessonId
            prefs[keyCompleted] = done.joinToString(",")
            prefs.addPracticeDate(today)
        }

    /**
     * بهترین ستارهٔ یک آهنگ را (اگر بهتر بود) ذخیره می‌کند.
     *
     * ستارهٔ صفر ذخیره نمی‌شود: «صفر» یعنی «هنوز نواخته نشده» و نباید با «نواخت و
     * بد بود» یکی شود.
     */
    suspend fun recordSongStars(songId: String, stars: Int, today: String): SaveResult =
        write { prefs ->
            // ستارهٔ هر آهنگ با کلید Int جداگانه؛ ارزشش فقط بالا می‌رود.
            val key = intPreferencesKey(KEY_STARS_PREFIX + songId)
            val previous = prefs[key] ?: 0
            if (stars in 1..3 && stars > previous) prefs[key] = stars
            prefs.addPracticeDate(today)
        }

    /** فقط تاریخ تمرین امروز را ثبت می‌کند. */
    suspend fun recordPractice(today: String): SaveResult =
        write { prefs -> prefs.addPracticeDate(today) }

    /** همه‌چیز را پاک می‌کند (برای «شروع دوباره»). */
    suspend fun clearAll(): SaveResult = write { prefs -> prefs.clear() }

    /**
     * انجام یک نوشتن با گرفتن همهٔ استثناها.
     *
     * چرا `runCatching`: خطاهای نوشتن DataStore انواع مختلفی دارند (`IOException`,
     * `CorruptionException`, خطای دیسک پر). هیچ‌کدام نباید به UI نشت کند.
     */
    private suspend fun write(block: (MutablePreferences) -> Unit): SaveResult {
        return try {
            dataStore.edit { prefs -> block(prefs) }
            SaveResult.Saved
        } catch (e: IOException) {
            log.error(TAG, "Saving progress failed (IO)", e)
            SaveResult.Failed(SAVE_FAILED_FA)
        } catch (e: Throwable) {
            log.error(TAG, "Saving progress failed", e)
            SaveResult.Failed(SAVE_FAILED_FA)
        }
    }

    // ------------------------------------------------------------------ تبدیل

    private fun Preferences.toProgress(): Progress {
        val completed = this[keyCompleted]
            ?.split(',')
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()
            ?: emptySet()

        // ستاره‌ها کلید پویا دارند؛ همهٔ کلیدهای با پیشوند را می‌خوانیم.
        val stars = asMap().entries
            .filter { (key, _) -> key.name.startsWith(KEY_STARS_PREFIX) }
            .mapNotNull { (key, value) ->
                val songId = key.name.removePrefix(KEY_STARS_PREFIX)
                val count = value as? Int ?: return@mapNotNull null
                if (songId.isEmpty()) null else songId to count
            }
            .toMap()

        val dates = this[keyPracticeDates]
            ?.split(',')
            ?.mapNotNull { it.trim().takeIf { d -> d.isNotEmpty() } }
            ?.toSet()
            ?: emptySet()

        return Progress(
            completedLessons = completed.filter { it in 1..MAX_LESSONS }.toSet(),
            bestStars = stars,
            practiceDates = dates,
            lastError = null,
        )
    }

    private fun MutablePreferences.addPracticeDate(today: String) {
        val existing = this[keyPracticeDates]
            ?.split(',')
            ?.mapNotNull { it.trim().takeIf { d -> d.isNotEmpty() } }
            ?.toMutableSet()
            ?: mutableSetOf()
        existing.add(today)
        // فقط ۶۰ روز آخر نگه داشته می‌شود تا فایل بی‌نهایت رشد نکند.
        val trimmed = existing.sorted().takeLast(MAX_STORED_DATES)
        this[keyPracticeDates] = trimmed.joinToString(",")
    }

    /** خطای آخر ذخیره، برای پیام فارسی پایدار. `null` یعنی سالم. */
    private val _lastSaveError = MutableStateFlow<String?>(null)
    val lastSaveError: StateFlow<String?> = _lastSaveError.asStateFlow()

    /** ذخیره و ثبت خطا در یک جا، تا UI مجبور نباشد هر جا تکرارش کند. */
    suspend fun saveAndTrack(result: SaveResult): SaveResult {
        _lastSaveError.value = (result as? SaveResult.Failed)?.messageFa
        return result
    }

    fun clearSaveError() {
        _lastSaveError.value = null
    }

    companion object {
        private const val TAG = "ProgressStore"

        /** پیشوند فایل DataStore. */
        const val FILE_NAME = "progress"

        const val KEY_COMPLETED = "completed_lessons"
        const val KEY_PRACTICE_DATES = "practice_dates"
        const val KEY_STARS_PREFIX = "best_stars_"

        const val MAX_LESSONS = 5
        private const val MAX_STORED_DATES = 60

        /** پیام فارسی ثابت برای هر شکست ذخیره. */
        const val SAVE_FAILED_FA = "پیشرفت ذخیره نشد. اپ کار می‌کند ولی این نتیجه نگه داشته نشود."
    }
}

/**
 * یک نمونه برای کل اپ. `preferencesDataStore` باید روی سطح فایل و تنها یک بار
 * تعریف شود؛ دو نمونه شدن یعنی دو فایل قفل‌شده و خطای «multiple DataStores active».
 */
private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = ProgressStore.FILE_NAME,
)
