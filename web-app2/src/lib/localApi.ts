"use client";
/**
 * «سرور محلی» داخل خود اپ.
 *
 * نسخهٔ اصلی این پروژه برای وب ساخته شده بود و اطلاعات را با درخواست‌های
 * `/api/...` به یک دیتابیس Postgres می‌فرستاد. برای اپ اندروید که کاملاً
 * آفلاین است، همان مسیرها و همان شکل داده‌ها اینجا روی حافظهٔ خود گوشی
 * (localStorage) پیاده‌سازی شده‌اند؛ بقیهٔ کد اپ بدون تغییر کار می‌کند.
 */
import { applyAttempt, SkillState } from "./adaptive";

const K_ATTEMPTS = "la_attempts";
const K_STATES = "la_skill_progress";
const K_SESSIONS = "la_sessions";
const K_LESSONS = "la_lessons";
const K_ACH = "la_achievements";
const K_USER = "la_user";
const K_SETTINGS = "la_settings";

export interface AttemptRow {
  skill: string;
  itemKey: string;
  expected: string;
  answer: string;
  isCorrect: boolean;
  responseMs: number;
  difficulty: number;
  mode: string;
  source: string;
  createdAt: number;
}
export interface SessionRow {
  id: number;
  kind: string;
  skill: string;
  total: number;
  correct: number;
  durationMs: number;
  createdAt: number;
}
interface AchRow {
  code: string;
  earnedAt: number;
}
interface UserRow {
  id: string;
  name: string;
  level: string;
  createdAt: number;
}
interface StoredSettings {
  language: string;
  noteNaming: string;
  theme: string;
  volume: number;
  inputMode: string;
  dailyGoal: number;
}

const read = <T,>(key: string, fallback: T): T => {
  if (typeof window === "undefined") return fallback;
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
};
const write = (key: string, value: unknown) => {
  if (typeof window === "undefined") return;
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    /* حافظه پر است — بی‌سر و صدا رد می‌شویم */
  }
};

const uid = () => {
  try {
    const raw = localStorage.getItem("pa_uid");
    if (raw) return raw;
  } catch {
    /* ignore */
  }
  return "local-user";
};

function getUser(): UserRow {
  const u = read<UserRow | null>(K_USER, null);
  if (u) return u;
  const fresh: UserRow = { id: uid(), name: "", level: "beginner", createdAt: Date.now() };
  write(K_USER, fresh);
  return fresh;
}

export const dayKey = (ts: number, tzMin: number) => Math.floor((ts - tzMin * 60000) / 86400000);

export function streakFrom(days: Set<number>, today: number) {
  let s = 0;
  let d = days.has(today) ? today : today - 1;
  while (days.has(d)) {
    s++;
    d--;
  }
  return s;
}

function evaluateAchievements(tzMin: number, session?: { kind: string; skill: string; total: number; correct: number }): string[] {
  const attempts = read<AttemptRow[]>(K_ATTEMPTS, []);
  const have = new Set(read<AchRow[]>(K_ACH, []).map((a) => a.code));
  const earn = new Set<string>();

  const total = attempts.length;
  const skills = new Set(attempts.map((a) => a.skill)).size;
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

  const since = Date.now() - 15 * 86400000;
  const days = new Set(attempts.filter((a) => a.createdAt >= since).map((a) => dayKey(a.createdAt, tzMin)));
  const st = streakFrom(days, dayKey(Date.now(), tzMin));
  if (st >= 3) earn.add("streak3");
  if (st >= 7) earn.add("streak7");

  if (read<string[]>(K_LESSONS, []).length >= 3) earn.add("student");

  const fresh = [...earn].filter((c) => !have.has(c));
  if (fresh.length) {
    const rows = read<AchRow[]>(K_ACH, []);
    for (const code of fresh) rows.push({ code, earnedAt: Date.now() });
    write(K_ACH, rows);
  }
  return fresh;
}

function progressPayload(tz: number) {
  const since = Date.now() - 90 * 86400000;
  const rows = read<AttemptRow[]>(K_ATTEMPTS, [])
    .filter((a) => a.createdAt >= since)
    .sort((a, b) => a.createdAt - b.createdAt)
    .slice(-6000);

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

  const stored = read<Record<string, SkillState>>(K_STATES, {});
  const skills = Object.entries(bySkill).map(([skill, s]) => {
    const last = s.recent.slice(-50);
    return {
      skill,
      total: s.total,
      accuracy: last.filter(Boolean).length / last.length,
      avgMs: s.ms / s.total,
      level: stored[skill]?.level ?? 1,
    };
  });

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

  const items = new Map<
    string,
    { skill: string; itemKey: string; expected: string; wrong: number; total: number; first: number; later: number; laterOk: number }
  >();
  for (const r of rows) {
    const k = r.skill + "|" + r.itemKey;
    let it = items.get(k);
    if (!it) {
      it = { skill: r.skill, itemKey: r.itemKey, expected: r.expected, wrong: 0, total: 0, first: r.createdAt, later: 0, laterOk: 0 };
      items.set(k, it);
    } else if (r.createdAt - it.first >= 20 * 3600000) {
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
    .map(({ skill, itemKey, expected, wrong, total: t }) => ({ skill, itemKey, expected, wrong, total: t }));
  const later = all.reduce((s, i) => s + i.later, 0);
  const laterOk = all.reduce((s, i) => s + i.laterOk, 0);

  const sessions = read<SessionRow[]>(K_SESSIONS, []);
  const practiceMs = sessions.reduce((s, r) => s + r.durationMs, 0);

  return {
    total,
    correct,
    accuracy: total ? correct / total : null,
    avgMs,
    practiceMs,
    retention: later >= 3 ? laterOk / later : null,
    streak: streakFrom(daySet, today),
    todayCount: weekly[6].total,
    skills,
    states: stored,
    weekly: weeklyOut,
    weak,
    sessions: [...sessions]
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 10)
      .map((s) => ({ ...s, createdAt: new Date(s.createdAt).toISOString() })),
    achievements: read<AchRow[]>(K_ACH, [])
      .sort((a, b) => b.earnedAt - a.earnedAt)
      .map((a) => ({ code: a.code, at: new Date(a.earnedAt).toISOString() })),
    lessons: read<string[]>(K_LESSONS, []),
  };
}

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

const clamp = (v: number, lo: number, hi: number) => Math.max(lo, Math.min(hi, v));
const str = (v: unknown, max: number) => String(v ?? "").slice(0, max);

/** همان رابط `api()` قبلی، ولی روی حافظهٔ گوشی. */
export async function localApi<T>(path: string, init?: RequestInit): Promise<T> {
  const method = (init?.method ?? "GET").toUpperCase();
  const [rawPath, rawQuery] = path.split("?");
  const route = rawPath.replace(/\/+$/, "");
  const query = new URLSearchParams(rawQuery ?? "");
  const body = init?.body ? (JSON.parse(String(init.body)) as unknown) : undefined;

  const reply = (data: unknown) => data as T;

  // ---- پروفایل و تنظیمات ----
  if (route === "/api/profile") {
    if (method === "GET") {
      const u = getUser();
      return reply({
        user: { ...u, createdAt: new Date(u.createdAt).toISOString() },
        settings: read<StoredSettings | null>(K_SETTINGS, null),
      });
    }
    if (method === "PUT") {
      const b = (body ?? {}) as { name?: string; level?: string; settings?: Partial<StoredSettings> };
      const u = getUser();
      if (typeof b.name === "string") u.name = b.name.slice(0, 60);
      if (b.level && ["beginner", "intermediate", "advanced"].includes(b.level)) u.level = b.level;
      write(K_USER, u);
      if (b.settings) {
        const cur = read<Partial<StoredSettings>>(K_SETTINGS, {});
        write(K_SETTINGS, { ...cur, ...b.settings });
      }
      return reply({ ok: true });
    }
    if (method === "DELETE") {
      write(K_ATTEMPTS, []);
      write(K_SESSIONS, []);
      write(K_STATES, {});
      write(K_ACH, []);
      write(K_LESSONS, []);
      return reply({ ok: true });
    }
  }

  // ---- تلاش‌ها (attempts) ----
  if (route === "/api/attempts" && method === "POST") {
    const b = body as In | { attempts: In[] };
    const list = (b && typeof b === "object" && "attempts" in (b as object) ? (b as { attempts: In[] }).attempts : [b as In]) ?? [];
    const rows = read<AttemptRow[]>(K_ATTEMPTS, []);
    const states = read<Record<string, SkillState>>(K_STATES, {});
    const out: Record<string, { level: number; change: number }> = {};

    for (const a of list.slice(0, 100)) {
      if (!a || !a.skill || typeof a.isCorrect !== "boolean") continue;
      rows.push({
        skill: str(a.skill, 24),
        itemKey: str(a.itemKey, 64),
        expected: str(a.expected, 200),
        answer: str(a.answer, 200),
        isCorrect: a.isCorrect,
        responseMs: clamp(Math.round(a.responseMs || 0), 0, 600000),
        difficulty: clamp(Math.round(a.difficulty || 1), 1, 5),
        mode: str(a.mode || "practice", 16),
        source: str(a.source || "screen", 12),
        createdAt: a.at ? Number(a.at) : Date.now(),
      });
      if (a.mode === "level") continue; // آزمون تعیین سطح، سطح را جابه‌جا نمی‌کند
      const cur = states[a.skill] ?? { level: 1, total: 0, correct: 0 };
      const { state, change } = applyAttempt({ level: cur.level, total: cur.total, correct: cur.correct }, a.isCorrect);
      states[a.skill] = state;
      out[a.skill] = { level: state.level, change };
    }
    // حافظه را بی‌نهایت پر نکنیم: ۲۰٬۰۰۰ رکورد آخر کافی است.
    write(K_ATTEMPTS, rows.slice(-20000));
    write(K_STATES, states);
    return reply({ ok: true, skills: out });
  }

  // ---- جلسه‌های تمرین ----
  if (route === "/api/sessions") {
    if (method === "POST") {
      const b = (body ?? {}) as { kind: string; skill: string; total: number; correct: number; durationMs: number; tz?: number };
      const rows = read<SessionRow[]>(K_SESSIONS, []);
      rows.push({
        id: Date.now(),
        kind: str(b.kind || "practice", 24),
        skill: str(b.skill || "mixed", 24),
        total: clamp(Math.round(b.total || 0), 0, 10000),
        correct: clamp(Math.round(b.correct || 0), 0, 10000),
        durationMs: clamp(Math.round(b.durationMs || 0), 0, 86400000),
        createdAt: Date.now(),
      });
      write(K_SESSIONS, rows.slice(-2000));
      const fresh = evaluateAchievements(b.tz ?? 0, { kind: b.kind, skill: b.skill, total: b.total, correct: b.correct });
      return reply({ ok: true, achievements: fresh });
    }
    const rows = read<SessionRow[]>(K_SESSIONS, [])
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 40)
      .map((s) => ({ ...s, createdAt: new Date(s.createdAt).toISOString() }));
    return reply({ sessions: rows });
  }

  // ---- درس‌ها ----
  if (route === "/api/lessons") {
    if (method === "POST") {
      const b = (body ?? {}) as { lessonId: string; tz?: number };
      if (!/^[a-z]\d{1,2}$/.test(b.lessonId || "")) throw new Error("400");
      const done = read<string[]>(K_LESSONS, []);
      if (!done.includes(b.lessonId)) done.push(b.lessonId);
      write(K_LESSONS, done);
      const fresh = evaluateAchievements(b.tz ?? 0);
      return reply({ completed: done, achievements: fresh });
    }
    return reply({ completed: read<string[]>(K_LESSONS, []) });
  }

  // ---- گزارش پیشرفت ----
  if (route === "/api/progress" && method === "GET") {
    return reply(progressPayload(Number(query.get("tz") || 0) || 0));
  }

  if (route === "/api/health") return reply({ ok: true });

  throw new Error("404");
}
