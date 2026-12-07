"use client";
import { useApp } from "./AppProvider";
import { Quiz, QuizConfig } from "./Quiz";
import { ALL_SKILLS, SkillId } from "@/lib/questions";

const MIX: SkillId[] = ["note", "interval", "chord", "scale", "treble", "bass"];

export function ExamQuiz({ kind }: { kind: "quick" | "level" | "timed" | "daily" }) {
  const { t } = useApp();
  const base = { sessionSkill: "mixed", backHref: kind === "daily" ? "/" : "/exams" };
  let cfg: QuizConfig;
  if (kind === "daily")
    cfg = { ...base, title: t("home.daily"), desc: t("home.dailyDesc"), skills: ALL_SKILLS, mode: "practice", kind: "daily", count: 10, countOptions: [10, 20], weighted: true };
  else if (kind === "level")
    cfg = { ...base, title: t("exams.level"), desc: t("exams.level.d"), skills: MIX, mode: "exam", kind: "level", count: 12, levelFor: (i) => Math.min(5, 1 + Math.floor(i / 3)) };
  else if (kind === "timed")
    cfg = { ...base, title: t("exams.timed"), desc: t("exams.timed.d"), skills: MIX, mode: "exam", kind: "timed", count: 10, timeLimit: 15 };
  else cfg = { ...base, title: t("exams.quick"), desc: t("exams.quick.d"), skills: MIX, mode: "exam", kind: "quick", count: 10 };
  return <Quiz cfg={cfg} />;
}
