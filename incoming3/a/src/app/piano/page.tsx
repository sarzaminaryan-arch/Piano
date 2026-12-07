"use client";
import { useEffect, useRef, useState } from "react";
import { useApp } from "@/components/AppProvider";
import { InputPanel } from "@/components/InputPanel";
import { Keyboard } from "@/components/Keyboard";
import { Staff } from "@/components/Staff";
import { sendOrQueue } from "@/lib/api";
import { piano } from "@/lib/audio";
import { usePianoInput } from "@/lib/input";
import { PIECES, midiName, midiToSpelled, parseNote, spelledToMidi } from "@/lib/music";

export default function PianoPage() {
  const { t, n, lang, nameCtx, settings, setSettings } = useApp();
  const [tab, setTab] = useState<"keys" | "pieces">("keys");
  const [pressed, setPressed] = useState<Set<number>>(new Set());
  const [last, setLast] = useState<number | null>(null);
  const [names, setNames] = useState(false);
  const [echo, setEcho] = useState(false);
  const [pieceId, setPieceId] = useState(PIECES[0].id);
  const [pos, setPos] = useState(0);
  const [mistakes, setMistakes] = useState(0);
  const [wrongFlash, setWrongFlash] = useState<number | null>(null);
  const [hint, setHint] = useState(true);
  const startRef = useRef(0);
  const rel = useRef(new Map<number, () => void>());

  const piece = PIECES.find((p) => p.id === pieceId)!;
  const notes = piece.notes.map(parseNote);
  const done = pos >= notes.length;

  const handleOn = (m: number) => {
    setPressed((p) => new Set(p).add(m));
    setLast(m);
    if (settings.inputMode === "midi" && echo) {
      rel.current.get(m)?.();
      rel.current.set(m, piano.noteOn(m, 0.8));
    }
    if (tab === "pieces" && !done) {
      if (startRef.current === 0) startRef.current = Date.now();
      const target = spelledToMidi(notes[pos]);
      const ok = settings.inputMode === "mic" ? m % 12 === target % 12 : m === target;
      if (ok) {
        const np = pos + 1;
        setPos(np);
        if (np >= notes.length)
          void sendOrQueue("/api/sessions", {
            kind: "piece",
            skill: "piano",
            total: notes.length + mistakes,
            correct: notes.length,
            durationMs: Date.now() - startRef.current,
            tz: new Date().getTimezoneOffset(),
          });
      } else {
        setMistakes((x) => x + 1);
        setWrongFlash(m);
        setTimeout(() => setWrongFlash(null), 400);
      }
    }
  };
  const handleOff = (m: number) => {
    setPressed((p) => {
      const c = new Set(p);
      c.delete(m);
      return c;
    });
    rel.current.get(m)?.();
    rel.current.delete(m);
  };
  const input = usePianoInput(settings.inputMode, { onNoteOn: handleOn, onNoteOff: handleOff }, true);

  useEffect(() => {
    const r = rel.current;
    return () => {
      piano.stopAll();
      r.clear();
    };
  }, []);

  const restart = () => {
    setPos(0);
    setMistakes(0);
    startRef.current = 0;
  };
  const lastSp = last !== null ? midiToSpelled(last) : null;
  const target = !done ? spelledToMidi(notes[pos]) : null;

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-bold">{t("piano.title")}</h1>
        <p className="text-muted">{t("piano.sub")}</p>
      </div>
      <div className="grid grid-cols-2 gap-2">
        {(["keys", "pieces"] as const).map((k) => (
          <button key={k} onClick={() => setTab(k)} className={`btn ${tab === k ? "btn-gold" : "btn-ghost"}`}>
            {k === "keys" ? "🎹" : "🎼"} {t(`piano.tab.${k}`)}
          </button>
        ))}
      </div>

      <div className="grid gap-4 lg:grid-cols-[1fr_20rem]">
        <div className="space-y-4">
          {tab === "keys" ? (
            <div className="card text-center">
              <div className="text-sm text-muted">{t("piano.played")}</div>
              {lastSp && last !== null ? (
                <>
                  <div className="my-1 text-5xl font-bold text-gold" dir="ltr">{midiName(last, nameCtx)}</div>
                  <div className="num text-xs text-muted">MIDI {n(last)} · {n((440 * Math.pow(2, (last - 69) / 12)).toFixed(1))} Hz</div>
                  <div className="mt-2">
                    <Staff clef={last >= 60 ? "treble" : "bass"} columns={[{ notes: [lastSp], state: "current" }]} scale={1.1} />
                  </div>
                </>
              ) : (
                <div className="py-8 text-muted">{t("piano.waiting")}</div>
              )}
            </div>
          ) : (
            <div className="card space-y-3">
              <select
                value={pieceId}
                onChange={(e) => {
                  setPieceId(e.target.value);
                  restart();
                }}
                className="w-full rounded-xl border border-line bg-surface2 px-3 py-2.5 font-bold"
              >
                {PIECES.map((p) => (
                  <option key={p.id} value={p.id}>{p.title[lang]}</option>
                ))}
              </select>
              <Staff
                clef={piece.clef}
                scale={1.6}
                columns={notes.map((nt, i) => ({ notes: [nt], state: i < pos ? "done" : i === pos ? "current" : "todo" }))}
              />
              <div className="flex flex-wrap items-center justify-between gap-2 text-sm">
                <span className="chip">{t("piano.pieceProgress", { n: Math.min(pos, notes.length), total: notes.length })}</span>
                <span className="chip">{t("piano.mistakes", { n: mistakes })}</span>
                <label className="flex items-center gap-2">
                  <input type="checkbox" checked={hint} onChange={(e) => setHint(e.target.checked)} /> {t("piano.hint")}
                </label>
                <button onClick={restart} className="btn btn-ghost !py-1.5">↺ {t("piano.restart")}</button>
              </div>
              {done && <div className="rounded-xl bg-good/20 p-3 text-center font-bold text-good">🎉 {t("piano.pieceDone")}</div>}
            </div>
          )}
          <Keyboard
            lo={48}
            hi={84}
            center={tab === "pieces" && target ? target : 66}
            pressed={pressed}
            hint={tab === "pieces" && hint && target ? [target] : undefined}
            bad={wrongFlash !== null ? [wrongFlash] : undefined}
            names={names}
            nameCtx={nameCtx}
            onDown={handleOn}
            onUp={handleOff}
            sound={true}
            height={170}
          />
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={names} onChange={(e) => setNames(e.target.checked)} /> {t("piano.showNames")}
          </label>
        </div>
        <div className="space-y-3">
          <InputPanel source={settings.inputMode} onSource={(s) => setSettings({ inputMode: s })} state={input} />
          {settings.inputMode === "midi" && (
            <label className="card flex items-center gap-2 text-sm">
              <input type="checkbox" checked={echo} onChange={(e) => setEcho(e.target.checked)} /> {t("piano.sound")}
            </label>
          )}
        </div>
      </div>
    </div>
  );
}
