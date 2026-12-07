import { Suspense } from "react";
import { notFound } from "next/navigation";
import { EAR_SKILLS } from "@/lib/questions";
import { EarQuizClient } from "./QuizClient";

/** خروجی ایستا برای اپ آفلاین: همهٔ مهارت‌های شنیداری از قبل ساخته می‌شوند. */
export function generateStaticParams() {
  return (EAR_SKILLS as string[]).map((skill) => ({ skill }));
}

export default async function Page({ params }: { params: Promise<{ skill: string }> }) {
  const { skill } = await params;
  if (!(EAR_SKILLS as string[]).includes(skill)) notFound();
  return (
    <Suspense fallback={null}>
      <EarQuizClient skill={skill} />
    </Suspense>
  );
}
