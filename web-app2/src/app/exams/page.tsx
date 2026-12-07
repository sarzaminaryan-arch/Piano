"use client";
import Link from "@/components/A";
import { useApp } from "@/components/AppProvider";
import { useProgress } from "@/lib/useProgress";

export default function Page() {
  const { t, n, lang } = useApp();
  const { data } = useProgress();
  const kinds = [
    { id: "quick", icon: "⚡" },
    { id: "level", icon: "🎯" },
    { id: "timed", icon: "⏱" },
  ];
  const hist = (data?.sessions ?? []).filter((s) => ["quick", "level", "timed"].includes(s.kind));
  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold">{t("exams.title")}</h1>
        <p className="text-muted">{t("exams.sub")}</p>
      </div>
      <div className="grid gap-4 sm:grid-cols-3">
        {kinds.map((k) => (
          <Link key={k.id} href={`/exams/${k.id}`} className="card transition hover:border-gold">
            <div className="text-3xl">{k.icon}</div>
            <h2 className="mt-2 font-bold">{t(`exams.${k.id}`)}</h2>
            <p className="mt-1 text-sm text-muted">{t(`exams.${k.id}.d`)}</p>
          </Link>
        ))}
      </div>
      <div className="card">
        <h2 className="mb-3 font-bold">{t("exams.history")}</h2>
        {hist.length === 0 ? (
          <p className="text-sm text-muted">{t("exams.noHistory")}</p>
        ) : (
          <ul className="divide-y divide-line">
            {hist.map((s) => {
              const pct = s.total ? Math.round((s.correct / s.total) * 100) : 0;
              return (
                <li key={s.id} className="flex items-center justify-between py-2.5 text-sm">
                  <div>
                    <div className="font-bold">{t(`exams.${s.kind}`)}</div>
                    <div className="text-xs text-muted">{new Date(s.createdAt).toLocaleString(lang === "fa" ? "fa-IR" : "en-US")}</div>
                  </div>
                  <div className={`num text-lg font-bold ${pct >= 80 ? "text-good" : pct >= 50 ? "text-gold" : "text-bad"}`}>
                    {n(pct)}{lang === "fa" ? "٪" : "%"}
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </div>
    </div>
  );
}
