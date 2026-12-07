"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { generate, playQuestion, type Kind, type Question, skillEn, skillFa } from "@/lib/engine";
import { useApp } from "@/lib/store";
import { playChord, playIntervalPair, playNote, playSequence } from "@/lib/audio";
import { defaultClef } from "@/lib/music";
import { Staff } from "@/components/Staff";
import { Eyebrow, SectionHead, Stat } from "@/components/ui";

const KIND_CYCLE: Kind[] = ["note", "interval", "chord", "sight", "melody", "note", "sight", "interval", "chord", "note", "melody", "sight", "note", "interval", "chord"];

const AUDIO = {
  note: (m: number) => playNote(m),
  chord: (ms: number[]) => playChord(ms),
  seq: (ms: number[]) => playSequence(ms, 0.5),
  pair: (a: number, b: number) => playIntervalPair(a, b),
};

type Screen = "menu" | "running" | "result";

export function Exams() {
  const { t, noteSystem, lang, logAttempt, go } = useApp();
  const [screen, setScreen] = useState<Screen>("menu");
  const [questions, setQuestions] = useState<Question[]>([]);
  const [index, setIndex] = useState(0);
  const [picked, setPicked] = useState<string | null>(null);
  const [results, setResults] = useState<{ correct: boolean; skill: string }[]>([]);
  const [left, setLeft] = useState(0);
  const [total, setTotal] = useState(0);
  const qStart = useRef(0);

  const build = useCallback(
    (count: number, seconds: number) => {
      const recent: string[] = [];
      const qs: Question[] = [];
      for (let i = 0; i < count; i++) {
        const k = KIND_CYCLE[i % KIND_CYCLE.length];
        const q = generate(k, 1 + (i > count / 2 ? 1 : 0), noteSystem, recent);
        recent.push(q.answer);
        if (recent.length > 5) recent.shift();
        qs.push(q);
      }
      setQuestions(qs);
      setIndex(0);
      setPicked(null);
      setResults([]);
      setTotal(seconds);
      setLeft(seconds);
      setScreen("running");
    },
    [noteSystem],
  );

  /* countdown */
  useEffect(() => {
    if (screen !== "running") return;
    const id = window.setInterval(() => {
      setLeft((v) => {
        if (v <= 1) {
          window.clearInterval(id);
          setScreen("result");
          return 0;
        }
        return v - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [screen]);

  /* play the current question */
  useEffect(() => {
    if (screen !== "running") return;
    const q = questions[index];
    if (!q) return;
    qStart.current = performance.now();
    if (q.kind === "sight" || q.kind === "piano") return;
    const id = window.setTimeout(() => playQuestion(q, AUDIO), 250);
    return () => window.clearTimeout(id);
  }, [screen, index, questions]);

  const advance = useCallback(() => {
    setPicked(null);
    setIndex((i) => {
      if (i + 1 >= questions.length) {
        setScreen("result");
        return i;
      }
      return i + 1;
    });
  }, [questions.length]);

  const pick = (id: string) => {
    if (picked || !questions[index]) return;
    const q = questions[index];
    const correct = id === q.answer;
    setPicked(id);
    setResults((r) => [...r, { correct, skill: q.skill }]);
    logAttempt({
      skill: q.skill,
      expected: q.answer,
      given: id,
      correct,
      responseMs: Math.max(60, Math.min(60000, Math.round(performance.now() - (qStart.current || performance.now())))),
      difficulty: q.difficulty,
    });
    window.setTimeout(advance, 620);
  };

  const q = questions[index];
  const correctCount = results.filter((r) => r.correct).length;
  const score = results.length ? correctCount / results.length : 0;
  const pass = score >= 0.7 && results.length >= 5;

  const bySkill = results.reduce<Record<string, { c: number; n: number }>>((acc, r) => {
    acc[r.skill] = acc[r.skill] ?? { c: 0, n: 0 };
    acc[r.skill].n++;
    if (r.correct) acc[r.skill].c++;
    return acc;
  }, {});

  const weakest = Object.entries(bySkill).sort((a, b) => a[1].c / a[1].n - b[1].c / b[1].n)[0];

  if (screen === "menu") {
    return (
      <section>
        <SectionHead index={5} title={t("exams.title")} caption={t("exams.caption")} />
        <div className="grid gap-4 md:grid-cols-2">
          {[
            { key: "quick", count: 10, secs: 90 },
            { key: "level", count: 15, secs: 150 },
          ].map((e) => (
            <div key={e.key} className="panel flex flex-col p-6">
              <Eyebrow>0{e.key === "quick" ? 1 : 2}</Eyebrow>
              <h2 className="mt-1 text-2xl font-extrabold">{t(`exams.${e.key}`)}</h2>
              <p className="caption mt-1">{t(`exams.${e.key}Help`)}</p>
              <ul className="mt-4 space-y-1.5 text-[13px] text-[var(--muted)]">
                {["note", "interval", "chord", "sight", "melody"].map((s) => (
                  <li key={s} className="flex items-center justify-between border-b border-[var(--hair)] pb-1.5">
                    <span>{lang === "fa" ? skillFa(s) : skillEn(s)}</span>
                    <span className="metric text-[11px]">·</span>
                  </li>
                ))}
              </ul>
              <button
                type="button"
                className="btn btn-gold mt-5 w-full"
                onClick={() => build(e.count, e.secs)}
              >
                {t("exams.start")}
              </button>
            </div>
          ))}
        </div>
      </section>
    );
  }

  if (screen === "result") {
    const pct = Math.round(score * 100);
    return (
      <section>
        <SectionHead index={5} title={t("exams.finished")} caption={t("exams.caption")} />
        <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_320px]">
          <div className="panel p-7">
            <Eyebrow>{t("exams.finished")}</Eyebrow>
            <div className="mt-2 flex flex-wrap items-end gap-5">
              <div
                className="metric leading-none"
                style={{ fontSize: "clamp(64px, 14vw, 132px)", fontWeight: 600, color: pass ? "var(--brass)" : "var(--copper)" }}
              >
                {pct}
                <span className="text-[0.35em]">%</span>
              </div>
              <div className="pb-3">
                <div className="text-lg font-bold" style={{ color: pass ? "var(--brass)" : "var(--copper)" }}>
                  {pass ? t("exams.pass") : t("common.wrong")}
                </div>
                <div className="metric text-[13px] text-[var(--muted)]">
                  {correctCount} / {results.length || questions.length} · {t("common.answered")}
                </div>
              </div>
            </div>

            <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-3">
              {Object.entries(bySkill).map(([s, v]) => (
                <div key={s} className="border-t border-[var(--hair)] pt-3">
                  <div className="metric text-2xl" style={{ color: v.c / v.n >= 0.7 ? "var(--brass)" : "var(--copper)" }}>
                    {Math.round((v.c / v.n) * 100)}%
                  </div>
                  <div className="mt-1 text-[12px] text-[var(--muted)]">{lang === "fa" ? skillFa(s) : skillEn(s)}</div>
                  <div className="metric text-[11px] text-[var(--muted)]">
                    {v.c}/{v.n}
                  </div>
                </div>
              ))}
            </div>

            <div className="mt-7 flex flex-wrap gap-3">
              <button type="button" className="btn btn-gold" onClick={() => build(questions.length || 10, total || 90)}>
                {t("common.retry")}
              </button>
              {weakest && (
                <button
                  type="button"
                  className="btn"
                  onClick={() => go(weakest[0] === "sight" || weakest[0] === "piano" ? weakest[0] : "ear")}
                >
                  {t("exams.revisit")}
                </button>
              )}
              <button type="button" className="btn" onClick={() => setScreen("menu")}>
                {t("common.back")}
              </button>
            </div>
          </div>

          <div className="panel p-5">
            <Eyebrow>{t("exams.bySkill")}</Eyebrow>
            <div className="mt-3 space-y-3">
              {Object.entries(bySkill).map(([s, v]) => (
                <div key={s}>
                  <div className="flex items-baseline justify-between text-[12.5px]">
                    <span>{lang === "fa" ? skillFa(s) : skillEn(s)}</span>
                    <span className="metric">{v.c}/{v.n}</span>
                  </div>
                  <div className="mt-1 h-[5px] w-full overflow-hidden rounded-full" style={{ background: "var(--panel-2)", boxShadow: "inset 0 0 0 1px var(--hair)" }}>
                    <div className="h-full" style={{ width: `${(v.c / v.n) * 100}%`, background: v.c / v.n >= 0.7 ? "var(--brass)" : "var(--copper)" }} />
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>
    );
  }

  /* ---- running ---- */
  const timePct = total ? (left / total) * 100 : 0;
  return (
    <section>
      <SectionHead
        index={5}
        title={t("exams.inProgress")}
        caption={`${t("common.question")} ${index + 1} ${t("common.of")} ${questions.length}`}
        right={
          <div className="flex items-center gap-5">
            <div className="text-end">
              <div className="metric text-4xl font-semibold" style={{ color: left <= 10 ? "var(--copper)" : "var(--brass)" }}>
                {String(Math.floor(left / 60)).padStart(2, "0")}:{String(left % 60).padStart(2, "0")}
              </div>
              <div className="text-[11px] text-[var(--muted)]">{t("common.timeLeft")}</div>
            </div>
            <button type="button" className="btn" onClick={() => setScreen("result")}>
              {t("exams.abandon")}
            </button>
          </div>
        }
      />

      <div className="mb-4 h-[6px] w-full overflow-hidden rounded-full" style={{ background: "var(--panel-2)", boxShadow: "inset 0 0 0 1px var(--hair)" }}>
        <div className="h-full transition-[width] duration-500" style={{ width: `${timePct}%`, background: "var(--brass)" }} />
      </div>

      <div className="panel p-5 sm:p-7">
        {q && (
          <>
            <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
              <Eyebrow>{lang === "fa" ? skillFa(q.skill) : skillEn(q.skill)}</Eyebrow>
              <span className="metric text-[12px] text-[var(--muted)]">
                {q.kind === "sight" ? t("sight.target") : t("ear.title")}
              </span>
            </div>

            {q.kind === "sight" ? (
              <div className="rounded-sm px-2 py-4" style={{ background: "var(--panel-2)", border: "1px solid var(--hair)" }}>
                <Staff midi={q.midis[0]} clef={q.clef ?? defaultClef(q.midis[0])} prefer={q.prefer} />
              </div>
            ) : (
              <div className="flex flex-col items-center gap-3 py-4">
                <button
                  type="button"
                  className="btn btn-gold !px-8 !py-3"
                  onClick={() => playQuestion(q, AUDIO)}
                >
                  ▶ {t("common.play")}
                </button>
                <span className="caption">{t("common.noReveal")}</span>
              </div>
            )}

            <div className="mt-5 grid grid-cols-2 gap-2.5 sm:grid-cols-3 lg:grid-cols-4">
              {q.options.map((o) => {
                const state = picked ? (o.id === q.answer ? "correct" : o.id === picked ? "wrong" : undefined) : undefined;
                return (
                  <button key={o.id} type="button" className="chip" disabled={!!picked} data-state={state} onClick={() => pick(o.id)}>
                    <span className="text-[16px] font-bold">{o.label}</span>
                    {o.sub && <span className="text-[11px] font-normal text-[var(--muted)]">{o.sub}</span>}
                  </button>
                );
              })}
            </div>

            <div className="mt-4 flex items-center justify-between text-[12.5px] text-[var(--muted)]">
              <span>
                {t("common.correct")}: {correctCount} · {t("common.answered")}: {results.length}
              </span>
              <span className="metric">{noteSystem === "fa" ? t("noteFa") : t("noteEn")}</span>
            </div>
          </>
        )}
      </div>
    </section>
  );
}
