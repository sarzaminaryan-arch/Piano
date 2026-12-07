import { notFound } from "next/navigation";
import { CourseDetail } from "@/components/CourseDetail";
import { COURSES } from "@/lib/content";

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!COURSES.some((c) => c.id === id)) notFound();
  return <CourseDetail id={id} />;
}
