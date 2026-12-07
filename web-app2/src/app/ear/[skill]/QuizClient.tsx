"use client";
import { useSearchParams } from "next/navigation";
import { SkillQuiz } from "@/components/SkillQuiz";

export function EarQuizClient({ skill }: { skill: string }) {
  const sp = useSearchParams();
  return <SkillQuiz area="ear" skill={skill} level={Number(sp.get("level")) || null} />;
}
