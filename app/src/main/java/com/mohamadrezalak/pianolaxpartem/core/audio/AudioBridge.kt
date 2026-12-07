package com.mohamadrezalak.pianolaxpartem.core.audio

import com.mohamadrezalak.pianolaxpartem.core.piano.PianoConnectionManager
import com.mohamadrezalak.pianolaxpartem.core.settings.SettingsRepository
import com.mohamadrezalak.pianolog.DiagnosticsLog
import com.mohamadrezalak.pianoaudio.player.AudioEngine
import com.mohamadrezalak.pianomusic.ControlEvent
import com.mohamadrezalak.pianomusic.NoteInputHub
import com.mohamadrezalak.pianomusic.NoteSource
import com.mohamadrezalak.pianomusic.OutputRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * پل بین «نت‌هایی که اپ می‌داند» و «جایی که باید صدا بدهند».
 *
 * سه کار می‌کند و هیچ‌کدام را نمی‌شود در `AudioEngine` یا `PianoConnectionManager`
 * گذاشت، چون هر دو باید مستقل و تست‌پذیر بمانند:
 *
 * ۱. نت‌های کیبورد صفحه را به [OutputRouter] می‌دهد (روی پیانو اگر وصل است، وگرنه synth).
 * ۲. **صدای دوبل نمی‌سازد:** نت‌هایی که از پیانو می‌آیند به‌طور پیش‌فرض هیچ‌جا فرستاده
 *    نمی‌شوند، چون خودِ پیانو صدایش را درآورده است. فقط اگر کاربر تنظیم «پخش صدای
 *    synth هم‌زمان» را روشن کند، روی synth هم پخش می‌شوند.
 * ۳. وضعیت اتصال پیانو و تنظیمات را به روتر می‌رساند تا مسیر و بلندی درست بماند.
 *
 * پدال نگه‌دارنده هم از همین مسیر می‌رود: پدال پیانو (CC64) و پدال صفحه یک چیزند.
 */
class AudioBridge(
    private val hub: NoteInputHub,
    private val piano: PianoConnectionManager,
    private val audio: AudioEngine,
    private val settings: SettingsRepository,
    private val log: DiagnosticsLog,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val router = OutputRouter(piano = piano, synth = audio)

    private var audioStarted = false

    fun start() {
        // وضعیت اولیه: احتمالاً پیانو هنوز وصل نیست.
        router.setPianoState(
            connected = piano.state.value.isConnected,
            inputHealthy = piano.outputAvailable.value,
        )

        // هر تغییر اتصال یا سلامت پورت ورودی، مسیر را از نو می‌سنجد.
        piano.state
            .onEach { state ->
                val switched = router.setPianoState(
                    connected = state.isConnected,
                    inputHealthy = piano.outputAvailable.value,
                )
                if (switched) log.info(TAG, "Output route switched: ${router.lastSwitch}")
            }
            .launchIn(scope)

        piano.outputAvailable
            .onEach { healthy ->
                val switched = router.setPianoState(
                    connected = piano.state.value.isConnected,
                    inputHealthy = healthy,
                )
                if (switched) log.info(TAG, "Output route switched: ${router.lastSwitch}")
            }
            .launchIn(scope)

        // تنظیمات: بلندی و «پخش هم‌زمان».
        settings.settings
            .onEach { s ->
                audio.setVolume(s.synthVolume / 100f)
                val switched = router.setSynthDuplicatesPiano(s.playSynthAlongsidePiano)
                if (switched) log.info(TAG, "Output route switched: ${router.lastSwitch}")
            }
            .launchIn(scope)

        // نت‌های تولیدشده در اپ (کیبورد صفحه). نت‌های پیانو این‌جا به صدا نمی‌رسند
        // مگر حالت هم‌زمان‌پخش روشن باشد — همان کاری که shouldPlayFor انجام می‌دهد.
        hub.events
            .onEach { event ->
                if (event.source == NoteSource.MIC) return@onEach
                if (event.isOn) {
                    val shouldPlay = router.shouldPlayFor(event.source)
                    if (!shouldPlay) return@onEach
                    ensureAudioStarted()
                    router.noteOn(event.note, event.velocity, event.source)
                } else {
                    router.noteOff(event.note, event.source)
                }
            }
            .launchIn(scope)

        hub.controlEvents
            .onEach { event ->
                when (event) {
                    is ControlEvent.Sustain -> router.sustain(event.on)
                    is ControlEvent.AllNotesOff -> router.releaseAll()
                }
            }
            .launchIn(scope)
    }

    /**
     * synth فقط وقتی ساخته می‌شود که واقعاً لازم باشد.
     * ساخت `AudioTrack` بی‌دلیل باتری و فوکوس صدا می‌گیرد.
     */
    private fun ensureAudioStarted() {
        if (audioStarted) return
        audioStarted = true
        audio.start()
        audio.lastError?.let { message -> log.warn(TAG, "Audio engine reported: $message") }
        log.info(TAG, audio.describe())
    }

    /** اپ به پس‌زمینه رفت. */
    fun onBackground() {
        audio.onAppBackgrounded()
        audioStarted = false
    }

    /** اپ به پیش‌زمینه برگشت. */
    fun onForeground() {
        // صدا با اولین نت دوباره راه می‌افتد؛ این‌جا فقط مسیر را از نو می‌سنجیم.
        audio.onAppForegrounded()
        audioStarted = audio.isRunning
    }

    fun stop() {
        scope.cancel()
        audio.stop()
        audioStarted = false
    }

    private companion object {
        const val TAG = "AudioBridge"
    }
}
