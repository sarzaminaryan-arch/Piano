package com.mohamadrezalak.pianolaxpartem.feature.piano

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.log.DiagnosticsLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ConnectionStatus { UNSUPPORTED, DISCONNECTED, CONNECTING, CONNECTED }

@StringRes
fun ConnectionStatus.labelRes(): Int = when (this) {
    ConnectionStatus.UNSUPPORTED -> R.string.piano_status_unsupported
    ConnectionStatus.DISCONNECTED -> R.string.piano_status_disconnected
    ConnectionStatus.CONNECTING -> R.string.piano_status_connecting
    ConnectionStatus.CONNECTED -> R.string.piano_status_connected
}

data class PianoConnectionState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val deviceName: String? = null,
    val lastError: String? = null,
    /** بعد از «جست‌وجوی دوباره» اگر دستگاهی پیدا نشد true می‌شود. */
    val scanFoundNothing: Boolean = false,
)

/**
 * اتصال به پیانو از راه MIDI روی USB (و بلوتوث).
 *
 * - با شروع برنامه دستگاه‌های وصل‌شده را می‌یابد و به وصل/قطع شدن بعدی هم گوش می‌دهد؛
 *   کشیدن کابل و دوباره وصل کردن خودکار دوباره متصل می‌شود.
 * - همهٔ تغییر وضعیت‌ها روی نخ اصلی انجام می‌شود (Handler اصلی به سیستم داده شده)،
 *   فقط دریافت بایت‌های MIDI روی نخ مخصوص MIDI است که فقط به [NoteInputHub] می‌نویسد.
 * - این کلاس در سطح برنامه یک نمونه دارد و با بستن صفحه‌ها بسته نمی‌شود.
 */
class PianoConnectionManager(
    context: Context,
    private val hub: NoteInputHub,
    private val log: DiagnosticsLog,
) {
    private val midiManager: MidiManager? =
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) {
            context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        } else {
            null
        }

    private val handler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        PianoConnectionState(
            status = if (midiManager == null) ConnectionStatus.UNSUPPORTED else ConnectionStatus.DISCONNECTED
        )
    )
    val state: StateFlow<PianoConnectionState> = _state.asStateFlow()

    private var started = false
    private var activeDeviceId: Int? = null
    private var openDevice: MidiDevice? = null
    private var openPort: MidiOutputPort? = null
    private var timeoutRunnable: Runnable? = null
    private var activeScore = 0

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            log.info(TAG, "MIDI device added: ${describe(device)}")
            // بهترین دستگاه را دوباره حساب می‌کنیم؛ اگر از دستگاه فعلی بهتر بود، عوض می‌کنیم.
            val best = scanExisting() ?: return
            val currentId = activeDeviceId
            if (currentId == null || best.id == currentId) {
                connect(best)
                return
            }
            if (PianoDeviceSelector.score(toCandidate(best)) > activeScore) {
                log.info(TAG, "Switching to a better MIDI device: ${describe(best)}")
                closeCurrent()
                connect(best)
            }
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            log.info(TAG, "MIDI device removed: ${describe(device)}")
            if (device.id == activeDeviceId) {
                closeCurrent()
                _state.value = PianoConnectionState(status = ConnectionStatus.DISCONNECTED)
                // اگر دستگاه دیگری وصل است به آن وصل شو.
                scanExisting()
            }
        }
    }

    /** در شروع برنامه یک بار صدا زده می‌شود. چند بار صدا زدن مشکلی ایجاد نمی‌کند. */
    fun start() {
        val manager = midiManager
        if (manager == null) {
            log.warn(TAG, "MIDI is not supported on this device")
            return
        }
        if (started) return
        started = true
        try {
            manager.registerDeviceCallback(deviceCallback, handler)
            log.info(TAG, "MIDI device callback registered")
        } catch (e: Throwable) {
            log.error(TAG, "Failed to register MIDI device callback", e)
            _state.update { it.copy(lastError = e.message ?: e.javaClass.simpleName) }
            return
        }
        scanExisting()
    }

    /** دکمهٔ «جست‌وجوی دوباره». فقط از نخ اصلی صدا زده شود. */
    fun rescan() {
        if (midiManager == null) return
        val status = _state.value.status
        if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) return
        log.info(TAG, "Manual rescan requested")
        if (!started) start()
        val found = scanExisting()
        if (found == null) {
            _state.update { it.copy(scanFoundNothing = true) }
        }
    }

    /**
     * دستگاه‌های وصل‌شده را می‌گردد و بهترینشان را برمی‌گرداند (بدون اتصال).
     * اگر دستگاه مناسبی باشد و هنوز به چیزی وصل نیستیم، خودش اتصال را شروع می‌کند.
     */
    private fun scanExisting(): MidiDeviceInfo? {
        val manager = midiManager ?: return null
        return try {
            @Suppress("DEPRECATION")
            val infos = manager.devices ?: emptyArray()
            val best = PianoDeviceSelector.pickBest(infos.map(::toCandidate))?.let { chosen ->
                infos.firstOrNull { it.id == chosen.id }
            }
            if (best != null && activeDeviceId == null) connect(best)
            best
        } catch (e: Throwable) {
            log.error(TAG, "Scanning MIDI devices failed", e)
            null
        }
    }

    private fun toCandidate(info: MidiDeviceInfo): MidiDeviceCandidate {
        val properties = info.properties
        return MidiDeviceCandidate(
            id = info.id,
            name = properties.getString(MidiDeviceInfo.PROPERTY_NAME),
            manufacturer = properties.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER),
            type = info.type,
            outputPortCount = info.outputPortCount,
        )
    }

    private fun connect(info: MidiDeviceInfo) {
        val manager = midiManager ?: return
        if (!PianoDeviceSelector.isUsable(toCandidate(info))) return
        if (activeDeviceId != null) return // قبلاً به یک دستگاه وصل (یا در حال اتصال) هستیم

        activeDeviceId = info.id
        activeScore = PianoDeviceSelector.score(toCandidate(info))
        _state.value = PianoConnectionState(
            status = ConnectionStatus.CONNECTING,
            deviceName = deviceName(info),
        )
        log.info(TAG, "Opening MIDI device: ${describe(info)}")
        scheduleTimeout(info.id)
        try {
            manager.openDevice(
                info,
                MidiManager.OnDeviceOpenedListener { device -> onDeviceOpened(info, device) },
                handler,
            )
        } catch (e: Throwable) {
            fail("Could not open MIDI device", e)
        }
    }

    private fun onDeviceOpened(info: MidiDeviceInfo, device: MidiDevice?) {
        cancelTimeout()
        if (activeDeviceId != info.id) {
            // در این فاصله کابل کشیده شده یا مهلت تمام شده است.
            safeClose(null, device)
            return
        }
        if (device == null) {
            fail("openDevice returned null (device busy or unplugged)", null)
            return
        }
        val port: MidiOutputPort? = try {
            device.openOutputPort(0)
        } catch (e: Throwable) {
            log.error(TAG, "openOutputPort failed", e)
            null
        }
        if (port == null) {
            safeClose(null, device)
            fail("Could not open MIDI output port (busy?)", null)
            return
        }

        val parser = MidiParser { message ->
            when (message) {
                is MidiMessage.NoteOn -> hub.noteOn(NoteSource.PIANO, message.note, message.velocity)
                is MidiMessage.NoteOff -> hub.noteOff(NoteSource.PIANO, message.note)
                is MidiMessage.ControlChange ->
                    if (message.controller == MidiMessage.CC_SUSTAIN) {
                        // بالای ۶۳ یعنی پدال پایین است (استاندارد MIDI: آستانهٔ ۶۴).
                        hub.setSustain(message.value >= 64)
                    }
                is MidiMessage.AllNotesOff -> hub.allNotesOff()
                // ProgramChange و PitchBend فعلاً استفاده نمی‌شوند.
                else -> Unit
            }
        }
        val receiver = object : MidiReceiver() {
            override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                try {
                    parser.feed(msg, offset, count)
                } catch (e: Throwable) {
                    log.error(TAG, "Failed to parse MIDI data", e)
                }
            }
        }
        try {
            port.connect(receiver)
        } catch (e: Throwable) {
            safeClose(port, device)
            fail("Could not attach MIDI receiver", e)
            return
        }

        openDevice = device
        openPort = port
        _state.value = PianoConnectionState(
            status = ConnectionStatus.CONNECTED,
            deviceName = deviceName(info),
        )
        log.info(TAG, "Piano connected: ${deviceName(info)}")
    }

    private fun fail(reason: String, throwable: Throwable?) {
        log.error(TAG, reason, throwable)
        closeCurrent()
        _state.value = PianoConnectionState(
            status = ConnectionStatus.DISCONNECTED,
            lastError = reason + (throwable?.message?.let { ": $it" } ?: ""),
        )
    }

    private fun closeCurrent() {
        cancelTimeout()
        safeClose(openPort, openDevice)
        openPort = null
        openDevice = null
        activeDeviceId = null
        activeScore = 0
        hub.releaseAll(NoteSource.PIANO)
        hub.setSustain(false)
    }

    private fun safeClose(port: MidiOutputPort?, device: MidiDevice?) {
        try {
            port?.close()
        } catch (e: Throwable) {
            log.warn(TAG, "Closing MIDI port failed: ${e.message}")
        }
        try {
            device?.close()
        } catch (e: Throwable) {
            log.warn(TAG, "Closing MIDI device failed: ${e.message}")
        }
    }

    private fun scheduleTimeout(deviceId: Int) {
        cancelTimeout()
        val runnable = Runnable {
            if (activeDeviceId == deviceId && _state.value.status == ConnectionStatus.CONNECTING) {
                fail("Timed out while opening the MIDI device", null)
            }
        }
        timeoutRunnable = runnable
        handler.postDelayed(runnable, CONNECT_TIMEOUT_MS)
    }

    private fun cancelTimeout() {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    private fun deviceName(info: MidiDeviceInfo): String {
        val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
        return if (name.isNullOrBlank()) "MIDI device #${info.id}" else name
    }

    private fun describe(info: MidiDeviceInfo): String =
        "id=${info.id} type=${info.type} outputs=${info.outputPortCount} name=${deviceName(info)}"

    private companion object {
        const val TAG = "PianoConnection"
        const val CONNECT_TIMEOUT_MS = 8000L
    }
}
