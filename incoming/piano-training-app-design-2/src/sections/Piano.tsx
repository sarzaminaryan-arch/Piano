"use client";

import { useEffect, useRef, useState } from "react";
import type { Kind } from "@/lib/engine";
import { fullName, spell } from "@/lib/music";
import { useApp } from "@/lib/store";
import { useTrainer } from "@/lib/useTrainer";
import { MicInput, MidiInput, type Pitch } from "@/lib/input";
import { playNote } from "@/lib/audio";
import { Staff } from "@/components/Staff";
import { Keyboard } from "@/components/Keyboard";
import { Eyebrow, SectionHead, Stat } from "@/components/ui";

type Mode = "mobile" | "mic" | "midi";

export function Piano() {
  const { t, lang, noteSystem, setMidiOn } = useApp();
  const trainer = useTrainer("piano" as Kind);
  const { q, answered, answer, next, session, difficulty } = trainer;

  const [mode, setMode] = useState<Mode>("mobile");
  const [freePlay, setFreePlay] = useState(false);
  const [pitch, setPitch] = useState<Pitch | null>(null);
  const [micState, setMicState] = useState<"off" | "starting" | "on" | "error">("off");
  const [midiState, setMidiState] = useState<"off" | "starting" | "on" | "error">("off");
  const [devices, setDevices] = useState<string[]>([]);
  const [lastMidi, setLastMidi] = useState<number | null>(null);
  const [activeKeys, setActiveKeys] = useState<number[]>([]);

  const micRef = useRef<MicInput | null>(null);
  const midiRef = useRef<MidiInput | null>(null);
  const target = q?.midis[0] ?? null;

  /* live targets read by the audio-input callbacks */
  const targetRef = useRef<number | null>(null);
  const answerRef = useRef(trainer.answer);
  targetRef.current = freePlay ? null : target;
  answerRef.current = trainer.answer;

  /* ---- microphone lifecycle ---- */
  useEffect(() => {
    if (mode !== "mic") {
      micRef.current?.stop();
      micRef.current = null;
      setMicState("off");
      setPitch(null);
      return;
    }
    let cancelled = false;
    const mic = new MicInput();
    micRef.current = mic;
    setMicState("starting");
    mic
      .start((p) => {
        if (cancelled) return;
        setPitch(p);
        const want = targetRef.current;
        if (p && want != null && p.midi === want) {
          answerRef.current(String(want), { correct: true, given: String(p.midi) });
        }
        if (p) {
          setActiveKeys([p.midi]);
          window.setTimeout(() => setActiveKeys([]), 260);
        }
      })
      .then(() => !cancelled && setMicState("on"))
      .catch(() => !cancelled && setMicState("error"));
    return () => {
      cancelled = true;
      mic.stop();
    };
  }, [mode]);

  /* ---- midi lifecycle ---- */
  useEffect(() => {
    if (mode !== "midi") {
      midiRef.current?.disconnect();
      midiRef.current = null;
      setMidiState((s) => (s === "on" ? "off" : s));
      return;
    }
    let cancelled = false;
    const midi = new MidiInput();
    midiRef.current = midi;
    setMidiState("starting");
    midi
      .connect((n) => {
        if (cancelled) return;
        setLastMidi(n.note);
        if (n.velocity > 0) {
          playNote(n.note, { gain: 0.3 });
          setActiveKeys((cur) => [...new Set([...cur, n.note])]);
          window.setTimeout(() => setActiveKeys((cur) => cur.filter((x) => x !== n.note)), 300);
          const want = targetRef.current;
          if (want != null) {
            answerRef.current(String(want), { correct: n.note === want, given: String(n.note) });
          }
        } else {
          setActiveKeys((cur) => cur.filter((x) => x !== n.note));
        }
      })
      .then((names) => {
        if (cancelled) return;
        setDevices(names);
        setMidiState(names.length ? "on" : "error");
        if (names.length) setMidiOn(true);
      })
      .catch(() => !cancelled && setMidiState("error"));
    return () => {
      cancelled = true;
      midi.disconnect();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [mode]);

  useEffect(() => () => {
    micRef.current?.stop();
    midiRef.current?.disconnect();
  }, []);

  const onKey = (m: number) => {
    playNote(m);
    setActiveKeys((cur) => [...new Set([...cur, m])]);
    window.setTimeout(() => setActiveKeys((cur) => cur.filter((x) => x !== m)), 220);
    if (freePlay || answered || !q) return;
    answer(String(target), { correct: m === target, given: String(m) });
  };

  const avg = session.total ? Math.round(session.ms / session.total) : 0;
  const modes: Mode[] = ["mobile", "mic", "midi"];

  return (
    <section>
      <SectionHead
        index={4}
        title={t("piano.title")}
        caption={t("piano.caption")}
        right={
          <div className="flex flex-wrap gap-6">
            <Stat value={`${session.total}`} label={t("common.answered")} />
            <Stat
              value={session.total ? `${Math.round((session.correct / session.total) * 100)}%` : "—"}
              label={t("common.accuracy")}
              tone="var(--brass)"
            />
            <Stat value={avg ? `${avg}ms` : "—"} label={t("common.avgResponse")} />
          </div>
        }
      />

      {/* three connection modes */}
      <div className="mb-6 grid gap-3 md:grid-cols-3">
        {modes.map((m) => (
          <button
            key={m}
            type="button"
            onClick={() => setMode(m)}
            className="panel p-4 text-start transition-[border-color,transform]"
            style={{
              borderColor: mode === m ? "var(--brass)" : undefined,
              transform: mode === m ? "translateY(-2px)" : undefined,
              boxShadow: mode === m ? "0 0 0 1px var(--brass), var(--shadow)" : undefined,
            }}
          >
            <div className="flex items-center justify-between">
              <span className="text-[14px] font-bold">{t(`piano.${m}`)}</span>
              <span
                className="metric text-[10px]"
                style={{ color: mode === m ? "var(--brass)" : "var(--muted)" }}
              >
                0{modes.indexOf(m) + 1}
              </span>
            </div>
            <p className="mt-1.5 text-[12.5px] leading-relaxed text-[var(--muted)]">{t(`piano.${m}Help`)}</p>
            <div className="mt-3 flex items-center gap-2">
              <span
                className="inline-block h-1.5 w-1.5 rounded-full"
                style={{
                  background:
                    mode !== m ? "var(--hair)" : m === "mic" && micState === "on" ? "var(--brass)" : m === "midi" && midiState === "on" ? "var(--brass)" : mode === m ? "var(--brass)" : "var(--hair)",
                }}
              />
              <span className="metric text-[10.5px] text-[var(--muted)]">
                {m === "mic"
                  ? micState === "on"
                    ? t("piano.listen")
                    : micState === "starting"
                      ? t("piano.calibration")
                      : micState === "error"
                        ? t("piano.permission")
                        : "—"
                  : m === "midi"
                    ? midiState === "on"
                      ? t("piano.midiOn")
                      : midiState === "starting"
                        ? "…"
                        : midiState === "error"
                          ? t("piano.noMidi")
                          : "—"
                    : t("piano.mobileHelp").slice(0, 22) + "…"}
              </span>
            </div>
          </button>
        ))}
      </div>

      <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_264px]">
        <div className="panel p-5 sm:p-7">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div className="flex gap-2">
              <button
                type="button"
                className="chip !min-h-0 !flex-row !px-4 !py-2 text-[13px]"
                data-state={!freePlay ? "correct" : undefined}
                onClick={() => setFreePlay(false)}
              >
                {t("piano.drill")}
              </button>
              <button
                type="button"
                className="chip !min-h-0 !flex-row !px-4 !py-2 text-[13px]"
                data-state={freePlay ? "correct" : undefined}
                onClick={() => setFreePlay(true)}
              >
                {t("piano.freePlay")}
              </button>
            </div>
            <div className="metric text-[12px] text-[var(--muted)]">
              {t("home.level")} L{difficulty}
            </div>
          </div>

          {!freePlay && (
            <>
              <div className="rounded-sm px-2 py-3" style={{ background: "var(--panel-2)", border: "1px solid var(--hair)" }}>
                <div className="mb-1 px-1">
                  <Eyebrow>{t("piano.target")}</Eyebrow>
                </div>
                <Staff midi={target} clef={target != null && target < 60 ? "bass" : "treble"} />
              </div>
              <div className="mt-4 flex flex-wrap gap-2.5">
                {q?.options.map((o) => (
                  <button
                    key={o.id}
                    type="button"
                    disabled={answered}
                    onClick={() => answer(o.id, { correct: o.id === String(target) })}
                    className="chip !min-h-0 !flex-row !px-4 !py-2"
                    data-state={
                      answered
                        ? o.id === String(target)
                          ? "correct"
                          : o.id === trainer.choice
                            ? "wrong"
                            : undefined
                        : undefined
                    }
                  >
                    <span className="text-[15px] font-bold">{o.label}</span>
                  </button>
                ))}
              </div>
            </>
          )}

          {freePlay && (
            <p className="mb-4 rounded-sm px-4 py-3 text-[13.5px] text-[var(--muted)]" style={{ background: "var(--panel-2)", border: "1px solid var(--hair)" }}>
              {t("piano.freePlay")} — {t("piano.caption")}
            </p>
          )}

          {/* input readout */}
          <div className="mt-5 grid gap-3 sm:grid-cols-3">
            <Readout
              label={t("piano.detected")}
              value={mode === "mic" ? (pitch ? fullName(pitch.midi, noteSystem) : micState === "on" ? t("piano.nothing") : "—") : "—"}
              sub={mode === "mic" && pitch ? `${pitch.freq.toFixed(1)} Hz · ${pitch.cents > 0 ? "+" : ""}${pitch.cents}¢` : t("piano.micHelp")}
              active={mode === "mic" && !!pitch}
              level={mode === "mic" && pitch ? pitch.clarity : 0}
            />
            <Readout
              label={t("piano.noteOn")}
              value={mode === "midi" && lastMidi != null ? fullName(lastMidi, noteSystem) : "—"}
              sub={mode === "midi" ? (midiState === "on" ? devices.join(", ") || t("piano.midiOn") : t("piano.noMidi")) : t("piano.midiHelp")}
              active={mode === "midi" && lastMidi != null}
              level={mode === "midi" && lastMidi != null ? 1 : 0}
            />
            <Readout
              label={t("piano.target")}
              value={freePlay ? "—" : target != null ? fullName(target, noteSystem) : "—"}
              sub={t("piano.octaveHint")}
              active={!answered && !freePlay}
              level={0}
            />
          </div>

          {(mode === "mic" || mode === "midi") && (
            <div className="mt-3">
              {mode === "mic" && micState === "error" && (
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-sm px-4 py-3 text-[13px]" style={{ background: "var(--coppersoft)", border: "1px solid var(--copper)" }}>
                  <span>{t("piano.permission")}</span>
                  <button type="button" className="btn" onClick={() => setMode("mic")}>
                    {t("piano.enableMic")}
                  </button>
                </div>
              )}
              {mode === "midi" && midiState === "error" && (
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-sm px-4 py-3 text-[13px]" style={{ background: "var(--coppersoft)", border: "1px solid var(--copper)" }}>
                  <span>{t("piano.noMidi")}</span>
                  <button type="button" className="btn" onClick={() => setMode("midi")}>
                    {t("piano.enableMidi")}
                  </button>
                </div>
              )}
            </div>
          )}

          <div className="mt-6">
            <div className="mb-2 flex items-center justify-between">
              <Eyebrow>{t("sight.byKeyboard")}</Eyebrow>
              {answered && target != null && (
                <span className="metric text-[12px]" style={{ color: "var(--brass)" }}>
                  {t("piano.correctKey")}: {fullName(target, noteSystem)}
                </span>
              )}
            </div>
            <Keyboard low={43} high={79} height={132} active={activeKeys} reveal={answered ? target : null} onKey={onKey} showNames />
          </div>

          {answered && q && (
            <div className="anim-rise mt-5 flex flex-wrap items-start justify-between gap-4 border-t border-[var(--hair)] pt-4">
              <div className="max-w-2xl">
                <Eyebrow>{t("common.explanation")}</Eyebrow>
                <p className="mt-1.5 text-[14.5px] leading-relaxed">
                  <strong style={{ color: trainer.lastCorrect ? "var(--brass)" : "var(--copper)" }}>
                    {trainer.lastCorrect ? t("common.correct") : t("common.wrong")}
                  </strong>{" "}
                  {q.explain[lang]}
                </p>
              </div>
              <button type="button" className="btn btn-gold" onClick={next}>
                {t("common.next")} →
              </button>
            </div>
          )}
        </div>

        <aside className="sticky top-4 h-max space-y-4">
          <div className="panel p-4">
            <Eyebrow>{t("piano.mode")}</Eyebrow>
            <p className="mt-2 text-[14px] font-semibold" style={{ color: "var(--brass)" }}>
              {t(`piano.${mode}`)}
            </p>
            <p className="mt-1 text-[12.5px] leading-relaxed text-[var(--muted)]">{t(`piano.${mode}Help`)}</p>
          </div>

          <div className="panel p-4">
            <Eyebrow>{t("piano.latency")}</Eyebrow>
            <div className="mt-2 space-y-2">
              <div className="flex items-baseline justify-between">
                <span className="text-[12.5px] text-[var(--muted)]">{t("common.answered")}</span>
                <span className="metric text-[15px]">{session.total}</span>
              </div>
              <div className="flex items-baseline justify-between">
                <span className="text-[12.5px] text-[var(--muted)]">{t("common.avgResponse")}</span>
                <span className="metric text-[15px]">{avg ? `${avg}ms` : "—"}</span>
              </div>
              <div className="flex items-baseline justify-between">
                <span className="text-[12.5px] text-[var(--muted)]">{t("common.accuracy")}</span>
                <span className="metric text-[15px]" style={{ color: "var(--brass)" }}>
                  {session.total ? `${Math.round((session.correct / session.total) * 100)}%` : "—"}
                </span>
              </div>
            </div>
          </div>

          <div className="panel p-4">
            <Eyebrow>{t("piano.drill")}</Eyebrow>
            <p className="mt-2 text-[12.5px] leading-relaxed text-[var(--muted)]">
              {spell(target ?? 60).persian} · {t("piano.octaveHint")}
            </p>
          </div>
        </aside>
      </div>
    </section>
  );
}

function Readout({
  label,
  value,
  sub,
  active,
  level,
}: {
  label: string;
  value: string;
  sub: string;
  active: boolean;
  level: number;
}) {
  return (
    <div className="rounded-sm p-3.5" style={{ background: "var(--panel-2)", border: `1px solid ${active ? "var(--brass)" : "var(--hair)"}` }}>
      <div className="eyebrow" style={{ fontSize: "0.6rem" }}>
        {label}
      </div>
      <div className="metric mt-1.5 text-2xl font-semibold" style={{ color: active ? "var(--brass)" : "var(--fg)" }}>
        {value}
      </div>
      <div className="mt-1 h-[4px] w-full overflow-hidden rounded-full" style={{ background: "var(--panel)" }}>
        <div className="h-full transition-[width] duration-150" style={{ width: `${Math.min(100, level * 100)}%`, background: "var(--brass)" }} />
      </div>
      <div className="mt-1.5 text-[11px] leading-snug text-[var(--muted)]">{sub}</div>
    </div>
  );
}
