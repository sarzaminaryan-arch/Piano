"use client";

import type { CSSProperties } from "react";
import { coachAdvice, SKILL_ORDER, skillEn, skillFa } from "@/lib/engine";
import { useApp } from "@/lib/store";
import { Caption, Eyebrow, Ring, Stat } from "@/components/ui";

export function Home() {
  const { t, lang, dir, go, stats, level, todayCount, noteSystem, setNoteSystem, setLang, setTheme, theme } = useApp();

  const advice = coachAdvice(stats);
  const goal = 30;
  const goalPct = Math.min(1, todayCount / goal);

  return (
    <section>
      {/* ---- hero band ------------------------------------------------- */}
      <div
        className="relative -mx-4 mb-8 overflow-hidden sm:-mx-8"
        style={
          {
            minHeight: 400,
            borderBlockEnd: "1px solid var(--hair)",
            /* the plate keeps its night-lacquer accents in both themes */
            "--brass": "#d8a93a",
            "--brass-ink": "#1a1408",
            "--muted": "#9aa3bd",
            "--hair": "rgba(255,255,255,0.16)",
          } as CSSProperties
        }
      >
        <img
          src="images/hero-hammers.jpg"
          alt=""
          className="absolute inset-0 h-full w-full object-cover"
          style={{ objectPosition: "70% 50%" }}
        />
        <div
          className="absolute inset-0"
          style={{
            background: `linear-gradient(${dir === "rtl" ? "to left" : "to right"}, rgba(6,10,24,0.97) 0%, rgba(6,10,24,0.86) 42%, rgba(6,10,24,0.28) 100%)`,
          }}
        />
        <div
          className="relative flex flex-col justify-center gap-4 px-5 py-10 sm:px-9"
          style={{ maxWidth: 720, color: "#f4efe4" }}
        >
          <Eyebrow>{t("tagline")}</Eyebrow>
          <h1
            className="font-extrabold leading-[0.95]"
            style={{ fontSize: "clamp(42px, 7vw, 82px)", letterSpacing: "-0.02em" }}
          >
            {t("brand")}
          </h1>
          <div style={{ width: 92, height: 2, background: "var(--brass)" }} />
          <p className="max-w-xl text-[15.5px] leading-relaxed" style={{ color: "#cfd4e2" }}>
            {t("taglineLong")}
          </p>
          <div className="mt-1 flex flex-wrap gap-3">
            <button type="button" className="btn btn-gold !px-7 !py-3" onClick={() => go("ear")}>
              {t("start")}
            </button>
            <button
              type="button"
              className="btn !px-7 !py-3"
              onClick={() => go("progress")}
              style={{ background: "rgba(6,10,24,0.6)", color: "#f4efe4" }}
            >
              {t("home.openReport")}
            </button>
          </div>

          {/* entry choices: language, note naming, appearance */}
          <div className="mt-4 flex flex-wrap gap-6 border-t pt-4" style={{ borderColor: "rgba(255,255,255,0.14)" }}>
            <Choice label={t("chooseLang")} options={[{ k: "fa", l: "فارسی" }, { k: "en", l: "English" }]} value={lang} onPick={(v) => setLang(v as "fa" | "en")} />
            <Choice
              label={t("chooseNote")}
              options={[{ k: "fa", l: t("noteFa") }, { k: "en", l: t("noteEn") }]}
              value={noteSystem}
              onPick={(v) => setNoteSystem(v as "fa" | "en")}
            />
            <Choice
              label={t("chooseTheme")}
              options={[{ k: "navy", l: t("navy") }, { k: "paper", l: t("paper") }]}
              value={theme}
              onPick={(v) => setTheme(v as "navy" | "paper")}
            />
          </div>
        </div>
      </div>

      {/* ---- today ----------------------------------------------------- */}
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1.4fr)_minmax(0,1fr)]">
        <div className="panel p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <Eyebrow>{t("home.todayGoal")}</Eyebrow>
              <div className="mt-2 flex items-baseline gap-3">
                <span className="metric leading-none" style={{ fontSize: "clamp(56px, 10vw, 92px)", fontWeight: 600, color: "var(--brass)" }}>
                  {todayCount}
                </span>
                <span className="text-[15px] text-[var(--muted)]">
                  / {goal} {t("home.questionsDone")}
                </span>
              </div>
            </div>
            <div className="text-end">
              <div className="metric text-3xl font-semibold">{stats.streak}</div>
              <div className="text-[12px] text-[var(--muted)]">{t("home.streak")}</div>
            </div>
          </div>

          <div className="mt-4 h-[8px] w-full overflow-hidden rounded-full" style={{ background: "var(--panel-2)", boxShadow: "inset 0 0 0 1px var(--hair)" }}>
            <div
              className="h-full transition-[width] duration-700 ease-out"
              style={{ width: `${goalPct * 100}%`, background: goalPct >= 1 ? "var(--brass)" : "linear-gradient(90deg, var(--brass), color-mix(in srgb, var(--brass) 55%, white 45%))" }}
            />
          </div>

          <div className="mt-6 grid grid-cols-2 gap-5 sm:grid-cols-4">
            <Stat value={`L${level}`} label={t("home.level")} />
            <Stat value={String(stats.total)} label={t("home.totalAttempts")} />
            <Stat value={stats.total ? `${Math.round(stats.accuracy * 100)}%` : "—"} label={t("home.accuracy")} tone="var(--brass)" />
            <Stat value={stats.avgMs ? `${(stats.avgMs / 1000).toFixed(1)}s` : "—"} label={t("home.avgResponse")} />
          </div>
        </div>

        <div className="panel p-6">
          <Eyebrow>{t("home.coach")}</Eyebrow>
          <p className="mt-3 text-[15px] leading-relaxed">
            {advice.text[lang] || t("home.coachEmpty")}
          </p>
          {advice.skill && (
            <div className="mt-4 flex items-center justify-between border-t border-[var(--hair)] pt-3">
              <span className="text-[13px] text-[var(--muted)]">{t("home.weakest")}</span>
              <span className="text-[14px] font-bold" style={{ color: "var(--brass)" }}>
                {lang === "fa" ? skillFa(advice.skill) : skillEn(advice.skill)}
              </span>
            </div>
          )}
          <button type="button" className="btn mt-5 w-full" onClick={() => go("progress")}>
            {t("home.openReport")} →
          </button>
        </div>
      </div>

      {/* ---- mastery ---------------------------------------------------- */}
      <div className="mt-8">
        <div className="mb-4 flex flex-wrap items-end justify-between gap-3 border-b border-[var(--hair)] pb-3">
          <div>
            <Eyebrow>{t("home.mastery")}</Eyebrow>
            <p className="caption mt-1">{t("home.masteryNote")}</p>
          </div>
          <button type="button" className="btn" onClick={() => go("courses")}>
            {t("nav.courses")} →
          </button>
        </div>

        <div className="grid grid-cols-2 gap-5 sm:grid-cols-3 lg:grid-cols-6">
          {SKILL_ORDER.map((s) => {
            const st = stats.bySkill[s];
            return (
              <button
                key={s}
                type="button"
                onClick={() => go(s === "sight" ? "sight" : s === "piano" ? "piano" : "ear")}
                className="rounded-sm p-3 transition-colors"
                style={{ border: "1px solid var(--hair)", background: "var(--panel)" }}
              >
                <Ring
                  value={st ? st.accuracy : 0}
                  caption={lang === "fa" ? skillFa(s) : skillEn(s)}
                  captionSub={st ? `${st.correct}/${st.attempts}` : t("progress.noData")}
                />
              </button>
            );
          })}
        </div>
      </div>

      {/* ---- quick drill + courses teaser -------------------------------- */}
      <div className="mt-8 grid gap-4 md:grid-cols-[minmax(0,1fr)_minmax(0,1.25fr)]">
        <div className="panel flex flex-col justify-between p-6">
          <div>
            <Eyebrow>{t("home.quickDrill")}</Eyebrow>
            <h3 className="mt-2 text-2xl font-extrabold">{t("ear.title")}</h3>
            <Caption>{t("ear.caption")}</Caption>
          </div>
          <div className="mt-5 flex flex-wrap gap-2">
            {(["note", "interval", "chord", "melody"] as const).map((k) => (
              <button key={k} type="button" className="chip !min-h-0 !flex-row !px-3.5 !py-2 text-[13px]" onClick={() => go("ear")}>
                {t(`ear.kinds.${k}`)}
              </button>
            ))}
          </div>
        </div>

        <div className="panel relative overflow-hidden">
          <img src="images/course-keys.jpg" alt="" className="absolute inset-0 h-full w-full object-cover" />
          <div className="absolute inset-0" style={{ background: "linear-gradient(to top, rgba(6,10,24,0.95) 15%, rgba(6,10,24,0.55) 70%, rgba(6,10,24,0.25))" }} />
          <div className="relative flex h-full flex-col justify-end p-6">
            <Eyebrow>{t("courses.title")}</Eyebrow>
            <h3 className="mt-1.5 text-2xl font-extrabold">{t("courses.modules.beginner.name")}</h3>
            <p className="mt-1 max-w-md text-[13.5px] leading-relaxed" style={{ color: "#cfd4e2" }}>
              {t("courses.modules.beginner.desc")}
            </p>
            <button type="button" className="btn btn-gold mt-4 self-start" onClick={() => go("courses")}>
              {t("courses.begin")} →
            </button>
          </div>
        </div>
      </div>
    </section>
  );
}

function Choice({
  label,
  options,
  value,
  onPick,
}: {
  label: string;
  options: { k: string; l: string }[];
  value: string;
  onPick: (k: string) => void;
}) {
  return (
    <div>
      <div className="caption mb-1.5" style={{ color: "#9aa3bd" }}>
        {label}
      </div>
      <div className="flex gap-1.5">
        {options.map((o) => (
          <button
            key={o.k}
            type="button"
            onClick={() => onPick(o.k)}
            className="rounded-sm px-3 py-1.5 text-[12.5px] font-semibold transition-colors"
            style={{
              border: `1px solid ${value === o.k ? "var(--brass)" : "rgba(255,255,255,0.22)"}`,
              background: value === o.k ? "var(--brass)" : "rgba(6,10,24,0.55)",
              color: value === o.k ? "var(--brass-ink)" : "#e6e8f0",
            }}
          >
            {o.l}
          </button>
        ))}
      </div>
    </div>
  );
}


