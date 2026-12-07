import { notFound } from "next/navigation";
import { SkillQuiz } from "@/components/SkillQuiz";
import { READ_SKILLS } from "@/lib/questions";

export default async function Page({
  params,
  searchParams,
}: {
  params: Promise<{ mode: string }>;
  searchParams: Promise<{ level?: string }>;
}) {
  const { mode } = await params;
  const sp = await searchParams;
  if (mode !== "grand" && !(READ_SKILLS as string[]).includes(mode)) notFound();
  return <SkillQuiz area="reading" skill={mode} level={Number(sp.level) || null} />;
}
