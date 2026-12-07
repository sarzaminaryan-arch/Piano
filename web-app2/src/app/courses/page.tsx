"use client";
import Link from "@/components/A";
import { useApp } from "@/components/AppProvider";
import { COURSES } from "@/lib/content";
import { useProgress } from "@/lib/useProgress";

export default function Courses() {
  const { t, n, lang } = useApp();
  const { data } = useProgress();
  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold">{t("courses.title")}</h1>
        <p className="text-muted">{t("courses.sub")}</p>
      </div>
      <div className="grid gap-4 md:grid-cols-3">
        {COURSES.map((c, i) => {
          const done = c.lessons.filter((l) => data?.lessons.includes(l.id)).length;
          return (
            <Link key={c.id} href={`/courses/${c.id}`} className="card flex flex-col gap-3 transition hover:border-gold">
              <div className="flex items-center justify-between">
                <span className="grid h-12 w-12 place-items-center rounded-2xl bg-gold text-2xl font-bold text-goldink">{n(i + 1)}</span>
                <span className="chip">{t("courses.lessons", { done, total: c.lessons.length })}</span>
              </div>
              <div>
                <h2 className="text-lg font-bold">{c.title[lang]}</h2>
                <p className="text-sm text-muted">{c.desc[lang]}</p>
              </div>
              <div className="mt-auto h-2 overflow-hidden rounded-full bg-surface2">
                <div className="h-full bg-gold" style={{ width: `${(done / c.lessons.length) * 100}%` }} />
              </div>
            </Link>
          );
        })}
      </div>
    </div>
  );
}
