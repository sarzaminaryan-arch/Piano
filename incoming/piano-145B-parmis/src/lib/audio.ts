import { midiFreq } from "./music";

export interface PlayEvent {
  midis: number[];
  t: number; // seconds from start
  d: number; // duration
  v?: number; // velocity 0..1
  kind?: "piano" | "click";
}

class PianoEngine {
  ctx: AudioContext | null = null;
  master: GainNode | null = null;
  volume = 0.8;
  private buses = new Set<GainNode>();
  private waves = new Map<number, PeriodicWave>();

  ensure(): AudioContext | null {
    if (typeof window === "undefined") return null;
    if (!this.ctx) {
      const AC = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!AC) return null;
      this.ctx = new AC({ latencyHint: "interactive" });
      const comp = this.ctx.createDynamicsCompressor();
      comp.threshold.value = -14;
      comp.ratio.value = 4;
      this.master = this.ctx.createGain();
      this.master.gain.value = this.volume;
      this.master.connect(comp);
      comp.connect(this.ctx.destination);
    }
    if (this.ctx.state === "suspended") void this.ctx.resume();
    return this.ctx;
  }

  setVolume(v: number) {
    this.volume = v;
    if (this.master) this.master.gain.value = v;
  }

  private wave(partials: number) {
    let w = this.waves.get(partials);
    if (!w && this.ctx) {
      const real = new Float32Array(partials + 1);
      const imag = new Float32Array(partials + 1);
      for (let n = 1; n <= partials; n++) {
        // piano-like spectrum: strong fundamental, decaying upper partials
        imag[n] = (1 / Math.pow(n, 1.15)) * (n === 2 ? 1.1 : 1) * (n % 7 === 0 ? 0.3 : 1);
      }
      w = this.ctx.createPeriodicWave(real, imag);
      this.waves.set(partials, w);
    }
    return w!;
  }

  private bus(): GainNode | null {
    const ctx = this.ensure();
    if (!ctx || !this.master) return null;
    const b = ctx.createGain();
    b.connect(this.master);
    this.buses.add(b);
    return b;
  }

  private note(bus: GainNode, midi: number, when: number, dur: number, vel: number) {
    const ctx = this.ctx!;
    const f = midiFreq(midi);
    const partials = Math.max(4, Math.min(14, Math.floor(7000 / f)));
    const g = ctx.createGain();
    const filt = ctx.createBiquadFilter();
    filt.type = "lowpass";
    const bright = Math.min(9000, f * (4 + vel * 10));
    filt.frequency.setValueAtTime(bright, when);
    filt.frequency.setTargetAtTime(Math.max(f * 1.5, 500), when + 0.02, 0.6);
    filt.Q.value = 0.4;
    const peak = 0.32 * (0.35 + 0.65 * vel) * (midi < 40 ? 0.9 : 1);
    const decay = Math.max(1.2, 5 - (midi - 21) * 0.045); // seconds-ish
    g.gain.setValueAtTime(0.0001, when);
    g.gain.linearRampToValueAtTime(peak, when + 0.005);
    g.gain.setTargetAtTime(peak * 0.25, when + 0.005, 0.25);
    g.gain.setTargetAtTime(0, when + 0.3, decay / 3);
    const end = when + Math.max(0.15, dur);
    g.gain.setTargetAtTime(0, end, 0.09);
    const stopAt = end + 0.7;
    for (const detune of [-2, 2]) {
      const o = ctx.createOscillator();
      o.setPeriodicWave(this.wave(partials));
      o.frequency.value = f;
      o.detune.value = detune;
      const og = ctx.createGain();
      og.gain.value = 0.5;
      o.connect(og);
      og.connect(filt);
      o.start(when);
      o.stop(stopAt);
    }
    filt.connect(g);
    g.connect(bus);
  }

  private click(bus: GainNode, when: number, vel: number) {
    const ctx = this.ctx!;
    const o = ctx.createOscillator();
    const g = ctx.createGain();
    o.type = "triangle";
    o.frequency.setValueAtTime(1200, when);
    o.frequency.exponentialRampToValueAtTime(700, when + 0.05);
    g.gain.setValueAtTime(0.5 * vel, when);
    g.gain.exponentialRampToValueAtTime(0.001, when + 0.12);
    o.connect(g);
    g.connect(bus);
    o.start(when);
    o.stop(when + 0.15);
  }

  /** Immediate note (keyboard / MIDI feedback). Returns release function. */
  noteOn(midi: number, vel = 0.8): () => void {
    const bus = this.bus();
    if (!bus || !this.ctx) return () => {};
    const ctx = this.ctx;
    this.note(bus, midi, ctx.currentTime, 30, vel);
    // note() schedules the release at +30s; allow early release by fading bus
    return () => {
      bus.gain.setTargetAtTime(0, ctx.currentTime, 0.12);
      setTimeout(() => {
        try {
          bus.disconnect();
        } catch {}
        this.buses.delete(bus);
      }, 1200);
    };
  }

  play(events: PlayEvent[]): number {
    const bus = this.bus();
    if (!bus || !this.ctx) return 0;
    const start = this.ctx.currentTime + 0.06;
    let total = 0;
    for (const e of events) {
      for (const m of e.midis) {
        if (e.kind === "click") this.click(bus, start + e.t, e.v ?? 0.8);
        else this.note(bus, m, start + e.t, e.d, e.v ?? 0.8);
      }
      total = Math.max(total, e.t + e.d);
    }
    const dur = total + 0.8;
    setTimeout(() => {
      try {
        bus.disconnect();
      } catch {}
      this.buses.delete(bus);
    }, dur * 1000 + 800);
    return dur;
  }

  stopAll() {
    if (!this.ctx) return;
    for (const b of this.buses) {
      b.gain.setTargetAtTime(0, this.ctx.currentTime, 0.03);
      setTimeout(() => {
        try {
          b.disconnect();
        } catch {}
      }, 300);
    }
    this.buses.clear();
  }
}

export const piano = new PianoEngine();
