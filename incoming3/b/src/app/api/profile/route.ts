import { eq } from "drizzle-orm";
import { db } from "@/db";
import { users } from "@/db/schema";

export const dynamic = "force-dynamic";

export async function GET(req: Request) {
  const { searchParams } = new URL(req.url);
  const id = Number(searchParams.get("id"));
  if (!id) return Response.json({ error: "id required" }, { status: 400 });
  const rows = await db.select().from(users).where(eq(users.id, id));
  if (!rows[0]) return Response.json({ error: "not found" }, { status: 404 });
  return Response.json({ profile: rows[0] });
}

export async function POST(req: Request) {
  const body = (await req.json().catch(() => ({}))) as Record<string, string>;
  const rows = await db
    .insert(users)
    .values({
      name: body.name?.slice(0, 60) || "هنرجو",
      lang: body.lang === "en" ? "en" : "fa",
      noteSystem: body.noteSystem === "en" ? "en" : "fa",
      theme: body.theme === "paper" ? "paper" : "navy",
    })
    .returning();
  return Response.json({ profile: rows[0] });
}

export async function PATCH(req: Request) {
  const body = (await req.json().catch(() => ({}))) as Record<string, unknown>;
  const id = Number(body.id);
  if (!id) return Response.json({ error: "id required" }, { status: 400 });
  const patch: Partial<typeof users.$inferInsert> = {};
  if (typeof body.name === "string") patch.name = body.name.slice(0, 60);
  if (typeof body.lang === "string") patch.lang = body.lang === "en" ? "en" : "fa";
  if (typeof body.noteSystem === "string") patch.noteSystem = body.noteSystem === "en" ? "en" : "fa";
  if (typeof body.theme === "string") patch.theme = body.theme === "paper" ? "paper" : "navy";
  if (Object.keys(patch).length === 0) return Response.json({ profile: null });
  const rows = await db.update(users).set(patch).where(eq(users.id, id)).returning();
  return Response.json({ profile: rows[0] ?? null });
}
