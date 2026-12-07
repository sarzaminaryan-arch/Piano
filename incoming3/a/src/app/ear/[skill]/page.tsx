import { notFound } from "next/navigation";
import { SkillQuiz } from "@/components/SkillQuiz";
import { EAR_SKILLS } from "@/lib/questions";

export default async function Page({
  params,
  searchParams,
}: {
  params: Promise<{ skill: string }>;
  searchParams: Promise<{ level?: string }>;
}) {
  const { skill } = await params;
  const sp = await searchParams;
  if (!(EAR_SKILLS as string[]).includes(skill)) notFound();
  return <SkillQuiz area="ear" skill={skill} level={Number(sp.level) || null} />;
}
