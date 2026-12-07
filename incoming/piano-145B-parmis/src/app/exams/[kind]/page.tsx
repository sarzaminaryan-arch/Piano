import { notFound } from "next/navigation";
import { ExamQuiz } from "@/components/ExamQuiz";

export default async function Page({ params }: { params: Promise<{ kind: string }> }) {
  const { kind } = await params;
  if (!["quick", "level", "timed", "daily"].includes(kind)) notFound();
  return <ExamQuiz kind={kind as "quick" | "level" | "timed" | "daily"} />;
}
