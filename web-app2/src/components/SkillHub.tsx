"use client";
import Link from "@/components/A";
import { useApp } from "./AppProvider";
import { useProgress } from "@/lib/useProgress";
import { loadSkillStates, stateOf } from "@/lib/api";
import { useEffect, useState } from "react";

const ICON: Record<string, string> = {
  note: "🎵", interval: "↕️", chord: "🎶", scale: "🪜", melody: "🎼", rhythm: "🥁",
  treble: "🔼", bass: "🔽", grand: "🙌", accidentals: "♯", ledger: "☰", keysig: "🔑", chordread: "🎹",
};

export function SkillHub({ area, skills, title, sub }: { area: "ear" | "reading"; skills: string[]; title: string; sub: string }) {
  const { t, n } = useApp();
  const { data } = useProgress();
  const [local, setLocal] = useState<ReturnType<typeof loadSkillStates>>({});
  useEffect(() => {
    const id = setTimeout(() => setLocal(loadSkillStates()), 0);
    return () => clearTimeout(id);
  }, []);
  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold">{title}</h1>
        <p className="text-muted">{sub}</p>
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        {skills.map((s) => {
          const key = s === "grand" ? "treble" : s;
          const lvl = stateOf({ ...local, ...(data?.states ?? {}) }, key).level;
          const sk = data?.skills.find((x) => x.skill === key);
          return (
            <Link key={s} href={`/${area}/${s}`} className="card group flex gap-4 transition hover:border-gold">
              <div className="grid h-14 w-14 shrink-0 place-items-center rounded-2xl bg-surface2 text-2xl text-gold">{ICON[s]}</div>
              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-2">
                  <h2 className="font-bold">{t(`skill.${s}`)}</h2>
                  <span className="chip shrink-0">
                    {t("common.level")} {n(lvl)}
                  </span>
                </div>
                <p className="mt-1 text-sm text-muted">{t(`skill.${s}.d`)}</p>
                {sk && (
                  <div className="mt-2 h-1.5 overflow-hidden rounded-full bg-surface2">
                    <div className="h-full bg-gold" style={{ width: `${Math.round(sk.accuracy * 100)}%` }} />
                  </div>
                )}
              </div>
            </Link>
          );
        })}
      </div>
    </div>
  );
}
