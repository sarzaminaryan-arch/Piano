/* Live input: microphone pitch detection (autocorrelation) and Web MIDI. */

export type Pitch = { freq: number; midi: number; clarity: number; cents: number };

export function freqToMidi(f: number): number {
  return 69 + 12 * Math.log2(f / 440);
}

/** Normalised autocorrelation (ACF2+) — reliable for single piano notes. */
export function detectPitch(buf: Float32Array, sampleRate: number): Pitch | null {
  const SIZE = buf.length;
  let rms = 0;
  for (let i = 0; i < SIZE; i++) rms += buf[i] * buf[i];
  rms = Math.sqrt(rms / SIZE);
  if (rms < 0.012) return null; // room tone / silence

  let bestOffset = -1;
  let bestCorrelation = 0;
  const minLag = Math.floor(sampleRate / 1400); // ~C8 ceiling
  const maxLag = Math.floor(sampleRate / 60); // ~A0 floor

  const normalize = (lag: number): number => {
    let c = 0;
    for (let i = 0; i < SIZE - lag; i++) c += buf[i] * buf[i + lag];
    let e = 0;
    for (let i = 0; i < SIZE - lag; i++) e += buf[i] * buf[i] + buf[i + lag] * buf[i + lag];
    return e > 0 ? (2 * c) / e : 0;
  };

  for (let lag = minLag; lag <= maxLag; lag++) {
    const corr = normalize(lag);
    if (corr > bestCorrelation) {
      bestCorrelation = corr;
      bestOffset = lag;
    }
  }
  if (bestOffset < 0 || bestCorrelation < 0.6) return null;

  // parabolic interpolation for sub-sample accuracy
  const c0 = normalize(bestOffset - 1);
  const c1 = normalize(bestOffset);
  const c2 = normalize(bestOffset + 1);
  const denom = c0 - 2 * c1 + c2;
  const shift = denom !== 0 ? (0.5 * (c0 - c2)) / denom : 0;
  const freq = sampleRate / (bestOffset + shift);
  if (!isFinite(freq) || freq < 40 || freq > 2200) return null;

  const exact = freqToMidi(freq);
  const midi = Math.round(exact);
  return { freq, midi, clarity: bestCorrelation, cents: Math.round((exact - midi) * 100) };
}

export class MicInput {
  private stream: MediaStream | null = null;
  private ac: AudioContext | null = null;
  private analyser: AnalyserNode | null = null;
  private buf: Float32Array<ArrayBuffer> = new Float32Array(0);
  private timer: ReturnType<typeof setInterval> | null = null;
  running = false;

  async start(onPitch: (p: Pitch | null) => void, intervalMs = 90): Promise<void> {
    if (this.running) return;
    if (!navigator.mediaDevices?.getUserMedia) throw new Error("unsupported");
    this.stream = await navigator.mediaDevices.getUserMedia({
      audio: { echoCancellation: false, noiseSuppression: false, autoGainControl: false },
    });
    const AC = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    this.ac = new AC();
    const src = this.ac.createMediaStreamSource(this.stream);
    this.analyser = this.ac.createAnalyser();
    this.analyser.fftSize = 2048;
    this.analyser.smoothingTimeConstant = 0;
    src.connect(this.analyser);
    this.buf = new Float32Array(this.analyser.fftSize);
    this.running = true;
    this.timer = setInterval(() => {
      if (!this.analyser) return;
      this.analyser.getFloatTimeDomainData(this.buf);
      onPitch(detectPitch(this.buf, this.ac?.sampleRate ?? 44100));
    }, intervalMs);
  }

  stop() {
    if (this.timer) clearInterval(this.timer);
    this.timer = null;
    this.stream?.getTracks().forEach((t) => t.stop());
    void this.ac?.close();
    this.stream = null;
    this.ac = null;
    this.analyser = null;
    this.running = false;
  }
}

export type MidiNote = { note: number; velocity: number; channel: number };

export class MidiInput {
  private access: MIDIAccess | null = null;
  private handler: ((n: MidiNote) => void) | null = null;

  async connect(onNote: (n: MidiNote) => void): Promise<string[]> {
    this.handler = onNote;
    const nav = navigator as Navigator & { requestMIDIAccess?: () => Promise<MIDIAccess> };
    if (!nav.requestMIDIAccess) throw new Error("unsupported");
    this.access = await nav.requestMIDIAccess({ sysex: false });
    const names: string[] = [];
    const attach = () => {
      this.detach();
      this.access?.inputs.forEach((input) => {
        const fn = (e: Event) => {
          const me = e as MIDIMessageEvent;
          const data = me.data;
          if (!data || data.length < 3) return;
          const status = data[0] & 0xf0;
          const channel = (data[0] & 0x0f) + 1;
          if (status === 0x90 && data[2] > 0) this.handler?.({ note: data[1], velocity: data[2] / 127, channel });
          else if (status === 0x80 || (status === 0x90 && data[2] === 0))
            this.handler?.({ note: data[1], velocity: 0, channel });
        };
        input.onmidimessage = fn;
        names.push(input.name ?? "MIDI input");
      });
      this.access?.inputs.forEach((input) => {
        if (input.name) names.push(input.name);
      });
    };
    attach();
    this.access.onstatechange = () => attach();
    return [...new Set(names)];
  }

  private detach() {
    this.access?.inputs.forEach((input) => {
      input.onmidimessage = null;
    });
  }

  disconnect() {
    this.detach();
    this.access?.inputs.forEach((input) => {
      input.onmidimessage = null;
    });
    this.access = null;
    this.handler = null;
  }
}
