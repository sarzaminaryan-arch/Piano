/* A playable piano built from additive partials — no samples, works offline. */
import { midiToFreq } from "./music";

let ctx: AudioContext | null = null;
let master: GainNode | null = null;
let volume = 0.7;

export function getCtx(): AudioContext | null {
  if (typeof window === "undefined") return null;
  const AC = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
  if (!AC) return null;
  if (!ctx) {
    ctx = new AC();
    master = ctx.createGain();
    master.gain.value = volume;
    // a gentle shelf keeps the low partials from crowding the mix
    const shelf = ctx.createBiquadFilter();
    shelf.type = "highshelf";
    shelf.frequency.value = 6000;
    shelf.gain.value = -6;
    master.connect(shelf);
    shelf.connect(ctx.destination);
  }
  if (ctx.state === "suspended") void ctx.resume();
  return ctx;
}

export function setVolume(v: number) {
  volume = Math.max(0, Math.min(1, v));
  if (master && ctx) master.gain.setTargetAtTime(volume, ctx.currentTime, 0.02);
}

export function getVolume() {
  return volume;
}

type VoiceOpts = { duration?: number; gain?: number; when?: number; bright?: number };

export function playNote(midi: number, opts: VoiceOpts = {}) {
  const ac = getCtx();
  if (!ac || !master) return;
  const {
    duration = 1.7,
    gain = 0.42,
    when = 0,
    bright = 1,
  } = opts;
  const t0 = ac.currentTime + when;
  const f = midiToFreq(midi);

  const env = ac.createGain();
  env.gain.setValueAtTime(0.0001, t0);
  env.gain.exponentialRampToValueAtTime(gain, t0 + 0.006);
  // piano-like decay: fast initial drop, then a long tail
  env.gain.exponentialRampToValueAtTime(gain * 0.32, t0 + 0.35);
  env.gain.exponentialRampToValueAtTime(0.0001, t0 + duration);

  const lp = ac.createBiquadFilter();
  lp.type = "lowpass";
  const cutoff = Math.min(12000, 1400 + f * 6 * bright);
  lp.frequency.setValueAtTime(cutoff, t0);
  lp.frequency.exponentialRampToValueAtTime(Math.max(700, cutoff * 0.35), t0 + duration);

  env.connect(lp);
  lp.connect(master);

  const B = 0.00035; // inharmonicity of a real string
  const partials = Math.min(7, Math.max(3, Math.round(9000 / f)));
  for (let n = 1; n <= partials; n++) {
    const osc = ac.createOscillator();
    osc.type = "sine";
    osc.frequency.value = f * n * Math.sqrt(1 + B * n * n);
    const amp = gain / Math.pow(n, 1.45) * (n % 2 === 1 ? 1 : 0.72);
    const g = ac.createGain();
    g.gain.setValueAtTime(0, t0);
    // higher partials die away faster, like a felt hammer striking string
    const partialLife = duration / (1 + (n - 1) * 0.55);
    g.gain.linearRampToValueAtTime(amp, t0 + 0.004);
    g.gain.exponentialRampToValueAtTime(0.0001, t0 + Math.max(0.18, partialLife));
    osc.connect(g);
    g.connect(env);
    osc.start(t0);
    osc.stop(t0 + duration + 0.05);
  }

  // hammer transient
  const noiseLen = Math.floor(ac.sampleRate * 0.012);
  const buf = ac.createBuffer(1, noiseLen, ac.sampleRate);
  const data = buf.getChannelData(0);
  for (let i = 0; i < noiseLen; i++) {
    data[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / noiseLen, 2.5);
  }
  const src = ac.createBufferSource();
  src.buffer = buf;
  const ng = ac.createGain();
  ng.gain.value = 0.05 * gain;
  const hp = ac.createBiquadFilter();
  hp.type = "bandpass";
  hp.frequency.value = Math.min(9000, f * 3);
  hp.Q.value = 0.8;
  src.connect(hp);
  hp.connect(ng);
  ng.connect(master);
  src.start(t0);
}

export function playChord(midis: number[], opts: VoiceOpts = {}) {
  midis.forEach((m, i) => playNote(m, { ...opts, when: (opts.when ?? 0) + i * 0.012 }));
}

/** Sequential phrase; step in seconds. */
export function playSequence(midis: number[], step = 0.55, opts: VoiceOpts = {}) {
  midis.forEach((m, i) => playNote(m, { duration: step * 1.6, ...opts, when: (opts.when ?? 0) + i * step }));
}

/** The two-note gesture used for interval drills. */
export function playIntervalPair(a: number, b: number, opts: VoiceOpts = {}) {
  playNote(a, { duration: 1.5, ...opts });
  playNote(b, { duration: 1.8, ...opts, when: (opts.when ?? 0) + 0.75 });
}

export function unlockAudio() {
  getCtx();
}
