import { eq } from "drizzle-orm";
import { db } from "@/db";
import { lessonProgress } from "@/db/schema";
import { evaluateAchievements, handle, requireUser } from "@/lib/server";

export const dynamic = "force-dynamic";

async function list(userId: string) {
  const rows = await db.select().from(lessonProgress).where(eq(lessonProgress.userId, userId));
  return rows.map((r) => r.lessonId);
}
export const GET = handle(async (req) => {
  const userId = await requireUser(req);
  return Response.json({ completed: await list(userId) });
});
export const POST = handle(async (req) => {
  const userId = await requireUser(req);
  const b = (await req.json()) as { lessonId: string; tz?: number };
  if (!/^[a-z]\d{1,2}$/.test(b.lessonId || "")) return Response.json({ error: "bad lesson" }, { status: 400 });
  await db.insert(lessonProgress).values({ userId, lessonId: b.lessonId }).onConflictDoNothing();
  const fresh = await evaluateAchievements(userId, b.tz ?? 0);
  return Response.json({ completed: await list(userId), achievements: fresh });
});
