"use client";
import Link from "@/components/A";
import { useApp } from "@/components/AppProvider";
import { coachAdvice } from "@/lib/coach";
import { useProgress } from "@/lib/useProgress";
import { ALL_SKILLS } from "@/lib/questions";
import { loadSkillStates, stateOf } from "@/lib/api";
import { useEffect, useState } from "react";

export default function Home() {
  const { t, n, profile, settings, lang } = useApp();
  const { data } = useProgress();
  const [local, setLocal] = useState<ReturnType<typeof loadSkillStates>>({});
  useEffect(() => {
    const id = setTimeout(() => setLocal(loadSkillStates()), 0);
    return () => clearTimeout(id);
  }, []);
  const states = { ...local, ...(data?.states ?? {}) };
  const today = data?.todayCount ?? 0;
  const goal = settings.dailyGoal;
  const pct = Math.min(1, today / goal);
  const R = 42;
  const C = 2 * Math.PI * R;
  const quick = [
    { href: "/ear/note", icon: "👂", k: "nav.ear" },
    { href: "/reading/treble", icon: "🎼", k: "nav.reading" },
    { href: "/piano", icon: "🎹", k: "nav.piano" },
    { href: "/exams", icon: "📝", k: "nav.exams" },
    { href: "/courses", icon: "📚", k: "nav.courses" },
    { href: "/progress", icon: "📈", k: "nav.progress" },
  ];
  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{profile.name ? t("home.greetNamed", { name: profile.name }) : t("home.greet")} 👋</h1>
          <p className="text-sm text-muted">{t("app.tag")}</p>
        </div>
        <div className="chip !border-gold !text-gold text-sm">🔥 {n(data?.streak ?? 0)} {t("home.streak")}</div>
      </div>

      <div className="card flex flex-col items-center gap-5 bg-gradient-to-br from-surface to-surface2 sm:flex-row">
        <div className="relative h-28 w-28 shrink-0">
          <svg viewBox="0 0 100 100" className="h-full w-full -rotate-90">
            <circle cx="50" cy="50" r={R} stroke="var(--line)" strokeWidth="9" fill="none" />
            <circle cx="50" cy="50" r={R} stroke="var(--gold)" strokeWidth="9" fill="none" strokeLinecap="round" strokeDasharray={C} strokeDashoffset={C * (1 - pct)} />
          </svg>
          <div className="absolute inset-0 grid place-items-center text-center">
            <div>
              <div className="num text-2xl font-bold">{n(today)}</div>
              <div className="num text-[11px] text-muted">/ {n(goal)}</div>
            </div>
          </div>
        </div>
        <div className="flex-1 text-center sm:text-start">
          <h2 className="text-xl font-bold">{t("home.daily")}</h2>
          <p className="text-sm text-muted">{t("home.dailyDesc")}</p>
          <p className="mt-1 text-sm">{t("home.dailyGoal", { n: today, goal })}</p>
          <Link href="/exams/daily" className="btn btn-gold mt-3 w-full sm:w-auto">▶ {t("home.startDaily")}</Link>
        </div>
      </div>

      <div className="card border-gold/50">
        <div className="mb-1 flex items-center gap-2 font-bold text-gold">🧠 {t("home.coach")}</div>
        <p className="leading-7">{coachAdvice(data, t, n)}</p>
      </div>

      <div>
        <h2 className="mb-3 font-bold">{t("home.quick")}</h2>
        <div className="grid grid-cols-3 gap-3 sm:grid-cols-6">
          {quick.map((q) => (
            <Link key={q.href} href={q.href} className="card !p-3 text-center transition hover:border-gold">
              <div className="text-2xl">{q.icon}</div>
              <div className="mt-1 text-xs font-bold">{t(q.k)}</div>
            </Link>
          ))}
        </div>
      </div>

      <div className="card">
        <h2 className="mb-3 font-bold">{t("home.skills")}</h2>
        <div className="grid gap-x-6 gap-y-3 sm:grid-cols-2">
          {ALL_SKILLS.map((s) => {
            const lv = stateOf(states, s).level;
            return (
              <div key={s}>
                <div className="mb-1 flex justify-between text-sm">
                  <span>{t(`skill.${s}`)}</span>
                  <span className="text-muted">{t("common.level")} {n(lv)}</span>
                </div>
                <div className="flex gap-1">
                  {[1, 2, 3, 4, 5].map((i) => (
                    <div key={i} className={`h-2 flex-1 rounded-full ${i <= lv ? "bg-gold" : "bg-surface2"}`} />
                  ))}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="card">
          <h2 className="mb-2 font-bold">{t("home.recent")}</h2>
          {data && data.achievements.length ? (
            <ul className="space-y-2">
              {data.achievements.slice(0, 3).map((a) => (
                <li key={a.code} className="flex items-center gap-3">
                  <span className="text-2xl">🏅</span>
                  <div>
                    <div className="font-bold">{t(`ach.${a.code}`)}</div>
                    <div className="text-xs text-muted">{t(`ach.${a.code}.d`)}</div>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-sm text-muted">{t("home.noAch")}</p>
          )}
        </div>
        <div className="card">
          <h2 className="mb-2 font-bold">🎹 🎤 📱</h2>
          <p className="text-sm leading-7 text-muted">{t("home.modes")}</p>
          <Link href="/settings" className="btn btn-ghost mt-3 text-sm">{t("nav.settings")}</Link>
          <span className="hidden">{lang}</span>
        </div>
      </div>
    </div>
  );
}
