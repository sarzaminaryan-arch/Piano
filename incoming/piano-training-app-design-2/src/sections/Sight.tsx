"use client";

import { useState } from "react";
import type { Kind } from "@/lib/engine";
import { fullName, spell, type Clef } from "@/lib/music";
import { useApp } from "@/lib/store";
import { useTrainer } from "@/lib/useTrainer";
import { GrandStaff, Staff } from "@/components/Staff";
import { Keyboard } from "@/components/Keyboard";
import { Eyebrow, SectionHead, Stat } from "@/components/ui";

const CLEFS: (Clef | "auto")[] = ["auto", "treble", "bass"];

export function Sight() {
  const { t, lang, noteSystem, stats } = useApp();
  const [clef, setClef] = useState<Clef | "auto">("auto");
  const trainer = useTrainer("sight" as Kind, { clef });
  const { q, answered, choice, answer, next, session, difficulty } = trainer;

  const midi = q?.midis[0] ?? null;
  const shownClef: Clef = clef === "auto" ? (midi != null && midi < 60 ? "bass" : "treble") : clef;
  const avg = session.total ? Math.round(session.ms / session.total) : 0;
  const skillStat = stats.bySkill.sight;

  const revealMidi = answered && midi != null ? midi : null;
  const answeredByMidi = (m: number) => {
    if (answered || midi == null) return;
    answer(spell(m).id);
  };

  return (
    <section>
      <SectionHead
        index={3}
        title={t("sight.title")}
        caption={t("sight.caption")}
        right={
          <div className="flex flex-wrap gap-6">
            <Stat value={`${session.total}`} label={t("common.answered")} />
            <Stat
              value={session.total ? `${Math.round((session.correct / session.total) * 100)}%` : "—"}
              label={t("common.accuracy")}
              tone="var(--brass)"
            />
            <Stat value={avg ? `${(avg / 1000).toFixed(1)}s` : "—"} label={t("common.avgResponse")} />
          </div>
        }
      />

      <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_264px]">
        <div className="panel p-5 sm:p-7">
          <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap gap-2" role="tablist" aria-label={t("sight.clef")}>
              {CLEFS.map((c) => (
                <button
                  key={c}
                  type="button"
                  role="tab"
                  aria-selected={clef === c}
                  onClick={() => setClef(c)}
                  className="chip !min-h-0 !flex-row !px-4 !py-2 text-[13px]"
                  data-state={clef === c ? "correct" : undefined}
                >
                  {c === "auto" ? t("sight.grand") : c === "treble" ? t("sight.treble") : t("sight.bass")}
                </button>
              ))}
            </div>
            <div className="metric text-[12px] text-[var(--muted)]">
              {t("home.level")} L{difficulty} · {t("sight.progressive")}
            </div>
          </div>

          <div className="rounded-sm px-2 py-4 sm:px-6" style={{ background: "var(--panel-2)", border: "1px solid var(--hair)" }}>
            <div className="mb-1 flex items-center justify-between px-1">
              <Eyebrow>{t("sight.target")}</Eyebrow>
              <span className="caption">{t("sight.byKeyboard")}</span>
            </div>
            {clef === "auto" ? (
              <GrandStaff midi={midi} prefer={q?.prefer} ghost={revealMidi != null && !answered ? null : null} />
            ) : (
              <Staff midi={midi} clef={clef} prefer={q?.prefer} />
            )}
          </div>

            {/* note-name fallback */}
          <div className="mt-5 grid grid-cols-3 gap-2.5 sm:grid-cols-4 lg:grid-cols-7">
            {q?.options.map((o) => {
              const isAnswer = o.id === q.answer;
              const state = answered ? (isAnswer ? "correct" : o.id === choice ? "wrong" : undefined) : undefined;
              return (
                <button
                  key={o.id}
                  type="button"
                  disabled={answered}
                  onClick={() => answer(o.id)}
                  data-state={state}
                  className="chip"
                >
                  <span className="text-[17px] font-bold">{o.label}</span>
                  {o.sub && <span className="text-[11px] font-normal text-[var(--muted)]">{o.sub}</span>}
                </button>
              );
            })}
          </div>

          {/* keyboard */}
          <div className="mt-6">
            <div className="mb-2 flex items-center justify-between">
              <Eyebrow>{t("sight.byKeyboard")}</Eyebrow>
              {revealMidi != null && (
                <span className="metric text-[12px]" style={{ color: "var(--brass)" }}>
                  {fullName(revealMidi, noteSystem, q?.prefer)}
                </span>
              )}
            </div>
            <Keyboard
              low={43}
              high={79}
              height={126}
              reveal={revealMidi}
              showNames={false}
              onKey={answeredByMidi}
            />
          </div>

          {answered && q && (
            <div className="anim-rise mt-5 flex flex-wrap items-start justify-between gap-4 border-t border-[var(--hair)] pt-4">
              <div className="max-w-2xl">
                <Eyebrow>{t("common.explanation")}</Eyebrow>
                <p className="mt-1.5 text-[14.5px] leading-relaxed">
                  <strong style={{ color: choice === q.answer ? "var(--brass)" : "var(--copper)" }}>
                    {choice === q.answer ? t("common.correct") : t("common.wrong")}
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
            <Eyebrow>{t("sight.rangeNote")}</Eyebrow>
            <div className="mt-3 space-y-3">
              <div className="flex items-baseline justify-between">
                <span className="text-[12.5px] text-[var(--muted)]">{t("sight.treble")}</span>
                <span className="metric text-[15px]" style={{ color: "var(--brass)" }}>
                  {skillStat ? `${Math.round(skillStat.accuracy * 100)}%` : "—"}
                </span>
              </div>
              <div className="flex items-baseline justify-between">
                <span className="text-[12.5px] text-[var(--muted)]">{t("sight.ledger")}</span>
                <span className="metric text-[15px]">{session.total ? `${avg}ms` : "—"}</span>
              </div>
              <div className="flex items-baseline justify-between">
                <span className="text-[12.5px] text-[var(--muted)]">{t("sight.accidental")}</span>
                <span className="metric text-[15px]">{t(`skills.sight`)}</span>
              </div>
            </div>
          </div>

          <div className="panel p-4">
            <Eyebrow>{t("common.explanation")}</Eyebrow>
            <p className="mt-2 text-[12.5px] leading-relaxed text-[var(--muted)]">
              {t("sight.rangeNote")} {t("common.noReveal")}
            </p>
          </div>

          <div className="panel p-4">
            <Eyebrow>{t("home.mastery")}</Eyebrow>
            <p className="metric mt-2 text-[28px] font-semibold" style={{ color: "var(--brass)" }}>
              {skillStat ? `${Math.round(skillStat.accuracy * 100)}%` : "0%"}
            </p>
            <p className="text-[12px] text-[var(--muted)]">
              {skillStat ? `${skillStat.correct}/${skillStat.attempts}` : t("progress.noData")}
            </p>
          </div>
        </aside>
      </div>
    </section>
  );
}
