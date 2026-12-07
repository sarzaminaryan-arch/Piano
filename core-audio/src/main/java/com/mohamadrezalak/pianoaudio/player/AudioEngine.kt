package com.mohamadrezalak.pianoaudio.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import com.mohamadrezalak.pianolog.DiagnosticsLog
import com.mohamadrezalak.pianoaudio.synth.Synth
import com.mohamadrezalak.pianomusic.NoteOutput
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * لایهٔ نازک روی `AudioTrack` — **هیچ منطق موسیقی ندارد**.
 *
 * وظیفه‌اش فقط این است: از [Synth] نمونه بگیرد و در `AudioTrack` بریزد، روی یک ترد
 * اختصاصی با اولویت صدا.
 *
 * ## تصمیم‌های مهم
 *
 * - **نرخ نمونه از دستگاه**: `AudioTrack.getNativeOutputSampleRate` (معمولاً ۴۸۰۰۰).
 *   هرگز ۴۴۱۰۰ فرض نمی‌شود. اگر مقدار نامعتبر بود، ۴۴۱۰۰ **با هشدار در لاگ**.
 * - **کم‌تأخیر** فقط `SDK_INT >= 26` (چون `PERFORMANCE_MODE_LOW_LATENCY` از ۲۶ آمده).
 * - **بدون تخصیص در حلقه**: دو بافر یک بار ساخته می‌شوند.
 * - **اولویت ترد صدا**: `Process.setThreadPriority(THREAD_PRIORITY_AUDIO)`.
 * - **underrun**: `getUnderrunCount` (API 24+) دوره‌ای در لاگ.
 * - **توقف بعد از سکوت** ([IdlePolicy]): مصالحهٔ مستند باتری در برابر چند میلی‌ثانیه
 *   تأخیر در اولین نت پس از سکوت طولانی.
 * - **شکست ساخت**: پیام فارسی در [lastError]، بدون کرش.
 * - **بدون بن‌بست**: ترد صدا هرگز روی `write` قفل نمی‌شود؛ قبل از هر توقف، `pause()`
 *   صدا زده می‌شود تا `write` مسدود برگردد.
 */
class AudioEngine(
    private val context: Context,
    private val log: DiagnosticsLog,
    initialVolume: Float = 1f,
) : NoteOutput {

    /** پیام فارسی خطا، اگر ساخت یا پخش شکست بخورد. */
    @Volatile
    var lastError: String? = null
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    /** مشخصات واقعی خروجی (نرخ، بافر، کم‌تأخیر). */
    @Volatile
    var spec: AudioOutputSpec? = null
        private set

    /** صدای synth؛ از تنظیمات می‌آید (۰..۱). */
    @Volatile
    var volume: Float = initialVolume.coerceIn(0f, 1f)
        private set

    /** بلندی را عوض می‌کند و همان لحظه روی `AudioTrack` اعمال می‌کند. */
    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        applyVolume()
    }

    private var synth: Synth? = null
    private var track: AudioTrack? = null
    private var thread: Thread? = null

    private val running = AtomicBoolean(false)

    /** خروجی متوقف است ولی زنده (پس‌زمینه یا سکوت طولانی). */
    private val idle = AtomicBoolean(false)

    private val trackReleased = AtomicBoolean(false)

    /** زمان آخرین صدای شنیده‌شده (میلی‌ثانیهٔ monotonic). */
    private val lastSoundAt = AtomicLong(0L)

    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null

    // ------------------------------------------------------------------ NoteOutput

    override fun noteOn(note: Int, velocity: Int) {
        ensureRunningForNote()
        synth?.noteOn(note, velocity)
    }

    override fun noteOff(note: Int) {
        synth?.noteOff(note)
    }

    override fun sustain(on: Boolean) {
        synth?.sustain(on)
    }

    override fun allNotesOff() {
        synth?.allNotesOff()
    }

    // ------------------------------------------------------------------ چرخهٔ عمر

    /**
     * ترد صدا و `AudioTrack` را می‌سازد. چند بار صدا زدن بی‌ضرر است.
     * اگر ساخت شکست بخورد، [lastError] پر می‌شود و اپ کرش نمی‌کند.
     */
    fun start() {
        if (running.get()) return

        val sdk = Build.VERSION.SDK_INT
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager = audio

        // نرخ نمونهٔ واقعی دستگاه؛ نه ۴۴۱۰۰ ثابت.
        val nativeRate = try {
            AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        } catch (e: Throwable) {
            log.warn(TAG, "getNativeOutputSampleRate failed: ${e.message}")
            0
        }
        val burst = try {
            audio?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 0
        } catch (e: Throwable) {
            0
        }
        val resolved = AudioOutputPolicy.resolve(nativeRate, burst, sdk)
        spec = resolved
        if (!resolved.sampleRateFromDevice) {
            log.warn(TAG, "Device reported invalid sample rate ($nativeRate); falling back to ${resolved.sampleRate}Hz")
        }

        val newSynth = Synth(sampleRate = resolved.sampleRate)
        synth = newSynth

        val minBufferBytes = try {
            AudioTrack.getMinBufferSize(
                resolved.sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        } catch (e: Throwable) {
            log.warn(TAG, "getMinBufferSize failed: ${e.message}")
            -1
        }

        // بافر بر حسب نمونه؛ حداکثر بین آنچه ما خواستیم و آنچه سیستم حداقل می‌داند.
        val frames = maxOf(
            resolved.bufferFrames,
            if (minBufferBytes > 0) minBufferBytes / (BYTES_PER_FRAME) else 0,
        )
        val bufferBytes = frames * BYTES_PER_FRAME

        val newTrack = try {
            buildTrack(resolved, bufferBytes)
        } catch (e: Throwable) {
            log.error(TAG, "Building AudioTrack failed", e)
            lastError = "صدای داخلی اپ راه نیفتاد (خطای ساخت AudioTrack). " +
                "اپ بدون صدا کار می‌کند؛ اگر پیانو وصل باشد صدا از پیانو می‌آید."
            synth = null
            return
        }
        if (newTrack == null) {
            lastError = "صدای داخلی اپ راه نیفتاد: دستگاه خروجی صدا در دسترس نیست."
            synth = null
            return
        }

        track = newTrack
        trackReleased.set(false)
        lastError = null
        running.set(true)
        idle.set(false)
        lastSoundAt.set(nowMs())

        // لاگ خوانا برای عیب‌یابی آینده.
        log.info(
            TAG,
            "AudioTrack ready: rate=${resolved.sampleRate}Hz (fromDevice=${resolved.sampleRateFromDevice}) " +
                "buffer=$frames frames (${oneDecimal(resolved.bufferMs)}ms) " +
                "lowLatency=${resolved.lowLatency} sdk=$sdk",
        )

        applyVolume()
        requestAudioFocus()

        val worker = Thread({ audioLoop(frames) }, "piano-audio")
        worker.isDaemon = true
        thread = worker
        worker.start()
        isRunning = true
    }

    private fun buildTrack(resolved: AudioOutputSpec, bufferBytes: Int): AudioTrack? {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(resolved.sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()

        val builder = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)

        // PERFORMANCE_MODE_LOW_LATENCY از API 26 آمده است.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
        }

        return try {
            builder.build()
        } catch (e: Throwable) {
            // بعضی دستگاه‌ها با حالت کم‌تأخیر سازگار نیستند؛ بدون آن تلاش دوباره.
            log.warn(TAG, "Low-latency AudioTrack rejected, retrying default: ${e.message}")
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }
    }

    private fun audioLoop(frames: Int) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val localTrack = track ?: return
        val localSynth = synth ?: return

        // دو بافر آماده — هیچ تخصیصی در حلقه نیست.
        val bufferA = ShortArray(frames * Synth.CHANNELS)
        val bufferB = ShortArray(frames * Synth.CHANNELS)
        var useA = true

        if (!play(localTrack)) {
            lastError = "پخش صدا شروع نشد (خطای AudioTrack)."
            return
        }

        var lastUnderrunCheck = 0L

        while (running.get()) {
            if (idle.get()) {
                // خروجی متوقف است؛ بدون تولید نمونه، با تأخیر کم می‌خوابیم.
                sleepSafely(IDLE_SLEEP_MS)
                continue
            }

            val buffer = if (useA) bufferA else bufferB
            useA = !useA
            localSynth.render(buffer, frames)

            val written = try {
                localTrack.write(buffer, 0, buffer.size)
            } catch (e: Throwable) {
                if (running.get()) log.error(TAG, "AudioTrack.write failed", e)
                break
            }
            if (written < 0) {
                if (running.get()) log.error(TAG, "AudioTrack.write returned $written")
                break
            }
            if (!running.get()) break

            val now = nowMs()

            // ردیابی سکوت برای صرفه‌جویی باتری.
            if (localSynth.isSilent()) {
                if (IdlePolicy.shouldStop(hasSound = false, silentForMs = now - lastSoundAt.get())) {
                    enterIdle(localTrack)
                }
            } else {
                lastSoundAt.set(now)
            }

            // underrun هر ۲ ثانیه (API 24+، با محافظ نسخه).
            if (AudioOutputPolicy.supportsUnderrunCount(Build.VERSION.SDK_INT) &&
                now - lastUnderrunCheck > UNDERRUN_LOG_INTERVAL_MS
            ) {
                lastUnderrunCheck = now
                logUnderrun(localTrack)
            }
        }

        // پایان ترد: track در stop() یا enterIdle آزاد می‌شود؛ این‌جا فقط صدا را می‌بندیم.
        try {
            localTrack.stop()
        } catch (e: Throwable) {
            // track ممکن است قبلاً آزاد شده باشد.
        }
        isRunning = false
    }

    private fun play(localTrack: AudioTrack): Boolean = try {
        localTrack.play()
        true
    } catch (e: Throwable) {
        log.error(TAG, "AudioTrack.play() failed", e)
        false
    }

    /**
     * توقف بعد از سکوت طولانی.
     *
     * `pause()` قبل از هر چیز صدا زده می‌شود تا اگر ترد صدا داخل `write` مسدود است،
     * آزاد شود — وگرنه `idle` شدن یعنی ترد تا ابد در `write` می‌ماند.
     */
    private fun enterIdle(localTrack: AudioTrack) {
        idle.set(true)
        try {
            localTrack.pause()
            localTrack.flush()
            log.debugRateLimited(
                TAG,
                "Audio output paused after ${IdlePolicy.IDLE_AFTER_MS}ms of silence " +
                    "(battery vs. a few ms of extra latency on the next note)",
            )
        } catch (e: Throwable) {
            log.warn(TAG, "Pausing AudioTrack failed: ${e.message}")
        }
        lastSoundAt.set(nowMs())
    }

    /** با اولین نت بعد از سکوت، خروجی از نو راه می‌افتد. */
    private fun ensureRunningForNote() {
        lastSoundAt.set(nowMs())
        if (!running.get()) return
        if (!idle.getAndSet(false)) return
        val localTrack = track ?: return
        // ترتیب مهم: اول idle را برداریم (شد)، بعد play کنیم تا حلقه دوباره بنویسد.
        if (!play(localTrack)) {
            log.warn(TAG, "Could not resume AudioTrack after idle")
            idle.set(true)
            return
        }
        log.debugRateLimited(TAG, "Audio output resumed by first note")
    }

    private fun logUnderrun(localTrack: AudioTrack) {
        try {
            val underruns = localTrack.underrunCount
            val s = spec
            log.info(
                TAG,
                "Audio underrun count=$underruns rate=${s?.sampleRate}Hz buffer=${s?.bufferFrames} frames",
            )
        } catch (e: Throwable) {
            log.debugRateLimited(TAG, "getUnderrunCount failed: ${e.message}")
        }
    }

    private fun applyVolume() {
        try {
            track?.setVolume(volume)
        } catch (e: Throwable) {
            log.warn(TAG, "setVolume failed: ${e.message}")
        }
    }

    // ------------------------------------------------------------------ فوکوس صدا

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setOnAudioFocusChangeListener { change -> onFocusChange(mapFocus(change)) }
                    .build()
                focusRequest = request
                manager.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    { change -> onFocusChange(mapFocus(change)) },
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN,
                )
            }
        } catch (e: Throwable) {
            log.warn(TAG, "requestAudioFocus failed: ${e.message}")
        }
    }

    /** ducking نداریم: هر نوع از دست دادن فوکوس یعنی «همهٔ نت‌ها خاموش». */
    private fun onFocusChange(event: AudioFocusEvent) {
        when (AudioFocus.actionFor(event, currentlyPlaying = isRunning && !idle.get())) {
            AudioFocusAction.SILENCE -> {
                synth?.allNotesOff()
                log.info(TAG, "Audio focus lost ($event): all notes off")
            }
            AudioFocusAction.RESUME, AudioFocusAction.NONE -> Unit
        }
    }

    private fun mapFocus(change: Int): AudioFocusEvent = when (change) {
        AudioManager.AUDIOFOCUS_GAIN -> AudioFocusEvent.GAINED
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> AudioFocusEvent.LOSS_TRANSIENT_CAN_DUCK
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> AudioFocusEvent.LOSS_TRANSIENT
        else -> AudioFocusEvent.LOSS
    }

    /**
     * اپ به پس‌زمینه رفت: **صدا فوراً قطع و خروجی آزاد می‌شود**.
     *
     * چرا کامل آزاد و نه فقط pause: نگه داشتن `AudioTrack` در پس‌زمینه باتری می‌خورد و
     * بعضی گوشی‌ها اپ را «مصرف‌کنندهٔ صدا» می‌شناسند. در بازگشت [start] از نو صدا زده
     * می‌شود — همان رفتاری که برای پورت MIDI داریم.
     */
    fun onAppBackgrounded() {
        synth?.allNotesOff()
        idle.set(true)
        stop()
        log.info(TAG, "App backgrounded: audio engine released")
    }

    /** اپ به پیش‌زمینه برگشت. */
    fun onAppForegrounded() {
        if (!running.get()) start() else idle.set(false)
    }

    /** کاملاً متوقف و منابع آزاد. چند بار صدا زدن بی‌ضرر است. */
    fun stop() {
        val wasRunning = running.getAndSet(false)
        idle.set(true)

        // مهم: قبل از join، track را pause می‌کنیم تا اگر ترد صدا داخل write مسدود
        // است آزاد شود. بدون این، join تا ابد صبر می‌کند.
        try {
            track?.pause()
        } catch (e: Throwable) {
            // بی‌اهمیت؛ اگر track معتبر نیست یعنی ترد هم مسدود نیست.
        }

        thread?.let { worker ->
            if (worker.isAlive && worker != Thread.currentThread()) {
                try {
                    worker.join(THREAD_JOIN_TIMEOUT_MS)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            }
        }
        thread = null

        releaseTrack()
        synth = null
        isRunning = false
        abandonAudioFocus()
        if (wasRunning) log.info(TAG, "Audio engine stopped")
    }

    private fun releaseTrack() {
        if (!trackReleased.compareAndSet(false, true)) {
            track = null
            return
        }
        val local = track ?: return
        track = null
        try {
            local.stop()
        } catch (e: Throwable) {
            // اگر هرگز play نشده باشد، stop استثنا می‌دهد؛ بی‌اهمیت.
        }
        try {
            local.release()
        } catch (e: Throwable) {
            log.warn(TAG, "Releasing AudioTrack failed: ${e.message}")
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(null)
            }
        } catch (e: Throwable) {
            log.warn(TAG, "abandonAudioFocus failed: ${e.message}")
        }
        focusRequest = null
    }

    // ------------------------------------------------------------------ وضعیت

    /** آیا هیچ صدایی پخش نمی‌شود؟ */
    fun isSilent(): Boolean = synth?.isSilent() ?: true

    fun activeVoiceCount(): Int = synth?.activeVoiceCount() ?: 0

    fun noteOnCount(): Long = synth?.noteOnCount ?: 0L

    /** آیا خروجی الان به‌خاطر سکوت متوقف شده؟ */
    fun isIdle(): Boolean = idle.get()

    /** اطلاعات خوانا برای لاگ عیب‌یابی. */
    fun describe(): String {
        val s = spec ?: return "audio: not started"
        return "audio: ${s.sampleRate}Hz buffer=${s.bufferFrames}f (${oneDecimal(s.bufferMs)}ms) " +
            "lowLatency=${s.lowLatency} voices=${activeVoiceCount()} running=$isRunning idle=${isIdle()}"
    }

    private fun nowMs(): Long = System.nanoTime() / 1_000_000

    private fun oneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

    private fun sleepSafely(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private companion object {
        const val TAG = "PianoAudio"

        /** ۲ نمونه × ۲ بایت (۱۶ بیت). */
        const val BYTES_PER_FRAME = 4

        const val UNDERRUN_LOG_INTERVAL_MS = 2_000L
        const val THREAD_JOIN_TIMEOUT_MS = 400L
        const val IDLE_SLEEP_MS = 100L
    }
}
