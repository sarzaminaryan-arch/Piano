"use client";
import { SkillState } from "./adaptive";
import { localApi } from "./localApi";

const K_UID = "pa_uid";
const K_QUEUE = "pa_queue";
const K_STATES = "pa_skill_states";
const K_WEAK = "pa_weak";

export function getUserId(): string {
  if (typeof window === "undefined") return "";
  let id = localStorage.getItem(K_UID);
  if (!id) {
    id =
      (typeof crypto !== "undefined" && "randomUUID" in crypto
        ? crypto.randomUUID()
        : Math.random().toString(36).slice(2) + Date.now().toString(36)) || "anon";
    localStorage.setItem(K_UID, id);
  }
  return id;
}

/**
 * همهٔ درخواست‌های اپ از همین‌جا رد می‌شوند.
 * در اپ اندروید (بدون سرور و بدون اینترنت) به «سرور محلی» روی حافظهٔ گوشی می‌رود؛
 * اگر روزی همین کد را روی وب اجرا کردید، همان مسیرهای سرور واقعی صدا زده می‌شود.
 */
export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  if (typeof window !== "undefined" && path.startsWith("/api/")) {
    return localApi<T>(path, init);
  }
  const res = await fetch(path, {
    ...init,
    headers: { "content-type": "application/json", "x-user-id": getUserId(), ...(init?.headers || {}) },
  });
  if (!res.ok) throw new Error(String(res.status));
  return (await res.json()) as T;
}

interface QItem {
  path: string;
  method: string;
  body: unknown;
}
function readQueue(): QItem[] {
  try {
    return JSON.parse(localStorage.getItem(K_QUEUE) || "[]");
  } catch {
    return [];
  }
}
export async function flushQueue() {
  if (typeof window === "undefined") return;
  let q = readQueue();
  while (q.length) {
    const it = q[0];
    try {
      await api(it.path, { method: it.method, body: JSON.stringify(it.body) });
      q = q.slice(1);
      localStorage.setItem(K_QUEUE, JSON.stringify(q));
    } catch {
      return;
    }
  }
}
/** Offline-first: try network, otherwise keep in a local queue for later sync. */
export async function sendOrQueue<T = unknown>(path: string, body: unknown, method = "POST"): Promise<T | null> {
  try {
    await flushQueue();
    return await api<T>(path, { method, body: JSON.stringify(body) });
  } catch {
    const q = readQueue();
    q.push({ path, method, body });
    localStorage.setItem(K_QUEUE, JSON.stringify(q.slice(-500)));
    return null;
  }
}

export function loadSkillStates(): Record<string, SkillState> {
  if (typeof window === "undefined") return {};
  try {
    return JSON.parse(localStorage.getItem(K_STATES) || "{}");
  } catch {
    return {};
  }
}
export function saveSkillStates(s: Record<string, SkillState>) {
  localStorage.setItem(K_STATES, JSON.stringify(s));
}
export function loadWeak(): string[] {
  try {
    return JSON.parse(localStorage.getItem(K_WEAK) || "[]");
  } catch {
    return [];
  }
}
export function saveWeak(w: string[]) {
  localStorage.setItem(K_WEAK, JSON.stringify(w));
}
export const stateOf = (s: Record<string, SkillState>, skill: string): SkillState =>
  s[skill] ?? { level: 1, total: 0, correct: 0 };
