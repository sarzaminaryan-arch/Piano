import { notFound } from "next/navigation";
import { CourseDetail } from "@/components/CourseDetail";
import { COURSES } from "@/lib/content";

/** برای خروجی ایستا (اپ آفلاین): یک صفحه برای هر دوره ساخته می‌شود. */
export function generateStaticParams() {
  return COURSES.map((c) => ({ id: c.id }));
}

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!COURSES.some((c) => c.id === id)) notFound();
  return <CourseDetail id={id} />;
}
