"use client";
import { useCallback, useEffect, useRef, useState } from "react";
import { freqToMidi } from "./music";
import { rms, yin } from "./pitch";

export type InputSource = "screen" | "midi" | "mic";
export type InputStatus = "idle" | "requesting" | "ready" | "denied" | "unsupported" | "nodevice";

export interface InputHandlers {
  onNoteOn?: (midi: number, vel: number) => void;
  onNoteOff?: (midi: number) => void;
}

export interface InputState {
  status: InputStatus;
  devices: string[];
  level: number;
  freq: number | null;
  cents: number | null;
  midi: number | null;
}

/** MIDI (USB / Bluetooth) and microphone note input. "screen" = no hardware. */
export function usePianoInput(source: InputSource, handlers: InputHandlers, enabled = true) {
  const hRef = useRef(handlers);
  useEffect(() => {
    hRef.current = handlers;
  });
  const [state, setState] = useState<InputState>({
    status: "idle",
    devices: [],
    level: 0,
    freq: null,
    cents: null,
    midi: null,
  });

  const patch = useCallback((p: Partial<InputState>) => setState((s) => ({ ...s, ...p })), []);

  // MIDI
  useEffect(() => {
    if (!enabled || source !== "midi") return;
    let cancelled = false;
    let access: MIDIAccess | null = null;
    const onMsg = (e: MIDIMessageEvent) => {
      const data = e.data;
      if (!data || data.length < 2) return;
      const cmd = data[0] & 0xf0;
      const note = data[1];
      const vel = data[2] ?? 0;
      if (cmd === 0x90 && vel > 0) {
        hRef.current.onNoteOn?.(note, vel / 127);
        setState((s) => ({ ...s, midi: note }));
      } else if (cmd === 0x80 || (cmd === 0x90 && vel === 0)) hRef.current.onNoteOff?.(note);
    };
    const bind = () => {
      if (!access) return;
      const names: string[] = [];
      access.inputs.forEach((inp) => {
        inp.onmidimessage = onMsg;
        names.push(inp.name || "MIDI");
      });
      setState((s) => ({ ...s, devices: names, status: names.length ? "ready" : "nodevice" }));
    };
    if (!navigator.requestMIDIAccess) {
      queueMicrotask(() => patch({ status: "unsupported" }));
      return;
    }
    queueMicrotask(() => patch({ status: "requesting" }));
    navigator
      .requestMIDIAccess({ sysex: false })
      .then((a) => {
        if (cancelled) return;
        access = a;
        a.onstatechange = bind;
        bind();
      })
      .catch(() => !cancelled && patch({ status: "denied" }));
    return () => {
      cancelled = true;
      if (access) {
        access.inputs.forEach((i) => (i.onmidimessage = null));
        access.onstatechange = null;
      }
    };
  }, [source, enabled, patch]);

  // Microphone (monophonic YIN)
  useEffect(() => {
    if (!enabled || source !== "mic") return;
    if (!navigator.mediaDevices?.getUserMedia) {
      queueMicrotask(() => patch({ status: "unsupported" }));
      return;
    }
    let cancelled = false;
    let stream: MediaStream | null = null;
    let ctx: AudioContext | null = null;
    let timer: ReturnType<typeof setInterval> | null = null;
    queueMicrotask(() => patch({ status: "requesting" }));
    navigator.mediaDevices
      .getUserMedia({ audio: { echoCancellation: false, noiseSuppression: false, autoGainControl: false } })
      .then((s) => {
        if (cancelled) {
          s.getTracks().forEach((t) => t.stop());
          return;
        }
        stream = s;
        const AC = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
        ctx = new AC();
        const src = ctx.createMediaStreamSource(s);
        const an = ctx.createAnalyser();
        an.fftSize = 4096;
        src.connect(an);
        const buf = new Float32Array(an.fftSize);
        patch({ status: "ready", devices: [s.getAudioTracks()[0]?.label || "Microphone"] });
        let cur: number | null = null; // currently sounding midi
        let cand: number | null = null;
        let candCount = 0;
        let prevRms = 0;
        let silent = 0;
        timer = setInterval(() => {
          an.getFloatTimeDomainData(buf);
          const level = rms(buf);
          const attack = level > prevRms * 1.8 && level > 0.03;
          prevRms = prevRms * 0.6 + level * 0.4;
          if (level < 0.012) {
            silent++;
            if (silent > 3 && cur !== null) {
              hRef.current.onNoteOff?.(cur);
              cur = null;
              patch({ freq: null, cents: null, midi: null });
            }
            cand = null;
            candCount = 0;
            patch({ level });
            return;
          }
          silent = 0;
          const r = yin(buf, ctx!.sampleRate);
          patch({ level });
          if (!r || r.prob < 0.85) return;
          const fm = freqToMidi(r.freq);
          const m = Math.round(fm);
          if (m < 28 || m > 100) return;
          if (m === cand) candCount++;
          else {
            cand = m;
            candCount = 1;
          }
          if (candCount >= 3 && (m !== cur || attack)) {
            if (cur !== null && cur !== m) hRef.current.onNoteOff?.(cur);
            cur = m;
            hRef.current.onNoteOn?.(m, Math.min(1, level * 6));
            patch({ freq: r.freq, cents: Math.round((fm - m) * 100), midi: m });
          } else if (m === cur) {
            patch({ freq: r.freq, cents: Math.round((fm - m) * 100), midi: m });
          }
        }, 45);
      })
      .catch(() => !cancelled && patch({ status: "denied" }));
    return () => {
      cancelled = true;
      if (timer) clearInterval(timer);
      stream?.getTracks().forEach((t) => t.stop());
      void ctx?.close();
    };
  }, [source, enabled, patch]);

  const effective: InputState =
    !enabled || source === "screen" ? { ...state, status: "idle", devices: [] } : state;
  return effective;
}
