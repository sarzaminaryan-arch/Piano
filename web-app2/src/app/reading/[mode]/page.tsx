import { Suspense } from "react";
import { notFound } from "next/navigation";
import { READ_SKILLS } from "@/lib/questions";
import { ReadingQuizClient } from "./QuizClient";

/** خروجی ایستا برای اپ آفلاین. */
export function generateStaticParams() {
  return [...(READ_SKILLS as string[]), "grand"].map((mode) => ({ mode }));
}

export default async function Page({ params }: { params: Promise<{ mode: string }> }) {
  const { mode } = await params;
  if (mode !== "grand" && !(READ_SKILLS as string[]).includes(mode)) notFound();
  return (
    <Suspense fallback={null}>
      <ReadingQuizClient mode={mode} />
    </Suspense>
  );
}
