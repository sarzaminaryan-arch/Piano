import { and, asc, eq } from "drizzle-orm";
import { db } from "@/db";
import { attempts } from "@/db/schema";

export const dynamic = "force-dynamic";

export async function GET(req: Request) {
  const { searchParams } = new URL(req.url);
  const userId = Number(searchParams.get("userId"));
  if (!userId) return Response.json({ rows: [] });
  const rows = await db
    .select()
    .from(attempts)
    .where(eq(attempts.userId, userId))
    .orderBy(asc(attempts.createdAt))
    .limit(3000);
  return Response.json({
    rows: rows.map((r) => ({
      serverId: r.id,
      skill: r.skill,
      expected: r.expected,
      given: r.given,
      correct: r.correct,
      responseMs: r.responseMs,
      difficulty: r.difficulty,
      at: r.createdAt.toISOString(),
      demo: r.demo,
      clientId: `srv-${r.id}`,
    })),
  });
}

export async function POST(req: Request) {
  const body = (await req.json().catch(() => ({}))) as {
    userId?: number;
    skill?: string;
    expected?: string;
    given?: string;
    correct?: boolean;
    responseMs?: number;
    difficulty?: number;
    demo?: boolean;
    at?: string;
  };
  if (!body.userId) return Response.json({ error: "userId required" }, { status: 400 });
  const rows = await db
    .insert(attempts)
    .values({
      userId: body.userId,
      skill: (body.skill ?? "note").slice(0, 24),
      expected: String(body.expected ?? "").slice(0, 120),
      given: String(body.given ?? "").slice(0, 120),
      correct: !!body.correct,
      responseMs: Math.max(0, Math.min(600000, Math.round(body.responseMs ?? 0))),
      difficulty: Math.max(1, Math.min(3, Math.round(body.difficulty ?? 1))),
      demo: !!body.demo,
      createdAt: body.at ? new Date(body.at) : undefined,
    })
    .returning();
  return Response.json({ row: rows[0] });
}

export async function DELETE(req: Request) {
  const { searchParams } = new URL(req.url);
  const userId = Number(searchParams.get("userId"));
  if (!userId) return Response.json({ ok: false }, { status: 400 });
  await db.delete(attempts).where(and(eq(attempts.userId, userId)));
  return Response.json({ ok: true });
}
