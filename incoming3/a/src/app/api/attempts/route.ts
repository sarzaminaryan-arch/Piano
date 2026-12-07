import { and, eq } from "drizzle-orm";
import { db } from "@/db";
import { attempts, skillProgress } from "@/db/schema";
import { applyAttempt } from "@/lib/adaptive";
import { handle, requireUser } from "@/lib/server";

export const dynamic = "force-dynamic";

interface In {
  skill: string;
  itemKey: string;
  expected: string;
  answer: string;
  isCorrect: boolean;
  responseMs: number;
  difficulty: number;
  mode: string;
  source: string;
  at?: number;
}

export const POST = handle(async (req) => {
  const userId = await requireUser(req);
  const body = (await req.json()) as In | { attempts: In[] };
  const list = "attempts" in body ? body.attempts : [body];
  const out: Record<string, { level: number; change: number }> = {};
  for (const a of list.slice(0, 100)) {
    if (!a.skill || typeof a.isCorrect !== "boolean") continue;
    await db.insert(attempts).values({
      userId,
      skill: String(a.skill).slice(0, 24),
      itemKey: String(a.itemKey || "").slice(0, 64),
      expected: String(a.expected || "").slice(0, 200),
      answer: String(a.answer || "").slice(0, 200),
      isCorrect: a.isCorrect,
      responseMs: Math.max(0, Math.min(600000, Math.round(a.responseMs || 0))),
      difficulty: Math.max(1, Math.min(5, Math.round(a.difficulty || 1))),
      mode: String(a.mode || "practice").slice(0, 16),
      source: String(a.source || "screen").slice(0, 12),
      createdAt: a.at ? new Date(a.at) : new Date(),
    });
    if (a.mode === "level") continue; // placement exam does not move levels
    const [row] = await db
      .select()
      .from(skillProgress)
      .where(and(eq(skillProgress.userId, userId), eq(skillProgress.skill, a.skill)));
    const cur = row ?? { level: 1, windowTotal: 0, windowCorrect: 0 };
    const { state, change } = applyAttempt({ level: cur.level, total: cur.windowTotal, correct: cur.windowCorrect }, a.isCorrect);
    if (row)
      await db
        .update(skillProgress)
        .set({ level: state.level, windowTotal: state.total, windowCorrect: state.correct, updatedAt: new Date() })
        .where(eq(skillProgress.id, row.id));
    else
      await db.insert(skillProgress).values({
        userId,
        skill: a.skill,
        level: state.level,
        windowTotal: state.total,
        windowCorrect: state.correct,
      });
    out[a.skill] = { level: state.level, change };
  }
  return Response.json({ ok: true, skills: out });
});
