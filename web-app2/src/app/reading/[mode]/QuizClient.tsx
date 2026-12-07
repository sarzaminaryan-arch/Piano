"use client";
import { useSearchParams } from "next/navigation";
import { SkillQuiz } from "@/components/SkillQuiz";

export function ReadingQuizClient({ mode }: { mode: string }) {
  const sp = useSearchParams();
  return <SkillQuiz area="reading" skill={mode} level={Number(sp.get("level")) || null} />;
}
