"use client";

import { defaultClef, fullName, spell } from "@/lib/music";
import type { Kind } from "@/lib/engine";
import { useApp } from "@/lib/store";
import { useTrainer } from "@/lib/useTrainer";
import { Staff } from "@/components/Staff";
import { Eyebrow, SectionHead, Stat } from "@/components/ui";

const KINDS: Kind[] = ["note", "interval", "chord", "melody"];

export function Ear() {
  const { t, lang, noteSystem, stats } = useApp();
  const trainer = useTrainer("note");
  const { q, answered, choice, answer, next, play, playing, session, kind, setKind } = trainer;

  const heard = q ? q.midis.map((m) => fullName(m, noteSystem, q.prefer ?? "sharp")) : [];
  const avg = session.total ? Math.round(session.ms / session.total) : 0;

  return (
    <section>
      <SectionHead
        index={2}
        title={t("ear.title")}
        caption={t("ear.caption")}
        right={
          <div className="flex flex-wrap gap-6">
            <Stat value={`${session.total}`} label={t("ear.count")} />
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
          {/* skill selector */}
          <div className="mb-5 flex flex-wrap gap-2" role="tablist" aria-label={t("ear.title")}>
            {KINDS.map((k) => (
              <button
                key={k}
                type="button"
                role="tab"
                aria-selected={kind === k}
                onClick={() => setKind(k)}
                className="chip !min-h-0 !flex-row !gap-2 !px-4 !py-2 text-[13px]"
                data-state={kind === k ? "correct" : undefined}
              >
                <span>{t(`ear.kinds.${k}`)}</span>
                <span className="metric text-[10px] opacity-70">0{KINDS.indexOf(k) + 1}</span>
              </button>
            ))}
          </div>

          <p className="mb-5 text-[13.5px] leading-relaxed text-[var(--muted)]">
            {t(`ear.kindHelp.${kind}`)} {t("common.noReveal")}
          </p>

          {/* sound plate */}
          <div className="flex flex-col items-center gap-4 py-2">
            <button
              type="button"
              onClick={play}
              aria-label={answered ? t("common.replay") : t("common.play")}
              className="group relative flex h-44 w-44 items-center justify-center rounded-full transition-transform active:scale-[0.98]"
              style={{
                border: "1px solid var(--hair)",
                background:
                  "radial-gradient(circle at 32% 26%, rgba(216,169,58,0.20), transparent 62%), var(--panel-2)",
                boxShadow: playing ? "0 0 44px -10px var(--brass)" : "var(--shadow)",
              }}
            >
              <svg viewBox="0 0 176 176" className="absolute inset-0 h-full w-full" aria-hidden="true">
                <circle
                  cx="88"
                  cy="88"
                  r="80"
                  fill="none"
                  stroke="var(--brass)"
                  strokeWidth="1"
                  strokeDasharray="2 7"
                  opacity={playing ? 0.95 : 0.5}
                  className={playing ? "anim-pulse" : ""}
                />
                <circle cx="88" cy="88" r="66" fill="none" stroke="var(--hair)" strokeWidth="1" />
                {Array.from({ length: 36 }).map((_, i) => {
                  const a = (i / 36) * Math.PI * 2;
                  const inner = 70;
                  const outer = i % 3 === 0 ? 78 : 74;
                  return (
                    <line
                      key={i}
                      x1={88 + Math.cos(a) * inner}
                      y1={88 + Math.sin(a) * inner}
                      x2={88 + Math.cos(a) * outer}
                      y2={88 + Math.sin(a) * outer}
                      stroke="currentColor"
                      strokeWidth="1"
                      opacity="0.35"
                    />
                  );
                })}
              </svg>
              <svg viewBox="0 0 24 24" className="relative h-12 w-12" aria-hidden="true">
                <path d="M8 5.5 L18.5 12 L8 18.5 Z" fill="var(--brass)" />
              </svg>
            </button>

            <div className="flex items-center gap-3 text-center">
              <span className="caption">{answered ? t("ear.reveal") : t("common.waiting")}</span>
            </div>

            {/* the engraving: the note appears only AFTER the answer */}
            {answered && q?.kind === "note" && (
              <div className="anim-engrave w-full max-w-[560px]" key={q.midis[0]}>
                <Staff midi={q.midis[0]} clef={defaultClef(q.midis[0])} prefer={q.prefer} />
              </div>
            )}

            {answered && q && q.kind !== "note" && (
              <div className="anim-rise flex flex-wrap items-center justify-center gap-2">
                <span className="caption me-1">{t("ear.heard")}:</span>
                {heard.map((h, i) => (
                  <span
                    key={`${h}-${i}`}
                    className="metric rounded-sm px-2.5 py-1 text-[13px]"
                    style={{ background: "var(--brass-soft)", color: "var(--brass)", border: "1px solid var(--hair)" }}
                  >
                    {h}
                  </span>
                ))}
              </div>
            )}
          </div>

          {/* answer grid */}
          <div className="mt-6 grid grid-cols-2 gap-2.5 sm:grid-cols-3 lg:grid-cols-4">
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
                  <span className="text-[17px] font-bold leading-tight">{o.label}</span>
                  {o.sub && <span className="text-[11px] font-normal text-[var(--muted)]">{o.sub}</span>}
                </button>
              );
            })}
          </div>

          {/* explanation */}
          {answered && q && (
            <div className="anim-rise mt-5 border-t border-[var(--hair)] pt-4">
              <div className="flex flex-wrap items-start justify-between gap-4">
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
            </div>
          )}
        </div>

        {/* ledger rail */}
        <aside className="sticky top-4 h-max space-y-4">
          <div className="panel p-4">
            <Eyebrow>{t("ear.title")} · live</Eyebrow>
            <div className="mt-3 space-y-3">
              <Row label={t("common.answered")} value={String(session.total)} />
              <Row
                label={t("common.accuracy")}
                value={session.total ? `${Math.round((session.correct / session.total) * 100)}%` : "—"}
                tone="var(--brass)"
              />
              <Row label={t("common.avgResponse")} value={avg ? `${(avg / 1000).toFixed(2)}s` : "—"} />
              <Row label={t("home.level")} value={`L${trainer.difficulty}`} />
            </div>
          </div>

          <div className="panel p-4">
            <Eyebrow>{t("home.mastery")}</Eyebrow>
            <div className="mt-3 space-y-3">
              {KINDS.map((k) => {
                const s = stats.bySkill[k];
                const v = s ? s.accuracy : 0;
                return (
                  <div key={k}>
                    <div className="flex items-baseline justify-between text-[12.5px]">
                      <span>{t(`ear.kinds.${k}`)}</span>
                      <span className="metric text-[var(--muted)]">{s ? Math.round(v * 100) : 0}%</span>
                    </div>
                    <div className="mt-1 h-[5px] w-full overflow-hidden rounded-full" style={{ background: "var(--panel-2)", boxShadow: "inset 0 0 0 1px var(--hair)" }}>
                      <div
                        className="h-full transition-[width] duration-500"
                        style={{ width: `${v * 100}%`, background: v >= 0.6 ? "var(--brass)" : "var(--copper)" }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="panel p-4">
            <Eyebrow>{t("ear.kinds.note")}</Eyebrow>
            <p className="mt-2 text-[12.5px] leading-relaxed text-[var(--muted)]">
              {q ? spell(q.midis[0]).letter : "—"} · {noteSystem === "fa" ? t("noteFa") : t("noteEn")}
            </p>
          </div>
        </aside>
      </div>
    </section>
  );
}

function Row({ label, value, tone }: { label: string; value: string; tone?: string }) {
  return (
    <div className="flex items-baseline justify-between border-b border-[var(--hair)] pb-2 last:border-0 last:pb-0">
      <span className="text-[12.5px] text-[var(--muted)]">{label}</span>
      <span className="metric text-[15px] font-semibold" style={{ color: tone }}>
        {value}
      </span>
    </div>
  );
}
