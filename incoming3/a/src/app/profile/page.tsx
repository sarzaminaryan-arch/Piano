"use client";
import { useState } from "react";
import { useApp } from "@/components/AppProvider";
import { useProgress } from "@/lib/useProgress";

export default function Profile() {
  const { t, n, lang, profile, setProfile } = useApp();
  const { data } = useProgress();
  const [name, setName] = useState(profile.name);
  const pc = lang === "fa" ? "٪" : "%";
  const loc = lang === "fa" ? "fa-IR" : "en-US";
  return (
    <div className="mx-auto max-w-xl space-y-4">
      <h1 className="text-2xl font-bold">{t("profile.title")}</h1>
      <div className="card flex items-center gap-4">
        <div className="grid h-16 w-16 place-items-center rounded-full bg-gold text-3xl font-bold text-goldink">{(profile.name || "♪").slice(0, 1).toUpperCase()}</div>
        <div>
          <div className="text-lg font-bold">{profile.name || t("app.name")}</div>
          <div className="text-sm text-muted">{t(`level.${profile.level}`)}</div>
          {profile.createdAt && <div className="text-xs text-muted">{t("profile.since")}: {new Date(profile.createdAt).toLocaleDateString(loc)}</div>}
        </div>
      </div>
      <div className="card space-y-4">
        <label className="block">
          <span className="mb-2 block text-sm font-bold text-muted">{t("profile.name")}</span>
          <input value={name} onChange={(e) => setName(e.target.value)} onBlur={() => setProfile({ name: name.trim() })} maxLength={40} className="w-full rounded-xl border border-line bg-surface2 px-4 py-3 outline-none focus:border-gold" />
        </label>
        <div>
          <div className="mb-2 text-sm font-bold text-muted">{t("profile.level")}</div>
          <div className="grid grid-cols-3 gap-2">
            {(["beginner", "intermediate", "advanced"] as const).map((k) => (
              <button key={k} onClick={() => setProfile({ level: k })} className={`btn !px-2 text-sm ${profile.level === k ? "btn-gold" : "btn-ghost"}`}>
                {t(`level.${k}`)}
              </button>
            ))}
          </div>
        </div>
      </div>
      <div className="grid grid-cols-3 gap-3 text-center">
        <div className="card !p-3"><div className="num text-xl font-bold text-gold">{n(data?.total ?? 0)}</div><div className="text-xs text-muted">{t("progress.total")}</div></div>
        <div className="card !p-3"><div className="num text-xl font-bold text-gold">{data?.accuracy == null ? "—" : `${n(Math.round(data.accuracy * 100))}${pc}`}</div><div className="text-xs text-muted">{t("common.accuracy")}</div></div>
        <div className="card !p-3"><div className="num text-xl font-bold text-gold">{n(data?.achievements.length ?? 0)}</div><div className="text-xs text-muted">{t("progress.achievements")}</div></div>
      </div>
      <div className="card">
        <h2 className="mb-3 font-bold">{t("profile.history")}</h2>
        {!data || data.sessions.length === 0 ? (
          <p className="text-sm text-muted">{t("common.noData")}</p>
        ) : (
          <ul className="divide-y divide-line text-sm">
            {data.sessions.map((s) => (
              <li key={s.id} className="flex justify-between py-2">
                <span className="text-muted">{new Date(s.createdAt).toLocaleString(loc)}</span>
                <span className="num font-bold">{n(s.correct)}/{n(s.total)}</span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
