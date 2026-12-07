"use client";
import Link from "@/components/A";
import { useCallback, useEffect, useRef, useState } from "react";
import { applyAttempt, SkillState } from "@/lib/adaptive";
import { api, loadSkillStates, loadWeak, saveSkillStates, saveWeak, sendOrQueue, stateOf } from "@/lib/api";
import { piano } from "@/lib/audio";
import { usePianoInput } from "@/lib/input";
import { midiName } from "@/lib/music";
import { Question, SkillId, generateQuestion } from "@/lib/questions";
import { useApp } from "./AppProvider";
import { InputPanel } from "./InputPanel";
import { Keyboard } from "./Keyboard";
import { RhythmView } from "./RhythmView";
import { Staff } from "./Staff";

export interface QuizConfig {
  title: string;
  skills: SkillId[];
  mode: "practice" | "exam";
  kind: "skill" | "quick" | "level" | "timed" | "daily";
  sessionSkill: string;
  count: number;
  countOptions?: number[];
  timeLimit?: number;
  levelFor?: (i: number, skill: SkillId) => number;
  manualLevel?: number | null;
  weighted?: boolean;
  allowPiano?: boolean;
  backHref: string;
  desc?: string;
}
interface Result {
  q: Question;
  correct: boolean;
  answer: string;
  ms: number;
  timeout?: boolean;
}
interface Fb {
  correct: boolean;
  answer: string;
  timeout?: boolean;
  selectedId?: string;
  wrongMidis?: number[];
}

export function Quiz({ cfg }: { cfg: QuizConfig }) {
  const { t, n, lang, nameCtx, settings, setSettings, profile, setProfile } = useApp();
  const [phase, setPhase] = useState<"intro" | "question" | "summary">("intro");
  const [count, setCount] = useState(cfg.count);
  const [level, setLevel] = useState<number | null>(cfg.manualLevel ?? null);
  const [method, setMethod] = useState<"buttons" | "piano">("buttons");
  const [idx, setIdx] = useState(0);
  const [q, setQ] = useState<Question | null>(null);
  const [fb, setFb] = useState<Fb | null>(null);
  const [elapsed, setElapsed] = useState(0);
  const [left, setLeft] = useState<number | null>(null);
  const [replays, setReplays] = useState(3);
  const [playing, setPlaying] = useState(false);
  const [pressed, setPressed] = useState<Set<number>>(new Set());
  const [summary, setSummary] = useState<{ results: Result[]; dur: number; ach: string[]; offline: boolean; events: { skill: string; level: number; change: number }[]; rec?: string } | null>(null);

  const S = useRef({
    t0: 0,
    qShown: 0,
    startedAt: 0,
    results: [] as Result[],
    recent: [] as string[],
    states: {} as Record<string, SkillState>,
    weak: [] as string[],
    acc: {} as Record<string, number>,
    events: [] as { skill: string; level: number; change: number }[],
    answered: false,
    chord: new Set<number>(),
    playTimer: null as ReturnType<typeof setTimeout> | null,
    idx: 0,
    count: cfg.count,
  });

  // load progress cache + refresh from server
  useEffect(() => {
    S.current.states = loadSkillStates();
    S.current.weak = loadWeak();
    api<{ states: Record<string, SkillState>; weak: { itemKey: string }[]; skills: { skill: string; accuracy: number }[] }>(
      `/api/progress?tz=${new Date().getTimezoneOffset()}`,
    )
      .then((r) => {
        if (S.current.results.length === 0) {
          S.current.states = { ...S.current.states, ...r.states };
          saveSkillStates(S.current.states);
        }
        S.current.weak = r.weak.map((w) => w.itemKey);
        saveWeak(S.current.weak);
        S.current.acc = Object.fromEntries(r.skills.map((s) => [s.skill, s.accuracy]));
      })
      .catch(() => {});
    return () => {
      piano.stopAll();
    };
  }, []);

  const showExplain = cfg.mode === "practice";
  const usePiano = method === "piano" && cfg.allowPiano;

  const doPlay = useCallback((events: Question["play"], measure: boolean) => {
    if (!events.length) return;
    piano.stopAll();
    const dur = piano.play(events);
    setPlaying(true);
    if (S.current.playTimer) clearTimeout(S.current.playTimer);
    S.current.playTimer = setTimeout(() => setPlaying(false), dur * 1000);
    if (measure) S.current.startedAt = Date.now() + Math.max(0, dur * 1000 - 700);
  }, []);

  const pickSkill = useCallback(
    (i: number): SkillId => {
      const pool = cfg.skills;
      if (pool.length === 1) return pool[0];
      if (cfg.kind === "level") return pool[i % pool.length];
      if (cfg.weighted) {
        const w = pool.map((s) => {
          const a = S.current.acc[s];
          return a === undefined ? 1.5 : 1 + 3 * (1 - a);
        });
        let r = Math.random() * w.reduce((a, b) => a + b, 0);
        for (let k = 0; k < pool.length; k++) {
          r -= w[k];
          if (r <= 0) return pool[k];
        }
      }
      return pool[Math.floor(Math.random() * pool.length)];
    },
    [cfg.skills, cfg.kind, cfg.weighted],
  );

  const makeQuestion = useCallback(
    (i: number) => {
      const skill = pickSkill(i);
      const lv = cfg.levelFor ? cfg.levelFor(i, skill) : level ?? stateOf(S.current.states, skill).level;
      const nq = generateQuestion(skill, lv, nameCtx, { recent: S.current.recent, weak: S.current.weak });
      S.current.recent = [...S.current.recent, nq.itemKey].slice(-6);
      S.current.answered = false;
      S.current.chord = new Set();
      S.current.qShown = Date.now();
      S.current.startedAt = Date.now();
      setQ(nq);
      setFb(null);
      setPressed(new Set());
      setReplays(3);
      setLeft(cfg.timeLimit ?? null);
      if (nq.kind !== "staff") setTimeout(() => doPlay(nq.play, true), 350);
    },
    [pickSkill, cfg, level, nameCtx, doPlay],
  );

  const start = () => {
    piano.ensure();
    S.current.t0 = Date.now();
    S.current.results = [];
    S.current.events = [];
    S.current.idx = 0;
    S.current.count = count;
    setElapsed(0);
    setIdx(0);
    setSummary(null);
    setPhase("question");
    makeQuestion(0);
  };

  const finish = useCallback(async () => {
    const results = S.current.results;
    const dur = Date.now() - S.current.t0;
    const correct = results.filter((r) => r.correct).length;
    setPhase("summary");
    setSummary({ results, dur, ach: [], offline: false, events: S.current.events });
    let rec: string | undefined;
    if (cfg.kind === "level") {
      let wc = 0, wt = 0;
      results.forEach((r) => { wt += r.q.difficulty; if (r.correct) wc += r.q.difficulty; });
      const ratio = wt ? wc / wt : 0;
      rec = ratio >= 0.75 ? "advanced" : ratio >= 0.45 ? "intermediate" : "beginner";
      setProfile({ level: rec as "beginner" | "intermediate" | "advanced" });
    }
    const res = await sendOrQueue<{ achievements: string[] }>("/api/sessions", {
      kind: cfg.kind,
      skill: cfg.sessionSkill,
      total: results.length,
      correct,
      durationMs: dur,
      tz: new Date().getTimezoneOffset(),
    });
    setSummary({ results, dur, ach: res?.achievements ?? [], offline: res === null, events: S.current.events, rec });
  }, [cfg.kind, cfg.sessionSkill, setProfile]);

  const submit = useCallback(
    (cur: Question, correct: boolean, answerLabel: string, extra: Partial<Fb> = {}) => {
      if (S.current.answered) return;
      S.current.answered = true;
      const ms = Math.max(250, Date.now() - S.current.startedAt);
      S.current.results.push({ q: cur, correct, answer: answerLabel, ms, timeout: extra.timeout });
      if (cfg.kind !== "level") {
        const { state, change } = applyAttempt(stateOf(S.current.states, cur.skill), correct);
        S.current.states = { ...S.current.states, [cur.skill]: state };
        saveSkillStates(S.current.states);
        if (change !== 0) S.current.events.push({ skill: cur.skill, level: state.level, change });
      }
      void sendOrQueue("/api/attempts", {
        skill: cur.skill,
        itemKey: cur.itemKey,
        expected: cur.expectedLabel,
        answer: answerLabel,
        isCorrect: correct,
        responseMs: ms,
        difficulty: cur.difficulty,
        mode: cfg.kind === "skill" ? "practice" : cfg.kind,
        source: usePiano ? settings.inputMode : "screen",
        at: Date.now(),
      });
      setFb({ correct, answer: answerLabel, ...extra });
      if (cur.kind === "staff" && cur.play.length) doPlay(cur.play, false);
    },
    [cfg.kind, doPlay, usePiano, settings.inputMode],
  );

  const choose = (id: string) => {
    if (!q || fb) return;
    const opt = q.options.find((o) => o.id === id)!;
    submit(q, id === q.correctId, opt.label, { selectedId: id });
  };

  // Piano input (virtual keyboard / MIDI / mic)
  const onNote = useCallback(
    (m: number) => {
      if (!q || S.current.answered || phase !== "question" || !usePiano || !q.target) return;
      setPressed((p) => new Set(p).add(m));
      const target = q.target;
      const fromMic = settings.inputMode === "mic";
      const match = (x: number, y: number) => (fromMic ? x % 12 === y % 12 : x === y);
      if (target.length === 1) {
        submit(q, match(m, target[0]), midiName(m, nameCtx), { wrongMidis: match(m, target[0]) ? [] : [m] });
        return;
      }
      if (!target.some((x) => match(x, m))) {
        submit(q, false, midiName(m, nameCtx), { wrongMidis: [m] });
        return;
      }
      S.current.chord.add(m);
      if (S.current.chord.size >= target.length) {
        const ok = target.every((x) => [...S.current.chord].some((y) => match(x, y)));
        submit(q, ok, [...S.current.chord].sort((a, b) => a - b).map((x) => midiName(x, nameCtx)).join(" "));
      }
    },
    [q, phase, usePiano, settings.inputMode, submit, nameCtx],
  );
  const onNoteOff = useCallback((m: number) => {
    setPressed((p) => {
      const c = new Set(p);
      c.delete(m);
      return c;
    });
  }, []);
  const inputState = usePianoInput(settings.inputMode, { onNoteOn: onNote, onNoteOff }, phase === "question" && !!usePiano);

  // timers
  useEffect(() => {
    if (phase !== "question") return;
    const id = setInterval(() => {
      setElapsed(Math.floor((Date.now() - S.current.t0) / 1000));
      if (cfg.timeLimit && q && !S.current.answered) {
        const l = cfg.timeLimit - (Date.now() - S.current.qShown) / 1000;
        setLeft(Math.max(0, l));
        if (l <= 0) submit(q, false, "—", { timeout: true });
      }
    }, 250);
    return () => clearInterval(id);
  }, [phase, cfg.timeLimit, q, submit]);

  const next = () => {
    const ni = S.current.idx + 1;
    if (ni >= S.current.count) {
      void finish();
      return;
    }
    S.current.idx = ni;
    setIdx(ni);
    makeQuestion(ni);
  };

  const replay = () => {
    if (!q) return;
    if (cfg.mode === "exam" && !fb) {
      if (replays <= 0) return;
      setReplays((r) => r - 1);
    }
    doPlay(q.play, !fb && q.kind !== "staff");
  };

  const mmss = (s: number) => `${n(Math.floor(s / 60))}:${n(String(s % 60).padStart(2, "0"))}`;

  // ---------------- UI ----------------
  if (phase === "intro") {
    const namesMatter = !cfg.skills.every((s) => ["interval", "scale", "rhythm"].includes(s));
    return (
      <div className="mx-auto max-w-xl space-y-4 pop">
        <div className="card space-y-4">
          <div>
            <h1 className="text-2xl font-bold">{cfg.title}</h1>
            <p className="mt-1 text-sm text-muted">{cfg.desc}</p>
            <p className="mt-2 text-sm">{cfg.mode === "practice" ? t("quiz.intro.practice") : t("quiz.intro.exam")}</p>
            {cfg.kind !== "daily" && cfg.skills.some((s) => ["note", "treble", "bass"].includes(s)) && (
              <p className="mt-1 text-xs text-gold">🔒 {t("q.hiddenNote")}</p>
            )}
          </div>
          {cfg.countOptions && (
            <div>
              <div className="mb-2 text-sm font-bold text-muted">{t("quiz.count")}</div>
              <div className="flex gap-2">
                {cfg.countOptions.map((c) => (
                  <button key={c} onClick={() => setCount(c)} className={`btn flex-1 ${count === c ? "btn-gold" : "btn-ghost"}`}>
                    {n(c)}
                  </button>
                ))}
              </div>
            </div>
          )}
          {cfg.kind === "skill" && (
            <div>
              <div className="mb-2 text-sm font-bold text-muted">{t("quiz.level")}</div>
              <div className="grid grid-cols-6 gap-1.5">
                <button onClick={() => setLevel(null)} className={`btn !px-1 text-xs ${level === null ? "btn-gold" : "btn-ghost"}`}>
                  {t("common.auto")}
                </button>
                {[1, 2, 3, 4, 5].map((l) => (
                  <button key={l} onClick={() => setLevel(l)} className={`btn !px-1 ${level === l ? "btn-gold" : "btn-ghost"}`}>
                    {n(l)}
                  </button>
                ))}
              </div>
            </div>
          )}
          {namesMatter && (
            <div>
              <div className="mb-2 text-sm font-bold text-muted">{t("quiz.naming")}</div>
              <div className="grid grid-cols-2 gap-2">
                {(["solfege", "letters"] as const).map((k) => (
                  <button key={k} onClick={() => setSettings({ noteNaming: k })} className={`btn ${settings.noteNaming === k ? "btn-gold" : "btn-ghost"}`}>
                    {t(`naming.${k}`)}
                  </button>
                ))}
              </div>
            </div>
          )}
          {cfg.allowPiano && (
            <div>
              <div className="mb-2 text-sm font-bold text-muted">{t("q.method")}</div>
              <div className="grid grid-cols-2 gap-2">
                <button onClick={() => setMethod("buttons")} className={`btn ${method === "buttons" ? "btn-gold" : "btn-ghost"}`}>
                  🔘 {t("q.method.buttons")}
                </button>
                <button onClick={() => setMethod("piano")} className={`btn ${method === "piano" ? "btn-gold" : "btn-ghost"}`}>
                  🎹 {t("q.method.piano")}
                </button>
              </div>
            </div>
          )}
          <div className="flex gap-2">
            <Link href={cfg.backHref} className="btn btn-ghost">
              {t("common.back")}
            </Link>
            <button onClick={start} className="btn btn-gold flex-1 text-lg">
              ▶ {t("common.start")}
            </button>
          </div>
        </div>
        {usePiano && <InputPanel source={settings.inputMode} onSource={(s) => setSettings({ inputMode: s })} state={inputState} compact />}
      </div>
    );
  }

  if (phase === "summary" && summary) {
    const total = summary.results.length;
    const ok = summary.results.filter((r) => r.correct).length;
    const acc = total ? Math.round((ok / total) * 100) : 0;
    const avg = total ? summary.results.reduce((s, r) => s + r.ms, 0) / total / 1000 : 0;
    const wrong = summary.results.filter((r) => !r.correct);
    return (
      <div className="mx-auto max-w-2xl space-y-4 pop">
        <div className="card text-center">
          <div className="text-5xl">{acc === 100 ? "🏆" : acc >= 70 ? "🎉" : "💪"}</div>
          <h1 className="mt-2 text-2xl font-bold">{t("quiz.summary")}</h1>
          <p className="text-muted">{acc === 100 ? t("quiz.perfect") : acc >= 80 ? t("quiz.excellent") : t("quiz.keepGoing")}</p>
          <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Stat label={t("quiz.score")} value={`${n(ok)}/${n(total)}`} />
            <Stat label={t("common.accuracy")} value={`${n(acc)}${lang === "fa" ? "٪" : "%"}`} />
            <Stat label={t("common.avgTime")} value={`${n(avg.toFixed(1))} ${t("common.seconds")}`} />
            <Stat label={t("quiz.duration")} value={mmss(Math.round(summary.dur / 1000))} />
          </div>
          {summary.rec && <p className="mt-4 rounded-xl bg-gold/15 p-3 font-bold text-gold">{t("exams.levelResult", { level: t(`level.${summary.rec}`) })}</p>}
        </div>
        {summary.events.map((e, i) => (
          <div key={i} className={`card font-bold ${e.change > 0 ? "text-good" : "text-muted"}`}>
            {e.change > 0 ? "⬆️ " : "⬇️ "}
            {t(e.change > 0 ? "quiz.levelUp" : "quiz.levelDown", { skill: t(`skill.${e.skill}`), n: e.level })}
          </div>
        ))}
        {summary.ach.map((a) => (
          <div key={a} className="card flex items-center gap-3 border-gold">
            <span className="text-3xl">🏅</span>
            <div>
              <div className="text-xs font-bold text-gold">{t("quiz.newAch")}</div>
              <div className="font-bold">{t(`ach.${a}`)}</div>
              <div className="text-sm text-muted">{t(`ach.${a}.d`)}</div>
            </div>
          </div>
        ))}
        {summary.offline && <p className="text-center text-sm text-muted">{t("quiz.offline")}</p>}
        {wrong.length > 0 && (
          <div className="card">
            <h2 className="mb-3 font-bold">{t("quiz.review")}</h2>
            <ul className="space-y-3">
              {wrong.map((r, i) => (
                <li key={i} className="rounded-xl bg-surface2 p-3 text-sm">
                  <div className="font-bold">{t(`skill.${r.q.skill}`)}</div>
                  <div className="text-good">{t("quiz.answerWas", { a: r.q.expectedLabel })}</div>
                  <div className="text-bad">{t("quiz.yourAnswer", { a: r.answer })}</div>
                  <p className="mt-1 text-muted">{r.q.explain}</p>
                </li>
              ))}
            </ul>
          </div>
        )}
        <div className="flex gap-2">
          <Link href={cfg.backHref} className="btn btn-ghost flex-1">
            {t("common.back")}
          </Link>
          <button onClick={start} className="btn btn-gold flex-1">
            🔁 {t("common.again")}
          </button>
        </div>
      </div>
    );
  }

  if (!q) return null;
  const cols = q.kind === "rhythm" ? "grid-cols-1 sm:grid-cols-2" : q.options.length > 8 ? "grid-cols-3 sm:grid-cols-4" : q.options.length > 4 || q.options[0]?.label.length < 8 ? "grid-cols-2 sm:grid-cols-3" : "grid-cols-2";
  const targetMidis = q.target ?? [];
  const lo = Math.max(21, (q.centerMidi ?? 60) - 12);
  const hi = Math.min(108, lo + 36);
  return (
    <div className="mx-auto max-w-2xl space-y-4">
      <div className="flex items-center justify-between gap-2 text-sm">
        <Link href={cfg.backHref} className="btn btn-ghost !px-3 !py-1.5" onClick={() => piano.stopAll()}>
          ✕
        </Link>
        <span className="chip">
          {t("common.question")} {n(idx + 1)} / {n(count)}
        </span>
        <span className="chip num">⏱ {mmss(elapsed)}</span>
        {cfg.mode === "exam" && q.kind !== "staff" && <span className="chip">🔁 {n(replays)}</span>}
      </div>
      <div className="h-1.5 overflow-hidden rounded-full bg-surface2">
        <div className="h-full bg-gold transition-all" style={{ width: `${(idx / count) * 100}%` }} />
      </div>
      {left !== null && (
        <div className="h-2 overflow-hidden rounded-full bg-surface2">
          <div className={`h-full transition-all ${left < 5 ? "bg-bad" : "bg-good"}`} style={{ width: `${(left / (cfg.timeLimit || 1)) * 100}%` }} />
        </div>
      )}

      <div className="card space-y-4 text-center">
        <div className="flex items-center justify-center gap-2 text-xs font-bold text-muted">
          <span className="chip">{t(`skill.${q.skill}`)}</span>
          <span className="chip">
            {t("common.level")} {n(q.difficulty)}
          </span>
        </div>
        <h2 className="text-lg font-bold">{t(q.promptKey)}</h2>

        {q.kind !== "staff" && (
          <div className="flex flex-col items-center gap-2">
            <button
              onClick={replay}
              disabled={cfg.mode === "exam" && !fb && replays <= 0}
              className={`grid h-28 w-28 place-items-center rounded-full bg-gold text-5xl text-goldink shadow-lg ${playing ? "animate-pulse" : ""}`}
              aria-label={t("common.replay")}
            >
              {playing ? "🔊" : "▶"}
            </button>
            <span className="text-xs text-muted">{t("common.replay")}</span>
          </div>
        )}
        {q.kind === "staff" && q.staff && (
          <Staff clef={q.staff.clef} keysig={q.staff.keysig} columns={[{ notes: q.staff.notes, state: fb ? (fb.correct ? "done" : "wrong") : "todo" }]} />
        )}
        {q.kind === "staff" && usePiano && !fb && q.target && (
          <p className="text-sm text-muted">{q.target.length > 1 ? t("q.chordHint") : t("q.pianoHint")}</p>
        )}
      </div>

      {q.kind === "staff" && usePiano && q.target ? (
        <Keyboard
          lo={lo}
          hi={hi}
          center={q.centerMidi ? q.centerMidi + 6 : 66}
          pressed={fb ? undefined : pressed}
          good={fb ? targetMidis : undefined}
          bad={fb?.wrongMidis}
          onDown={onNote}
          onUp={onNoteOff}
          sound={!fb && settings.inputMode === "screen"}
        />
      ) : (
        <div className={`grid gap-3 ${cols}`}>
          {q.options.map((o) => {
            const state = fb ? (o.id === q.correctId ? "opt-good" : o.id === fb.selectedId ? "opt-bad" : "opacity-60") : "";
            return (
              <button key={o.id} disabled={!!fb} onClick={() => choose(o.id)} className={`opt ${state}`}>
                {o.tokens ? <RhythmView tokens={o.tokens} unit={26} /> : o.label}
              </button>
            );
          })}
        </div>
      )}

      {fb && (
        <div className={`card pop border-2 ${fb.correct ? "!border-good" : "!border-bad"}`}>
          <div className={`text-lg font-bold ${fb.correct ? "text-good" : "text-bad"}`}>
            {fb.correct ? "✓ " : "✗ "}
            {fb.timeout ? t("quiz.timeout") : fb.correct ? t("quiz.correct") : t("quiz.wrong")}
          </div>
          {!fb.correct && <div className="mt-1 font-bold">{t("quiz.answerWas", { a: q.expectedLabel })}</div>}
          {showExplain ? (
            <p className="mt-2 text-sm leading-7 text-muted">{q.explain}</p>
          ) : null}
          {q.kind === "rhythm" && (
            <div className="mt-3">
              <RhythmView tokens={q.options.find((o) => o.id === q.correctId)?.tokens ?? []} active />
            </div>
          )}
          <div className="mt-4 flex gap-2">
            {q.play.length > 0 && (
              <button onClick={() => doPlay(q.play, false)} className="btn btn-ghost">
                🔊 {t("common.playCorrect")}
              </button>
            )}
            <button onClick={next} className="btn btn-gold flex-1">
              {idx + 1 >= count ? t("common.finish") : t("common.next")} ›
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl bg-surface2 p-3">
      <div className="num text-xl font-bold text-gold">{value}</div>
      <div className="text-xs text-muted">{label}</div>
    </div>
  );
}
