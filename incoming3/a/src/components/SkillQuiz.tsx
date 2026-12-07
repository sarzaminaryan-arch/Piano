"use client";
import { useApp } from "./AppProvider";
import { Quiz, QuizConfig } from "./Quiz";
import { SkillId } from "@/lib/questions";

export function SkillQuiz({ area, skill, level }: { area: "ear" | "reading"; skill: string; level: number | null }) {
  const { t } = useApp();
  const skills: SkillId[] = skill === "grand" ? ["treble", "bass"] : [skill as SkillId];
  const cfg: QuizConfig = {
    title: t(`skill.${skill}`),
    desc: t(`skill.${skill}.d`),
    skills,
    mode: "practice",
    kind: "skill",
    sessionSkill: skill,
    count: 10,
    countOptions: [10, 20, 30],
    manualLevel: level && level >= 1 && level <= 5 ? level : null,
    allowPiano: area === "reading" && skill !== "keysig",
    backHref: `/${area}`,
  };
  return <Quiz cfg={cfg} />;
}
