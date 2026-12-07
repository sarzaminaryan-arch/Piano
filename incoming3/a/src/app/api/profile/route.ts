import { eq } from "drizzle-orm";
import { db } from "@/db";
import { achievements, attempts, lessonProgress, sessions, settings, skillProgress, users } from "@/db/schema";
import { handle, requireUser } from "@/lib/server";

export const dynamic = "force-dynamic";

export const GET = handle(async (req) => {
  const id = await requireUser(req);
  const [user] = await db.select().from(users).where(eq(users.id, id));
  const [s] = await db.select().from(settings).where(eq(settings.userId, id));
  return Response.json({ user, settings: s });
});

export const PUT = handle(async (req) => {
  const id = await requireUser(req);
  const b = (await req.json()) as {
    name?: string;
    level?: string;
    settings?: Partial<{ language: string; noteNaming: string; theme: string; volume: number; inputMode: string; dailyGoal: number }>;
  };
  const u: Partial<typeof users.$inferInsert> = {};
  if (typeof b.name === "string") u.name = b.name.slice(0, 60);
  if (b.level && ["beginner", "intermediate", "advanced"].includes(b.level)) u.level = b.level;
  if (Object.keys(u).length) await db.update(users).set(u).where(eq(users.id, id));
  const s = b.settings;
  if (s) {
    const p: Partial<typeof settings.$inferInsert> = {};
    if (s.language === "fa" || s.language === "en") p.language = s.language;
    if (s.noteNaming === "solfege" || s.noteNaming === "letters") p.noteNaming = s.noteNaming;
    if (s.theme === "dark" || s.theme === "light") p.theme = s.theme;
    if (typeof s.volume === "number") p.volume = Math.max(0, Math.min(1, s.volume));
    if (s.inputMode && ["screen", "midi", "mic"].includes(s.inputMode)) p.inputMode = s.inputMode;
    if (typeof s.dailyGoal === "number") p.dailyGoal = Math.max(5, Math.min(200, Math.round(s.dailyGoal)));
    if (Object.keys(p).length) await db.update(settings).set(p).where(eq(settings.userId, id));
  }
  return Response.json({ ok: true });
});

export const DELETE = handle(async (req) => {
  const id = await requireUser(req);
  await db.delete(attempts).where(eq(attempts.userId, id));
  await db.delete(sessions).where(eq(sessions.userId, id));
  await db.delete(skillProgress).where(eq(skillProgress.userId, id));
  await db.delete(achievements).where(eq(achievements.userId, id));
  await db.delete(lessonProgress).where(eq(lessonProgress.userId, id));
  return Response.json({ ok: true });
});
