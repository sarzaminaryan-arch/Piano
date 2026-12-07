import { desc, eq, gte, and } from "drizzle-orm";
import { db } from "@/db";
import { achievements, attempts, lessonProgress, sessions, skillProgress } from "@/db/schema";
import { dayKey, handle, requireUser, streakFrom } from "@/lib/server";

export const dynamic = "force-dynamic";

export const GET = handle(async (req) => {
  const userId = await requireUser(req);
  const tz = Number(new URL(req.url).searchParams.get("tz") || 0) || 0;
  const since = new Date(Date.now() - 90 * 86400000);
  const rows = await db
    .select()
    .from(attempts)
    .where(and(eq(attempts.userId, userId), gte(attempts.createdAt, since)))
    .orderBy(attempts.createdAt)
    .limit(6000);

  const total = rows.length;
  const correct = rows.filter((r) => r.isCorrect).length;
  const avgMs = total ? rows.reduce((s, r) => s + r.responseMs, 0) / total : 0;

  const bySkill: Record<string, { total: number; correct: number; ms: number; recent: boolean[] }> = {};
  for (const r of rows) {
    const s = (bySkill[r.skill] ??= { total: 0, correct: 0, ms: 0, recent: [] });
    s.total++;
    if (r.isCorrect) s.correct++;
    s.ms += r.responseMs;
    s.recent.push(r.isCorrect);
  }
  const lv = await db.select().from(skillProgress).where(eq(skillProgress.userId, userId));
  const states: Record<string, { level: number; total: number; correct: number }> = {};
  for (const l of lv) states[l.skill] = { level: l.level, total: l.windowTotal, correct: l.windowCorrect };
  const skills = Object.entries(bySkill).map(([skill, s]) => {
    const last = s.recent.slice(-50);
    return {
      skill,
      total: s.total,
      accuracy: last.filter(Boolean).length / last.length,
      avgMs: s.ms / s.total,
      level: states[skill]?.level ?? 1,
    };
  });

  // weekly
  const today = dayKey(Date.now(), tz);
  const weekly = Array.from({ length: 7 }, (_, i) => ({ day: today - (6 - i), total: 0, correct: 0 }));
  const daySet = new Set<number>();
  for (const r of rows) {
    const d = dayKey(r.createdAt, tz);
    daySet.add(d);
    const w = weekly.find((x) => x.day === d);
    if (w) {
      w.total++;
      if (r.isCorrect) w.correct++;
    }
  }
  const weeklyOut = weekly.map((w) => ({
    date: new Date(w.day * 86400000).toISOString().slice(0, 10),
    total: w.total,
    correct: w.correct,
  }));
  const todayCount = weekly[6].total;

  // error patterns + retention
  const items = new Map<string, { skill: string; itemKey: string; expected: string; wrong: number; total: number; first: number; later: number; laterOk: number }>();
  for (const r of rows) {
    const k = r.skill + "|" + r.itemKey;
    let it = items.get(k);
    const t = r.createdAt.getTime();
    if (!it) {
      it = { skill: r.skill, itemKey: r.itemKey, expected: r.expected, wrong: 0, total: 0, first: t, later: 0, laterOk: 0 };
      items.set(k, it);
    } else if (t - it.first >= 20 * 3600000) {
      it.later++;
      if (r.isCorrect) it.laterOk++;
    }
    it.total++;
    if (!r.isCorrect) it.wrong++;
    it.expected = r.expected;
  }
  const all = [...items.values()];
  const weak = all
    .filter((i) => i.wrong >= 2 && i.wrong / i.total >= 0.4)
    .sort((a, b) => b.wrong - a.wrong)
    .slice(0, 8)
    .map(({ skill, itemKey, expected, wrong, total }) => ({ skill, itemKey, expected, wrong, total }));
  const later = all.reduce((s, i) => s + i.later, 0);
  const laterOk = all.reduce((s, i) => s + i.laterOk, 0);

  const ss = await db.select().from(sessions).where(eq(sessions.userId, userId)).orderBy(desc(sessions.createdAt)).limit(10);
  const practiceMs = ss.length
    ? (await db.select({ d: sessions.durationMs }).from(sessions).where(eq(sessions.userId, userId))).reduce((s, r) => s + r.d, 0)
    : 0;
  const ach = await db.select().from(achievements).where(eq(achievements.userId, userId)).orderBy(desc(achievements.earnedAt));
  const lessons = await db.select().from(lessonProgress).where(eq(lessonProgress.userId, userId));

  return Response.json({
    total,
    correct,
    accuracy: total ? correct / total : null,
    avgMs,
    practiceMs,
    retention: later >= 3 ? laterOk / later : null,
    streak: streakFrom(daySet, today),
    todayCount,
    skills,
    states,
    weekly: weeklyOut,
    weak,
    sessions: ss,
    achievements: ach.map((a) => ({ code: a.code, at: a.earnedAt })),
    lessons: lessons.map((l) => l.lessonId),
  });
});
