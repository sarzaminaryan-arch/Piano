import { desc, eq } from "drizzle-orm";
import { db } from "@/db";
import { sessions } from "@/db/schema";
import { evaluateAchievements, handle, requireUser } from "@/lib/server";

export const dynamic = "force-dynamic";

export const POST = handle(async (req) => {
  const userId = await requireUser(req);
  const b = (await req.json()) as { kind: string; skill: string; total: number; correct: number; durationMs: number; tz?: number };
  await db.insert(sessions).values({
    userId,
    kind: String(b.kind || "practice").slice(0, 24),
    skill: String(b.skill || "mixed").slice(0, 24),
    total: Math.max(0, Math.round(b.total || 0)),
    correct: Math.max(0, Math.round(b.correct || 0)),
    durationMs: Math.max(0, Math.min(86400000, Math.round(b.durationMs || 0))),
  });
  const fresh = await evaluateAchievements(userId, b.tz ?? 0, {
    kind: b.kind,
    skill: b.skill,
    total: b.total,
    correct: b.correct,
  });
  return Response.json({ ok: true, achievements: fresh });
});

export const GET = handle(async (req) => {
  const userId = await requireUser(req);
  const rows = await db.select().from(sessions).where(eq(sessions.userId, userId)).orderBy(desc(sessions.createdAt)).limit(40);
  return Response.json({ sessions: rows });
});
