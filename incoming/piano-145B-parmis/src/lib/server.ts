import { and, count, countDistinct, eq, gte } from "drizzle-orm";
import { db } from "@/db";
import { achievements, attempts, lessonProgress, settings, users } from "@/db/schema";

export class HttpError extends Error {
  constructor(public status: number, msg = "error") {
    super(msg);
  }
}

export async function requireUser(req: Request): Promise<string> {
  const id = req.headers.get("x-user-id") ?? "";
  if (!/^[A-Za-z0-9_-]{6,64}$/.test(id)) throw new HttpError(400, "bad user id");
  await db.insert(users).values({ id }).onConflictDoNothing();
  await db.insert(settings).values({ userId: id }).onConflictDoNothing();
  return id;
}

export function handle(fn: (req: Request) => Promise<Response>) {
  return async (req: Request) => {
    try {
      return await fn(req);
    } catch (e) {
      if (e instanceof HttpError) return Response.json({ error: e.message }, { status: e.status });
      console.error(e);
      return Response.json({ error: "server error" }, { status: 500 });
    }
  };
}

export function dayKey(ts: Date | number, tzMin: number) {
  const t = typeof ts === "number" ? ts : ts.getTime();
  return Math.floor((t - tzMin * 60000) / 86400000);
}
export function streakFrom(days: Set<number>, today: number) {
  let s = 0;
  let d = days.has(today) ? today : today - 1;
  while (days.has(d)) {
    s++;
    d--;
  }
  return s;
}

export async function evaluateAchievements(
  userId: string,
  tzMin: number,
  session?: { kind: string; skill: string; total: number; correct: number },
): Promise<string[]> {
  const have = new Set(
    (await db.select({ code: achievements.code }).from(achievements).where(eq(achievements.userId, userId))).map((r) => r.code),
  );
  const earn = new Set<string>();
  const [{ total }] = await db.select({ total: count() }).from(attempts).where(eq(attempts.userId, userId));
  const [{ skills }] = await db.select({ skills: countDistinct(attempts.skill) }).from(attempts).where(eq(attempts.userId, userId));
  if (total >= 1) earn.add("first_steps");
  if (total >= 50) earn.add("fifty");
  if (total >= 100) earn.add("centurion");
  if (skills >= 6) earn.add("all_rounder");
  if (session && session.total >= 5) {
    const acc = session.correct / session.total;
    if (session.total >= 10 && acc === 1) earn.add("perfect");
    const ear = ["note", "interval", "chord", "scale", "melody", "rhythm"].includes(session.skill);
    const reading = ["treble", "bass", "accidentals", "ledger", "keysig", "chordread", "grand"].includes(session.skill);
    if (acc >= 0.9 && ear) earn.add("sharp_ear");
    if (acc >= 0.9 && reading) earn.add("reader");
    if (["quick", "level", "timed"].includes(session.kind) && acc >= 0.9) earn.add("exam_ace");
  }
  const since = new Date(Date.now() - 15 * 86400000);
  const rows = await db
    .select({ at: attempts.createdAt })
    .from(attempts)
    .where(and(eq(attempts.userId, userId), gte(attempts.createdAt, since)));
  const days = new Set(rows.map((r) => dayKey(r.at, tzMin)));
  const st = streakFrom(days, dayKey(Date.now(), tzMin));
  if (st >= 3) earn.add("streak3");
  if (st >= 7) earn.add("streak7");
  const [{ lessons }] = await db.select({ lessons: count() }).from(lessonProgress).where(eq(lessonProgress.userId, userId));
  if (lessons >= 3) earn.add("student");
  const fresh = [...earn].filter((c) => !have.has(c));
  for (const code of fresh) await db.insert(achievements).values({ userId, code }).onConflictDoNothing();
  return fresh;
}
