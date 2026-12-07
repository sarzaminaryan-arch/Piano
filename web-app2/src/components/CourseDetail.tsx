"use client";
import Link from "@/components/A";
import { useCallback, useEffect, useState } from "react";
import { useApp } from "./AppProvider";
import { api } from "@/lib/api";
import { COURSES } from "@/lib/content";

export function CourseDetail({ id }: { id: string }) {
  const { t, n, lang } = useApp();
  const course = COURSES.find((c) => c.id === id)!;
  const [done, setDone] = useState<string[]>([]);
  const [open, setOpen] = useState<string | null>(course.lessons[0].id);
  const [toast, setToast] = useState<string | null>(null);

  useEffect(() => {
    api<{ completed: string[] }>("/api/lessons")
      .then((r) => setDone(r.completed))
      .catch(() => {});
  }, []);
  const complete = useCallback(async (lessonId: string) => {
    try {
      const r = await api<{ completed: string[]; achievements: string[] }>("/api/lessons", {
        method: "POST",
        body: JSON.stringify({ lessonId, tz: new Date().getTimezoneOffset() }),
      });
      setDone(r.completed);
      if (r.achievements[0]) setToast(r.achievements[0]);
    } catch {
      setDone((d) => [...d, lessonId]);
    }
  }, []);
  const count = course.lessons.filter((l) => done.includes(l.id)).length;
  return (
    <div className="mx-auto max-w-2xl space-y-4">
      <Link href="/courses" className="text-sm text-muted">‹ {t("nav.courses")}</Link>
      <div>
        <h1 className="text-2xl font-bold">{course.title[lang]}</h1>
        <p className="text-muted">{course.desc[lang]}</p>
        <div className="mt-3 flex items-center gap-3">
          <div className="h-2 flex-1 overflow-hidden rounded-full bg-surface2">
            <div className="h-full bg-gold" style={{ width: `${(count / course.lessons.length) * 100}%` }} />
          </div>
          <span className="chip">{t("courses.lessons", { done: count, total: course.lessons.length })}</span>
        </div>
      </div>
      {toast && (
        <div className="card flex items-center gap-3 border-gold">
          <span className="text-3xl">🏅</span>
          <div>
            <div className="text-xs font-bold text-gold">{t("quiz.newAch")}</div>
            <div className="font-bold">{t(`ach.${toast}`)}</div>
          </div>
        </div>
      )}
      <div className="space-y-3">
        {course.lessons.map((l, i) => {
          const isDone = done.includes(l.id);
          const isOpen = open === l.id;
          return (
            <div key={l.id} className={`card !p-0 overflow-hidden ${isDone ? "border-good/60" : ""}`}>
              <button onClick={() => setOpen(isOpen ? null : l.id)} className="flex w-full items-center gap-3 p-4 text-start">
                <span className={`grid h-9 w-9 shrink-0 place-items-center rounded-full font-bold ${isDone ? "bg-good text-white" : "bg-surface2 text-gold"}`}>{isDone ? "✓" : n(i + 1)}</span>
                <span className="flex-1 font-bold">{l.title[lang]}</span>
                <span className="text-muted">{isOpen ? "▲" : "▼"}</span>
              </button>
              {isOpen && (
                <div className="space-y-3 border-t border-line p-4">
                  <p className="leading-8">{l.body[lang]}</p>
                  <div className="flex flex-wrap gap-2">
                    <Link href={l.href} className="btn btn-gold">▶ {t("courses.practice")}</Link>
                    <button disabled={isDone} onClick={() => complete(l.id)} className="btn btn-ghost">
                      {isDone ? `✓ ${t("courses.completed")}` : t("courses.complete")}
                    </button>
                  </div>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
