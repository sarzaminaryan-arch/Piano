"use client";
import { useApp } from "@/components/AppProvider";
import { coachAdvice } from "@/lib/coach";
import { ALL_SKILLS } from "@/lib/questions";
import { useProgress } from "@/lib/useProgress";

const ACH = ["first_steps", "fifty", "centurion", "perfect", "sharp_ear", "reader", "streak3", "streak7", "all_rounder", "exam_ace", "student"];

export default function Progress() {
  const { t, n, lang } = useApp();
  const { data, error } = useProgress();
  const pc = lang === "fa" ? "٪" : "%";
  if (error) return <p className="text-muted">{t("common.noData")}</p>;
  if (!data) return <p className="text-muted">{t("common.loading")}</p>;
  const mins = Math.round(data.practiceMs / 60000);
  const maxDay = Math.max(1, ...data.weekly.map((w) => w.total));
  const earned = new Set(data.achievements.map((a) => a.code));
  const loc = lang === "fa" ? "fa-IR" : "en-US";
  const stat = (label: string, value: string, sub?: string) => (
    <div className="card !p-3 text-center">
      <div className="num text-2xl font-bold text-gold">{value}</div>
      <div className="text-xs text-muted">{label}</div>
      {sub && <div className="mt-1 text-[10px] leading-4 text-muted">{sub}</div>}
    </div>
  );
  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold">{t("progress.title")}</h1>
        <p className="text-muted">{t("progress.sub")}</p>
      </div>

      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
        {stat(t("progress.overall"), data.accuracy === null ? "—" : `${n(Math.round(data.accuracy * 100))}${pc}`)}
        {stat(t("progress.avgTime"), data.total ? `${n((data.avgMs / 1000).toFixed(1))} ${t("common.seconds")}` : "—")}
        {stat(t("progress.total"), n(data.total))}
        {stat(t("progress.time"), `${n(mins)} ${t("common.minutes")}`)}
        {stat(t("progress.retention"), data.retention === null ? "—" : `${n(Math.round(data.retention * 100))}${pc}`, t("progress.retention.d"))}
      </div>

      <div className="card border-gold/50">
        <div className="mb-1 font-bold text-gold">🧠 {t("home.coach")}</div>
        <p className="leading-7">{coachAdvice(data, t, n)}</p>
        <p className="mt-2 text-xs text-muted">{t("progress.speedAcc")}</p>
      </div>

      <div className="card">
        <h2 className="mb-4 font-bold">{t("progress.weekly")}</h2>
        <div className="flex h-40 items-end gap-2" dir="ltr">
          {data.weekly.map((w) => {
            const acc = w.total ? w.correct / w.total : 0;
            return (
              <div key={w.date} className="flex flex-1 flex-col items-center justify-end gap-1">
                <div className="num text-[11px] text-muted">{w.total ? `${n(Math.round(acc * 100))}${pc}` : ""}</div>
                <div className="flex w-full items-end justify-center" style={{ height: "100px" }}>
                  <div
                    className="w-full max-w-10 rounded-t-lg"
                    style={{
                      height: `${Math.max(w.total ? 6 : 2, (w.total / maxDay) * 100)}%`,
                      background: w.total ? (acc >= 0.85 ? "var(--good)" : acc >= 0.6 ? "var(--gold)" : "var(--bad)") : "var(--line)",
                    }}
                    title={`${w.total}`}
                  />
                </div>
                <div className="text-[11px] text-muted">{new Date(w.date + "T12:00:00Z").toLocaleDateString(loc, { weekday: "short", timeZone: "UTC" })}</div>
                <div className="num text-[11px] font-bold">{n(w.total)}</div>
              </div>
            );
          })}
        </div>
      </div>

      <div className="card">
        <h2 className="mb-3 font-bold">{t("progress.mastery")}</h2>
        <div className="space-y-3">
          {ALL_SKILLS.map((s) => {
            const sk = data.skills.find((x) => x.skill === s);
            const pct = sk ? Math.round(sk.accuracy * 100) : 0;
            return (
              <div key={s}>
                <div className="mb-1 flex items-center justify-between text-sm">
                  <span className="font-medium">{t(`skill.${s}`)}</span>
                  <span className="num text-muted">
                    {sk ? `${n(pct)}${pc} · ${n((sk.avgMs / 1000).toFixed(1))}${lang === "fa" ? " ث" : "s"} · ${t("progress.level", { n: sk.level })}` : "—"}
                  </span>
                </div>
                <div className="h-2.5 overflow-hidden rounded-full bg-surface2">
                  <div className="h-full rounded-full" style={{ width: `${pct}%`, background: pct >= 85 ? "var(--good)" : pct >= 60 ? "var(--gold)" : "var(--bad)" }} />
                </div>
              </div>
            );
          })}
        </div>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <div className="card">
          <h2 className="font-bold">{t("progress.errors")}</h2>
          <p className="mb-3 text-xs text-muted">{t("progress.errors.d")}</p>
          {data.weak.length === 0 ? (
            <p className="text-sm text-muted">{t("progress.noErrors")}</p>
          ) : (
            <ul className="space-y-2">
              {data.weak.map((w) => (
                <li key={w.skill + w.itemKey} className="flex items-center justify-between rounded-xl bg-surface2 px-3 py-2 text-sm">
                  <span>
                    <span className="font-bold">{w.expected}</span>
                    <span className="ms-2 text-xs text-muted">{t(`skill.${w.skill}`)}</span>
                  </span>
                  <span className="num font-bold text-bad">{n(w.wrong)}/{n(w.total)}</span>
                </li>
              ))}
            </ul>
          )}
        </div>
        <div className="card">
          <h2 className="mb-3 font-bold">{t("progress.sessions")}</h2>
          {data.sessions.length === 0 ? (
            <p className="text-sm text-muted">{t("common.noData")}</p>
          ) : (
            <ul className="divide-y divide-line text-sm">
              {data.sessions.map((s) => (
                <li key={s.id} className="flex items-center justify-between py-2">
                  <div>
                    <div className="font-bold">{s.skill === "mixed" || s.skill === "piano" ? t(s.kind === "daily" ? "home.daily" : s.kind === "piece" ? "nav.piano" : `exams.${s.kind}`) : t(`skill.${s.skill}`)}</div>
                    <div className="text-xs text-muted">{new Date(s.createdAt).toLocaleString(loc)}</div>
                  </div>
                  <span className="num font-bold text-gold">{n(s.correct)}/{n(s.total)}</span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div className="card">
        <h2 className="mb-3 font-bold">{t("progress.achievements")}</h2>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
          {ACH.map((a) => (
            <div key={a} className={`rounded-xl border p-3 ${earned.has(a) ? "border-gold bg-gold/10" : "border-line opacity-50"}`}>
              <div className="text-2xl">{earned.has(a) ? "🏅" : "🔒"}</div>
              <div className="text-sm font-bold">{t(`ach.${a}`)}</div>
              <div className="text-xs text-muted">{t(`ach.${a}.d`)}</div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
