package com.mohamadrezalak.pianolaxpartem.core.piano

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import com.mohamadrezalak.pianolog.DiagnosticsLog
import com.mohamadrezalak.pianomidi.ConnectionCoordinator
import com.mohamadrezalak.pianomidi.DeviceTimestamp
import com.mohamadrezalak.pianomidi.InputEchoGuard
import com.mohamadrezalak.pianomidi.MidiDeviceCandidate
import com.mohamadrezalak.pianomidi.MidiMessage
import com.mohamadrezalak.pianomidi.MidiOut
import com.mohamadrezalak.pianomidi.MidiParser
import com.mohamadrezalak.pianomidi.MidiStats
import com.mohamadrezalak.pianomidi.PianoDeviceSelector
import com.mohamadrezalak.pianomusic.ConnectionState
import com.mohamadrezalak.pianomusic.ConnectionStatus
import com.mohamadrezalak.pianomusic.NoteInputHub
import com.mohamadrezalak.pianomusic.NoteOutput
import com.mohamadrezalak.pianomusic.NoteSource
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * اتصال به پیانو از راه MIDI روی USB (و بلوتوث).
 *
 * - **یک ترد مدیریت:** همهٔ کارهای open/close روی یک [HandlerThread] انجام می‌شود، پس هرگز دو
 *   openDevice هم‌زمان اجرا نمی‌شود و ترتیب درخواست‌ها حفظ می‌گردد.
 * - **ضدِ flapping:** [ConnectionCoordinator] اتصال را تا پایدار شدن دستگاه (~۳۰۰ms) عقب
 *   می‌اندازد و پاسخ‌های کهنه را با «شمارهٔ نسل» دور می‌ریزد.
 * - **timestamp:** اگر `onSend` زمان معتبر بدهد از همان استفاده می‌شود، وگرنه
 *   `System.nanoTime()`. زمان صفر یا خیلی قدیمی «نامعتبر» حساب می‌شود.
 * - **Active Sensing:** پیام 0xFE شمرده و نادیده گرفته می‌شود؛ تعدادش در عیب‌یابی دیده می‌شود.
 * - **لاگ غیرمسدودکننده:** نوشتن لاگ روی ترد جدا انجام می‌شود؛ ترد MIDI مسدود نمی‌شود.
 */
class PianoConnectionManager(
    context: Context,
    private val hub: NoteInputHub,
    private val log: DiagnosticsLog,
) : NoteOutput {
    private val midiManager: MidiManager? =
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) {
            context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        } else {
            null
        }

    /** ترد مدیریت: همهٔ open/close این‌جا اجرا می‌شوند. */
    private val ioThread = HandlerThread("piano-midi-io").apply { start() }
    private val ioHandler = Handler(ioThread.looper)

    /** ترد اصلی برای به‌روزرسانی وضعیت و UI. */
    private val mainHandler = Handler(Looper.getMainLooper())

    private val coordinator = ConnectionCoordinator()
    /** جلوگیری از ثبت نت‌هایی که خودمان به پیانو فرستادیم. */
    private val echoGuard = InputEchoGuard()

    private val _state = MutableStateFlow(
        ConnectionState(
            status = if (midiManager == null) ConnectionStatus.UNSUPPORTED else ConnectionStatus.DISCONNECTED
        )
    )
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _stats = MutableStateFlow(MidiStats())
    /** شمارنده‌های عیب‌یابی: بایت/پیام دریافتی، Active Sensing، زمان‌های نامعتبر. */
    val stats: StateFlow<MidiStats> = _stats.asStateFlow()

    private var started = false
    private var openDevice: MidiDevice? = null
    private var openPort: MidiOutputPort? = null
    private var openInputPort: MidiInputPort? = null
    private var activeParser: MidiParser? = null
    private var lastScore = 0
    private var initialScanDone = false
    private var forceImmediate = false

    private val bytesReceived = AtomicLong()
    private val messagesReceived = AtomicLong()
    private val activeSensingCount = AtomicLong()
    private val invalidTimestamps = AtomicLong()
    private val noteOnCount = AtomicLong()
    private val noteOffCount = AtomicLong()
    private val lastSendAt = AtomicLong(0L)

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            log.info(TAG, "MIDI device added: ${describe(device)}")
            val id = device.id
            val score = PianoDeviceSelector.score(toCandidate(device))
            val action = coordinator.onDeviceAdded(id, score, System.currentTimeMillis())
            when (action) {
                is ConnectionCoordinator.Action.WaitForStability -> {
                    ioHandler.postDelayed({ onStable(id) }, action.delayMs)
                }
                is ConnectionCoordinator.Action.ConnectNow -> connect(device, action.generation)
                ConnectionCoordinator.Action.None -> Unit
            }
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            log.info(TAG, "MIDI device removed: ${describe(device)}")
            val wasActive = coordinator.onDeviceRemoved(device.id)
            if (wasActive) {
                closeCurrent()
                publishDisconnected()
                // شاید دستگاه دیگری هنوز وصل است؛ پایدار شدنش را از نو بسنج.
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
            // overload با Handler در API 33 منسوخ شده و نسخهٔ Executor از 33 لازم است؛
            // چون minSdk = 23 است، عمداً روی همان overload با Handler می‌مانیم.
            @Suppress("DEPRECATION")
            manager.registerDeviceCallback(deviceCallback, mainHandler)
            log.info(TAG, "MIDI device callback registered")
        } catch (e: Throwable) {
            log.error(TAG, "Failed to register MIDI device callback", e)
            _state.update { it.copy(lastError = e.message ?: e.javaClass.simpleName) }
            return
        }
        scanExisting()
    }

    /** دکمهٔ «جست‌وجوی دوباره». */
    fun rescan() {
        if (midiManager == null) return
        val status = _state.value.status
        if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) return
        log.info(TAG, "Manual rescan requested")
        // درخواست دستی کاربر یعنی «همین حالا وصل شو»، نه ۳۰۰ms بعد.
        forceImmediate = true
        if (!started) start()
        val found = scanExisting()
        if (found == null) {
            _state.update { it.copy(scanFoundNothing = true) }
        }
    }

    /**
     * دستگاه‌های وصل‌شده را می‌گردد و بهترینشان را برمی‌گرداند.
     * اگر دستگاه مناسبی باشد، روند پایداری/اتصال را شروع می‌کند.
     */
    private fun scanExisting(): MidiDeviceInfo? {
        val manager = midiManager ?: return null
        return try {
            @Suppress("DEPRECATION")
            val infos = manager.devices ?: emptyArray()
            val chosen = PianoDeviceSelector.pickBest(infos.map(::toCandidate))
                ?: return null
            val info = infos.firstOrNull { it.id == chosen.id } ?: return null
            // اسکن اولیه (دستگاه از قبل وصل بود) نباید ۳۰۰ms صبر کند.
            val action = if (forceImmediate) {
                forceImmediate = false
                coordinator.onInitialScan(info.id)
            } else if (!initialScanDone) {
                initialScanDone = true
                coordinator.onInitialScan(info.id)
            } else {
                coordinator.onDeviceAdded(
                    info.id,
                    PianoDeviceSelector.score(chosen),
                    System.currentTimeMillis(),
                )
            }
            when (action) {
                is ConnectionCoordinator.Action.WaitForStability ->
                    ioHandler.postDelayed({ onStable(info.id) }, action.delayMs)
                is ConnectionCoordinator.Action.ConnectNow -> connect(info, action.generation)
                ConnectionCoordinator.Action.None -> Unit
            }
            info
        } catch (e: Throwable) {
            log.error(TAG, "Scanning MIDI devices failed", e)
            null
        }
    }

    /** مهلت پایداری تمام شد. */
    private fun onStable(deviceId: Int) {
        val action = coordinator.onStable(deviceId)
        if (action !is ConnectionCoordinator.Action.ConnectNow) return
        val manager = midiManager ?: return
        @Suppress("DEPRECATION")
        val info = manager.devices?.firstOrNull { it.id == deviceId } ?: run {
            coordinator.onConnectFailed(deviceId)
            return
        }
        connect(info, action.generation)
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

    private fun connect(info: MidiDeviceInfo, generation: Long) {
        val manager = midiManager ?: return
        lastScore = PianoDeviceSelector.score(toCandidate(info))
        _state.value = ConnectionState.connecting(deviceName(info))
        log.info(TAG, "Opening MIDI device (gen=$generation): ${describe(info)}")
        try {
            manager.openDevice(
                info,
                { device -> onDeviceOpened(info, device, generation) },
                ioHandler,
            )
        } catch (e: Throwable) {
            coordinator.onConnectFailed(info.id)
            fail("Could not open MIDI device", e)
        }
    }

    private fun onDeviceOpened(info: MidiDeviceInfo, device: MidiDevice?, generation: Long) {
        if (device == null) {
            coordinator.onConnectFailed(info.id)
            fail("openDevice returned null (device busy or unplugged)", null)
            return
        }
        if (!coordinator.isCurrent(generation)) {
            // در این فاصله قطع/تغییر شده؛ این پاسخ کهنه است.
            safeClose(null, device)
            log.info(TAG, "Discarded stale open result for ${describe(info)}")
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
            coordinator.onConnectFailed(info.id)
            fail("Could not open MIDI output port (busy?)", null)
            return
        }

        val parser = buildParser(port)
        activeParser = parser

        try {
            port.connect(receiverFor(parser))
        } catch (e: Throwable) {
            safeClose(port, device)
            coordinator.onConnectFailed(info.id)
            fail("Could not attach MIDI receiver", e)
            return
        }

        openDevice = device
        openPort = port
        // ورودی (برای فرستادن نت به پیانو). اگر باز نشود، ورودی MIDI همچنان کار می‌کند؛
        // شکست این مرحله هرگز اتصال را خراب نمی‌کند.
        openInputPort = try {
            device.openInputPort(0)
        } catch (e: Throwable) {
            log.warn(TAG, "openInputPort failed (sending disabled): ${e.message}")
            null
        }
        _outputAvailable.value = openInputPort != null

        coordinator.onConnected(info.id, lastScore, generation)
        _state.value = ConnectionState.connected(deviceName(info))
        log.info(TAG, "Piano connected: ${deviceName(info)}")
    }

    private fun buildParser(port: MidiOutputPort): MidiParser = MidiParser { message ->
        // پژواکِ چیزی که خودمان فرستادیم، ورودی کاربر نیست.
        // شمارنده و جزئیات در echoGuard نگه داشته می‌شود تا اگر نتی «گم» شد قابل ردیابی باشد.
        val echoed = when (message) {
            is MidiMessage.NoteOn -> echoGuard.isEcho(message.note, isOn = true)
            is MidiMessage.NoteOff -> echoGuard.isEcho(message.note, isOn = false)
            else -> false
        }
        if (echoed) {
            val count = echoGuard.swallowedCount()
            if (count == 1L || count % ECHO_LOG_EVERY == 0L) {
                log.info(TAG, echoGuard.describe() ?: "echo guard swallowed a message")
            }
            log.debugRateLimited(TAG, "Ignored echoed message: ${echoGuard.lastSwallowed()}")
            return@MidiParser
        }
        messagesReceived.incrementAndGet()
        if (message is MidiMessage.NoteOn) noteOnCount.incrementAndGet()
        if (message is MidiMessage.NoteOff) noteOffCount.incrementAndGet()
        when (message) {
            is MidiMessage.NoteOn -> hub.noteOn(
                NoteSource.PIANO,
                message.note,
                message.velocity,
                timestampNs = eventTimestampNs(),
            )
            is MidiMessage.NoteOff -> hub.noteOff(
                NoteSource.PIANO,
                message.note,
                timestampNs = eventTimestampNs(),
            )
            is MidiMessage.ControlChange ->
                if (message.controller == MidiMessage.CC_SUSTAIN) {
                    // بالای ۶۳ یعنی پدال پایین است (استاندارد MIDI: آستانهٔ ۶۴).
                    hub.setSustain(message.value >= 64, timestampNs = eventTimestampNs())
                }
            is MidiMessage.AllNotesOff -> hub.allNotesOff(timestampNs = eventTimestampNs())
            // ProgramChange و PitchBend فعلاً استفاده نمی‌شوند.
            else -> Unit
        }
        publishStats(port)
    }

    private fun receiverFor(parser: MidiParser) = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            bytesReceived.addAndGet(count.toLong())
            lastSendAt.set(System.currentTimeMillis())
            activeSensingCount.addAndGet(countActiveSensing(msg, offset, count))
            try {
                // «الان» یک بار خوانده می‌شود تا اعتبارسنجی و تصمیم روی یک لحظه باشند.
                val now = System.nanoTime()
                val ns = deviceTimestampNs(timestamp, now)
                if (ns != null) {
                    currentEventTimestampNs = ns
                } else {
                    // مهم: مقدار کهنه را نگه نمی‌داریم. اگر یک بافر زمان معتبر داشته باشد و
                    // بافر بعدی صفر بدهد، استفاده از زمان قبلی یعنی «زمان وهمی» برای نت‌های
                    // جدید. پس همان «الان» را می‌گذاریم.
                    currentEventTimestampNs = now
                    invalidTimestamps.incrementAndGet()
                    logTimestampRejection(timestamp, now)
                }
                parser.feed(msg, offset, count)
            } catch (e: Throwable) {
                log.error(TAG, "Failed to parse MIDI data", e)
            }
        }
    }

    // ------------------------------------------------------------------ timestamps

    /** مقدار معتبر برای شروع یک بافر (فقط داخل receiver به‌روز می‌شود). */
    @Volatile
    private var currentEventTimestampNs: Long? = null

    private fun eventTimestampNs(): Long = currentEventTimestampNs ?: System.nanoTime()

    /**
     * `MidiReceiver.onSend` در بعضی دستگاه‌های USB زمان را صفر می‌دهد و در بعضی مبدأ
     * ناشناخته دارد. سیاست کامل در [DeviceTimestamp] است؛ خلاصه: بازه **نسبی به `now`**
     * (۲ ثانیه عقب، ۵۰ میلی‌ثانیه جلو) است، نه یک بازهٔ مطلق.
     */
    private fun deviceTimestampNs(timestamp: Long, now: Long): Long? =
        if (DeviceTimestamp.isTrusted(timestamp, now)) timestamp else null

    /**
     * رد شدن زمان‌ها را کم‌حرف لاگ می‌کنیم (اولین بار، و هر [TIMESTAMP_LOG_EVERY] بار).
     * اگر زمانی کسی ببیند «نت‌ها دیر می‌آیند»، این خط نشان می‌دهد مقصر زمان دستگاه بوده یا نه.
     */
    private fun logTimestampRejection(timestamp: Long, now: Long) {
        val count = invalidTimestamps.get()
        if (count == 1L || count % TIMESTAMP_LOG_EVERY == 0L) {
            log.info(
                TAG,
                "Device timestamp rejected #$count: ${DeviceTimestamp.describe(timestamp, now)}",
            )
        }
    }

    private fun countActiveSensing(msg: ByteArray, offset: Int, count: Int): Long {
        var found = 0L
        val end = offset + count
        var i = offset
        while (i < end) {
            if ((msg[i].toInt() and 0xFF) == 0xFE) found++
            i++
        }
        return found
    }

    // ------------------------------------------------------------------ publish

    private var statsPublishedAt = 0L

    /** حداکثر ۴ بار در ثانیه به‌روزرسانی می‌شود تا حلقهٔ MIDI را کند نکند. */
    private fun publishStats(port: MidiOutputPort?) {
        val now = System.currentTimeMillis()
        if (now - statsPublishedAt < STATS_PUBLISH_INTERVAL_MS) return
        statsPublishedAt = now
        val snapshot = MidiStats(
            bytesReceived = bytesReceived.get(),
            messagesReceived = messagesReceived.get(),
            noteOn = noteOnCount.get(),
            noteOff = noteOffCount.get(),
            activeSensing = activeSensingCount.get(),
            invalidTimestamps = invalidTimestamps.get(),
            lastMessageAtMs = lastSendAt.get(),
            portOpen = port != null && openPort === port,
        )
        _stats.value = snapshot
    }

    // ------------------------------------------------------------------ MIDI Out

    private val _outputAvailable = MutableStateFlow(false)
    /** آیا می‌توان به پیانو نت فرستاد (پورت ورودی دستگاه باز است). */
    val outputAvailable: StateFlow<Boolean> = _outputAvailable.asStateFlow()

    private val _sentMessages = MutableStateFlow(0L)
    /** تعداد پیام‌هایی که به پیانو فرستاده شده (برای عیب‌یابی). */
    val sentMessages: StateFlow<Long> = _sentMessages.asStateFlow()

    /**
     * زدن نت روی پیانو (برای حالت «گوش بده»، هایلایت شنیدنی و تمرین راهنما).
     * روی ترد IO اجرا می‌شود؛ اگر پورت باز نباشد یا نوشتن خطا بدهد، بی‌صدا رد می‌شود
     * (فقط لاگ می‌شود) و هیچ‌وقت اپ را نمی‌اندازد.
     */
    fun playNoteOn(note: Int, velocity: Int = 100) {
        echoGuard.remember(note, isOn = true)
        send(MidiOut.noteOn(note, velocity))
    }

    fun playNoteOff(note: Int) {
        echoGuard.remember(note, isOn = false)
        send(MidiOut.noteOff(note))
    }

    // ------------------------------------------------------------------ NoteOutput

    /**
     * پیاده‌سازی [NoteOutput] روی پیانوی واقعی.
     *
     * این‌ها همان `playNoteOn`/`playNoteOff`/`sendAllNotesOff` هستند؛ نام مشترک فقط
     * اجازه می‌دهد [com.mohamadrezalak.pianomusic.OutputRouter] بدون دانستن مقصد،
     * همین متدها را صدا بزند.
     */
    override fun noteOn(note: Int, velocity: Int) {
        if (!MidiOut.isPlayableNote(note)) return
        playNoteOn(note, velocity)
    }

    override fun noteOff(note: Int) {
        if (!MidiOut.isPlayableNote(note)) return
        playNoteOff(note)
    }

    override fun sustain(on: Boolean) {
        // پدال در محافظ پژواک ثبت نمی‌شود: پژواک پدال به نت مربوط نیست و شمارهٔ نت
        // معتبر نمی‌گیرد؛ ثبتش با نشانگر مصنوعی فقط ابهام می‌سازد.
        send(MidiOut.sustain(on))
    }

    override fun allNotesOff() {
        sendAllNotesOff()
    }

    fun setProgram(program: Int) {
        send(MidiOut.programChange(program))
    }

    fun sendAllNotesOff() {
        MidiOut.panic().forEach(::send)
    }

    /** ارسال خام؛ فقط برای همین کلاس و تست. */
    internal fun send(message: ByteArray) {
        val port = openInputPort ?: return
        ioHandler.post {
            try {
                port.send(message, 0, message.size)
                _sentMessages.value = _sentMessages.value + 1
            } catch (e: Throwable) {
                log.warn(TAG, "Sending MIDI failed: ${e.message}")
            }
        }
    }

    /** به‌روزرسانی دستی شمارنده‌ها برای صفحهٔ عیب‌یابی. */
    fun refreshStats() {
        _stats.value = MidiStats(
            bytesReceived = bytesReceived.get(),
            messagesReceived = messagesReceived.get(),
            noteOn = noteOnCount.get(),
            noteOff = noteOffCount.get(),
            activeSensing = activeSensingCount.get(),
            invalidTimestamps = invalidTimestamps.get(),
            lastMessageAtMs = lastSendAt.get(),
            portOpen = openPort != null,
        )
    }

    private fun publishDisconnected() {
        refreshStats()
    }

    // ------------------------------------------------------------------ errors / cleanup

    private fun fail(reason: String, throwable: Throwable?) {
        log.error(TAG, reason, throwable)
        closeCurrent()
        _state.value = ConnectionState.failed(
            reason + (throwable?.message?.let { ": $it" } ?: "")
        )
    }

    private fun closeCurrent() {
        activeParser = null
        currentEventTimestampNs = null
        safeClose(openPort, openDevice)
        openPort = null
        openDevice = null
        try {
            openInputPort?.close()
        } catch (e: Throwable) {
            log.warn(TAG, "Closing MIDI input port failed: ${e.message}")
        }
        openInputPort = null
        _outputAvailable.value = false
        echoGuard.clear()
        hub.releaseAll(NoteSource.PIANO)
        hub.setSustain(false)
        refreshStats()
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

    private fun deviceName(info: MidiDeviceInfo): String {
        val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
        return if (name.isNullOrBlank()) "MIDI device #${info.id}" else name
    }

    private fun describe(info: MidiDeviceInfo): String =
        "id=${info.id} type=${info.type} outputs=${info.outputPortCount} inputs=${info.inputPortCount} name=${deviceName(info)}"

    /** اپ به پس‌زمینه رفت: اتصال آزاد می‌شود ولی رجیستری می‌ماند. */
    fun onAppBackgrounded() {
        ioHandler.post {
            if (coordinator.isConnected) {
                log.info(TAG, "App backgrounded: closing MIDI device")
                try {
                    openInputPort?.let { port -> MidiOut.panic().forEach { port.send(it, 0, it.size) } }
                } catch (e: Throwable) {
                    log.warn(TAG, "panic on background failed: ${e.message}")
                }
                coordinator.onDisconnected()
                closeCurrent()
                _state.value = ConnectionState(status = ConnectionStatus.DISCONNECTED)
            }
        }
    }

    /** اپ به پیش‌زمینه برگشت: دوباره وصل شو. */
    fun onAppForegrounded() {
        if (started) scanExisting()
    }

    fun shutdown() {
        try {
            @Suppress("DEPRECATION")
            if (started) midiManager?.unregisterDeviceCallback(deviceCallback)
        } catch (e: Throwable) {
            log.warn(TAG, "unregisterDeviceCallback failed: ${e.message}")
        }
        coordinator.reset()
        closeCurrent()
        ioThread.quitSafely()
    }

    private companion object {
        const val TAG = "PianoConnection"
        const val STATS_PUBLISH_INTERVAL_MS = 250L

        /** هر چند رد شدنِ زمان یک خط لاگ بنویسیم (اولین بار همیشه نوشته می‌شود). */
        const val TIMESTAMP_LOG_EVERY = 200L

        /** هر چند پژواکِ بلعیده‌شده یک خط لاگ بنویسیم (اولین بار همیشه نوشته می‌شود). */
        const val ECHO_LOG_EVERY = 50L

    }
}
