"use client";

import { coachAdvice, SKILL_ORDER, skillEn, skillFa, type Skill } from "@/lib/engine";
import { useApp } from "@/lib/store";
import { Eyebrow, Meter, SectionHead, Stat } from "@/components/ui";

export function Progress() {
  const { t, lang, stats, attempts, seedDemo, clearData } = useApp();

  const advice = coachAdvice(stats);

  /* last seven days */
  const days = Array.from({ length: 7 }).map((_, i) => {
    const d = new Date(Date.now() - (6 - i) * 86400000);
    const key = d.toISOString().slice(0, 10);
    const found = stats.days.find((x) => x.date === key);
    return {
      key,
      count: found?.count ?? 0,
      label: d.toLocaleDateString(lang === "fa" ? "fa-IR" : "en-US", { weekday: "short" }),
    };
  });
  const maxDay = Math.max(1, ...days.map((d) => d.count));
  const weekTotal = days.reduce((s, d) => s + d.count, 0);

  /* repeated mistakes: expected -> given */
  const mistakes = new Map<string, number>();
  for (const a of attempts) {
    if (a.correct || !a.expected || a.expected === "—") continue;
    const k = `${a.expected} → ${a.given}`;
    mistakes.set(k, (mistakes.get(k) ?? 0) + 1);
  }
  const topMistakes = [...mistakes.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5);

  const best = stats.days.reduce((b, d) => (d.count > b.count ? d : b), { date: "—", count: 0, correct: 0 });
  const recent = attempts.slice(-40);
  const recentAcc = recent.length ? recent.filter((a) => a.correct).length / recent.length : 0;
  const older = attempts.slice(-120, -40);
  const olderAcc = older.length ? older.filter((a) => a.correct).length / older.length : 0;
  const trend = recentAcc - olderAcc;

  return (
    <section>
      <SectionHead
        index={6}
        title={t("progress.title")}
        caption={t("progress.caption")}
        right={
          <div className="flex flex-wrap gap-6">
            <Stat value={stats.total ? `${Math.round(stats.accuracy * 100)}%` : "—"} label={t("home.accuracy")} tone="var(--brass)" />
            <Stat value={stats.avgMs ? `${(stats.avgMs / 1000).toFixed(2)}s` : "—"} label={t("progress.response")} />
            <Stat value={String(stats.total)} label={t("progress.attempts")} />
          </div>
        }
      />

      {stats.total === 0 ? (
        <div className="panel flex flex-col items-start gap-3 p-8">
          <Eyebrow>{t("progress.title")}</Eyebrow>
          <h2 className="text-2xl font-extrabold">{t("progress.noData")}</h2>
          <p className="max-w-lg text-[14.5px] leading-relaxed text-[var(--muted)]">{t("progress.noDataHelp")}</p>
          <div className="mt-1 flex flex-wrap gap-3">
            <button type="button" className="btn btn-gold" onClick={seedDemo}>
              {t("progress.seed")}
            </button>
          </div>
          <p className="caption">{t("progress.seedNote")}</p>
        </div>
      ) : (
        <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_300px]">
          <div className="space-y-6">
            {/* weekly chart */}
            <div className="panel p-6">
              <div className="flex flex-wrap items-end justify-between gap-3">
                <div>
                  <Eyebrow>{t("progress.weekly")}</Eyebrow>
                  <div className="mt-1.5 flex items-baseline gap-3">
                    <span className="metric leading-none" style={{ fontSize: "clamp(52px, 9vw, 84px)", fontWeight: 600 }}>
                      {weekTotal}
                    </span>
                    <span className="text-[14px] text-[var(--muted)]">{t("progress.attempts")}</span>
                  </div>
                </div>
                <div className="text-end">
                  <div className="metric text-xl" style={{ color: trend >= 0 ? "var(--brass)" : "var(--copper)" }}>
                    {trend >= 0 ? "▲" : "▼"} {Math.abs(Math.round(trend * 100))}%
                  </div>
                  <div className="text-[11.5px] text-[var(--muted)]">{t("progress.trend")}</div>
                </div>
              </div>

              <div className="mt-6 flex h-[150px] items-end gap-2 sm:gap-3">
                {days.map((d) => (
                  <div key={d.key} className="flex flex-1 flex-col items-center gap-2">
                    <span className="metric text-[11px] text-[var(--muted)]">{d.count || ""}</span>
                    <div
                      className="w-full rounded-t-sm transition-[height] duration-500"
                      style={{
                        height: `${Math.max(3, (d.count / maxDay) * 104)}px`,
                        background: d.count === maxDay && d.count > 0 ? "var(--brass)" : "var(--hair)",
                      }}
                      title={`${d.key}: ${d.count}`}
                    />
                    <span className="text-[11px] text-[var(--muted)]">{d.label}</span>
                  </div>
                ))}
              </div>
            </div>

            {/* mastery */}
            <div className="panel p-6">
              <Eyebrow>{t("progress.mastery")}</Eyebrow>
              <div className="mt-4 space-y-4">
                {SKILL_ORDER.map((s) => {
                  const st = stats.bySkill[s];
                  return (
                    <Meter
                      key={s}
                      value={st ? st.accuracy : 0}
                      label={lang === "fa" ? skillFa(s) : skillEn(s)}
                      sub={
                        st
                          ? `${st.correct}/${st.attempts} · ${(st.avgMs / 1000).toFixed(1)}s · ${t("common.answered")}`
                          : t("progress.noData")
                      }
                      tone={st && st.accuracy < 0.6 ? "copper" : "brass"}
                    />
                  );
                })}
              </div>
            </div>

            {/* mistakes */}
            <div className="panel p-6">
              <Eyebrow>{t("progress.errors")}</Eyebrow>
              {topMistakes.length === 0 ? (
                <p className="mt-3 text-[14px] text-[var(--muted)]">—</p>
              ) : (
                <ul className="mt-3 space-y-2">
                  {topMistakes.map(([k, n]) => (
                    <li key={k} className="flex items-center justify-between border-b border-[var(--hair)] pb-2 text-[14px]">
                      <span className="metric">{k}</span>
                      <span className="metric text-[13px]" style={{ color: "var(--copper)" }}>
                        ×{n}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>

          {/* ledger */}
          <aside className="space-y-6 lg:sticky lg:top-4 lg:h-max">
            <div className="panel p-5" style={{ borderColor: "var(--brass)" }}>
              <Eyebrow>{t("progress.coachTitle")}</Eyebrow>
              <p className="mt-2.5 text-[14.5px] leading-relaxed">{advice.text[lang] || t("home.coachEmpty")}</p>
            </div>

            <div className="panel p-5">
              <Eyebrow>{t("progress.bestDay")}</Eyebrow>
              <div className="metric mt-2 text-3xl" style={{ color: "var(--brass)" }}>
                {best.count}
              </div>
              <div className="text-[12.5px] text-[var(--muted)]">{best.date}</div>
            </div>

            <div className="panel p-5">
              <Eyebrow>{t("home.mastery")}</Eyebrow>
              <div className="mt-3 space-y-2.5">
                <Line label={t("home.accuracy")} value={`${Math.round(stats.accuracy * 100)}%`} />
                <Line label={t("home.avgResponse")} value={`${(stats.avgMs / 1000).toFixed(2)}s`} />
                <Line label={t("home.streak")} value={`${stats.streak}`} />
                <Line
                  label={t("home.strongest")}
                  value={
                    Object.values(stats.bySkill).sort((a, b) => b.accuracy - a.accuracy)[0]
                      ? lang === "fa"
                        ? skillFa(Object.values(stats.bySkill).sort((a, b) => b.accuracy - a.accuracy)[0].skill)
                        : skillEn(Object.values(stats.bySkill).sort((a, b) => b.accuracy - a.accuracy)[0].skill)
                      : "—"
                  }
                />
              </div>
            </div>

            <div className="flex flex-col gap-2">
              <button type="button" className="btn" onClick={seedDemo}>
                {t("progress.seed")}
              </button>
              <button
                type="button"
                className="btn"
                onClick={() => {
                  if (confirm(t("progress.clear") + "?")) clearData();
                }}
                style={{ color: "var(--copper)" }}
              >
                {t("progress.clear")}
              </button>
              <p className="caption">{t("progress.seedNote")}</p>
            </div>
          </aside>
        </div>
      )}
    </section>
  );
}

function Line({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-baseline justify-between border-b border-[var(--hair)] pb-2 last:border-0 last:pb-0">
      <span className="text-[12.5px] text-[var(--muted)]">{label}</span>
      <span className="metric text-[15px] font-semibold">{value}</span>
    </div>
  );
}

export type { Skill };
