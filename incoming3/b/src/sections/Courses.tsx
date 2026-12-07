"use client";

import { useApp } from "@/lib/store";
import { Eyebrow, SectionHead } from "@/components/ui";

type Lesson = { fa: string; en: string; min: number; go: string };
type Module = { id: "beginner" | "intermediate" | "advanced"; lessons: Lesson[] };

const MODULES: Module[] = [
  {
    id: "beginner",
    lessons: [
      { fa: "جغرافیای کلاویه‌ها", en: "Keyboard geography", min: 8, go: "piano" },
      { fa: "نت‌های سفید تا اکتاو اول", en: "White keys up to the first octave", min: 12, go: "piano" },
      { fa: "کلید سل: خطوط و فاصله‌ها", en: "G clef: lines and spaces", min: 10, go: "sight" },
      { fa: "دوی میانی و دست راست", en: "Middle C and the right hand", min: 9, go: "sight" },
      { fa: "شنیدن یک نت", en: "Hearing a single note", min: 10, go: "ear" },
      { fa: "نخستین ملودی‌ها", en: "Your first melodies", min: 14, go: "ear" },
    ],
  },
  {
    id: "intermediate",
    lessons: [
      { fa: "کلید فا و دست چپ", en: "F clef and the left hand", min: 12, go: "sight" },
      { fa: "کلیدهای حامل: دیز و بمل", en: "Accidentals: sharps and flats", min: 11, go: "sight" },
      { fa: "خطوط اضافه", en: "Ledger lines", min: 9, go: "sight" },
      { fa: "فاصله‌های درست: چهارم، پنجم، اکتاو", en: "Perfect intervals", min: 13, go: "ear" },
      { fa: "آکوردهای ماژور و مینور", en: "Major and minor triads", min: 15, go: "ear" },
      { fa: "نت‌خوانی با ضرب آهنگ", en: "Reading in time", min: 12, go: "exams" },
    ],
  },
  {
    id: "advanced",
    lessons: [
      { fa: "خواندن دو دست هم‌زمان", en: "Reading both hands together", min: 16, go: "sight" },
      { fa: "آکوردهای هفتم", en: "Seventh chords", min: 14, go: "ear" },
      { fa: "گام‌های مینور", en: "Minor scales", min: 13, go: "ear" },
      { fa: "دیکتهٔ هارمونیک", en: "Harmonic dictation", min: 18, go: "ear" },
      { fa: "نت‌خوانی سریع", en: "Speed reading", min: 15, go: "exams" },
      { fa: "تمرین با میکروفون و MIDI", en: "Practising with mic and MIDI", min: 16, go: "piano" },
    ],
  },
];

export function Courses() {
  const { t, lang, go, stats, level } = useApp();

  return (
    <section>
      <SectionHead index={7} title={t("courses.title")} caption={t("courses.caption")} />

      <div className="grid gap-5 lg:grid-cols-3">
        {MODULES.map((m, i) => {
          const done = m.lessons.filter((_, li) => {
            const threshold = (i + 1) * 6;
            return stats.total >= threshold + li * 4;
          }).length;
          const pct = done / m.lessons.length;
          return (
            <article key={m.id} className="panel flex flex-col overflow-hidden">
              {i === 0 && (
                <div className="relative h-36 overflow-hidden">
                  <img src="images/mic-mode.jpg" alt="" className="absolute inset-0 h-full w-full object-cover" />
                  <div className="absolute inset-0" style={{ background: "linear-gradient(to top, var(--panel), rgba(6,10,24,0.35))" }} />
                </div>
              )}
              <div className="flex flex-1 flex-col p-5">
                <div className="flex items-center justify-between">
                  <Eyebrow>0{i + 1}</Eyebrow>
                  <span className="metric text-[11px] text-[var(--muted)]">
                    {m.lessons.length} {t("courses.lessons")}
                  </span>
                </div>
                <h2 className="mt-1.5 text-xl font-extrabold">{t(`courses.modules.${m.id}.name`)}</h2>
                <p className="mt-1 text-[13px] leading-relaxed text-[var(--muted)]">
                  {t(`courses.modules.${m.id}.desc`)}
                </p>

                <div className="mt-3 h-[5px] w-full overflow-hidden rounded-full" style={{ background: "var(--panel-2)", boxShadow: "inset 0 0 0 1px var(--hair)" }}>
                  <div className="h-full" style={{ width: `${pct * 100}%`, background: "var(--brass)" }} />
                </div>

                <ul className="mt-4 flex-1 space-y-1">
                  {m.lessons.map((l, li) => {
                    const isDone = li < done;
                    return (
                      <li key={l.en}>
                        <button
                          type="button"
                          onClick={() => go(l.go)}
                          className="group flex w-full items-center gap-3 rounded-sm px-2 py-2 text-start transition-colors hover:bg-[var(--panel-2)]"
                        >
                          <span
                            className="metric flex h-6 w-6 shrink-0 items-center justify-center rounded-sm text-[10px]"
                            style={{
                              border: `1px solid ${isDone ? "var(--brass)" : "var(--hair)"}`,
                              color: isDone ? "var(--brass)" : "var(--muted)",
                              background: isDone ? "var(--brass-soft)" : "transparent",
                            }}
                          >
                            {isDone ? "✓" : String(li + 1).padStart(2, "0")}
                          </span>
                          <span className="flex-1 text-[13.5px] font-semibold leading-snug group-hover:text-[var(--brass)]">
                            {lang === "fa" ? l.fa : l.en}
                          </span>
                          <span className="metric text-[11px] text-[var(--muted)]">{l.min}′</span>
                        </button>
                      </li>
                    );
                  })}
                </ul>

                <button type="button" className="btn mt-4 w-full" onClick={() => go(m.id === "advanced" ? "exams" : i === 0 ? "piano" : "sight")}>
                  {t("courses.begin")} →
                </button>
              </div>
            </article>
          );
        })}
      </div>

      <div className="panel mt-5 flex flex-wrap items-center justify-between gap-4 p-5">
        <div>
          <Eyebrow>{t("home.level")}</Eyebrow>
          <p className="mt-1.5 text-[15px]">
            <span className="metric text-2xl" style={{ color: "var(--brass)" }}>
              L{level}
            </span>{" "}
            · {stats.total} {t("progress.attempts")}
          </p>
        </div>
        <p className="caption max-w-lg">{t("courses.caption")}</p>
      </div>
    </section>
  );
}
