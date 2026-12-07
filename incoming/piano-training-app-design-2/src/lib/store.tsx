"use client";

import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import { aggregate, type LocalAttempt, type Skill, type Stats } from "./engine";
import { makeT, type T } from "./i18n";
import { setVolume as applyVolume } from "./audio";

export type Lang = "fa" | "en";
export type Theme = "navy" | "paper";
export type NoteSystem = "fa" | "en";

type Profile = { id: number; name: string; level: number };

type Ctx = {
  lang: Lang;
  noteSystem: NoteSystem;
  theme: Theme;
  dir: "rtl" | "ltr";
  t: T;
  setLang: (l: Lang) => void;
  setNoteSystem: (n: NoteSystem) => void;
  setTheme: (t: Theme) => void;
  profile: Profile | null;
  rename: (name: string) => void;
  attempts: LocalAttempt[];
  logAttempt: (a: Omit<LocalAttempt, "clientId" | "at" | "serverId">) => void;
  stats: Stats;
  level: number;
  todayCount: number;
  sync: "idle" | "saving" | "error";
  volume: number;
  setVolume: (v: number) => void;
  midiOn: boolean;
  setMidiOn: (v: boolean) => void;
  seedDemo: () => void;
  clearData: () => void;
  go: (section: string) => void;
  section: string;
};

const AppCtx = createContext<Ctx | null>(null);

const K = {
  prefs: "pa_prefs",
  attempts: "pa_attempts",
  profile: "pa_profile",
};

type Prefs = { lang: Lang; noteSystem: NoteSystem; theme: Theme; volume: number; midiOn: boolean };

const DEFAULT_PREFS: Prefs = {
  lang: "fa",
  noteSystem: "fa",
  theme: "navy",
  volume: 0.7,
  midiOn: false,
};

function readJSON<T>(key: string, fallback: T): T {
  if (typeof window === "undefined") return fallback;
  try {
    const raw = localStorage.getItem(key);
    return raw ? ({ ...fallback, ...JSON.parse(raw) } as T) : fallback;
  } catch {
    return fallback;
  }
}

const uid = () => `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 9)}`;
const todayISO = (offsetDays = 0) =>
  new Date(Date.now() - offsetDays * 86400000).toISOString();

export function AppProvider({ children }: { children: React.ReactNode }) {
  const [prefs, setPrefs] = useState<Prefs>(DEFAULT_PREFS);
  const [profile, setProfile] = useState<Profile | null>(null);
  const [attempts, setAttempts] = useState<LocalAttempt[]>([]);
  const [sync, setSync] = useState<"idle" | "saving" | "error">("idle");
  const [section, setSection] = useState("home");
  const [ready, setReady] = useState(false);
  const hydrated = useRef(false);

  const lang = prefs.lang;
  const noteSystem = prefs.noteSystem;
  const theme = prefs.theme;
  const dir: "rtl" | "ltr" = lang === "fa" ? "rtl" : "ltr";

  /* ---------- hydrate from device storage ---------- */
  useEffect(() => {
    const p = readJSON<Prefs>(K.prefs, DEFAULT_PREFS);
    setPrefs(p);
    applyVolume(p.volume);
    try {
      const raw = localStorage.getItem(K.attempts);
      if (raw) setAttempts(JSON.parse(raw) as LocalAttempt[]);
      const prof = localStorage.getItem(K.profile);
      if (prof) setProfile(JSON.parse(prof) as Profile);
    } catch {
      /* corrupted storage — start clean */
    }
    hydrated.current = true;
    setReady(true);
  }, []);

  /* ---------- document-level language / theme ---------- */
  useEffect(() => {
    const el = document.documentElement;
    el.lang = lang;
    el.dir = lang === "fa" ? "rtl" : "ltr";
    el.dataset.theme = theme;
  }, [lang, theme]);

  useEffect(() => {
    if (!hydrated.current) return;
    try {
      localStorage.setItem(K.prefs, JSON.stringify(prefs));
    } catch {
      /* ignore quota */
    }
  }, [prefs]);

  useEffect(() => {
    if (!hydrated.current) return;
    try {
      localStorage.setItem(K.attempts, JSON.stringify(attempts.slice(-2000)));
    } catch {
      /* ignore quota */
    }
  }, [attempts]);

  const saveProfile = useCallback((p: Profile) => {
    setProfile(p);
    try {
      localStorage.setItem(K.profile, JSON.stringify(p));
    } catch {
      /* ignore */
    }
  }, []);

  /* ---------- server: profile + sync ---------- */
  const syncRef = useRef(false);
  useEffect(() => {
    if (!ready || syncRef.current) return;
    syncRef.current = true;

    (async () => {
      try {
        let p: Profile | null = profile;
        if (!p) {
          const res = await fetch("/api/profile", {
            method: "POST",
            headers: { "content-type": "application/json" },
            body: JSON.stringify({ name: lang === "fa" ? "هنرجو" : "Student" }),
          });
          const data = await res.json();
          if (data.profile) {
            p = { id: data.profile.id, name: data.profile.name, level: 1 };
            saveProfile(p);
          }
        }
        if (!p) return;

        const res = await fetch(`/api/attempts?userId=${p.id}`);
        const data = (await res.json()) as { rows?: unknown[] };
        const serverRows = (data.rows ?? []) as LocalAttempt[];

        setAttempts((local) => {
          const byServer = new Map<number, LocalAttempt>();
          local.forEach((l) => {
            if (l.serverId) byServer.set(l.serverId, l);
          });
          const merged = [...local];
          for (const r of serverRows) {
            if (r.serverId && byServer.has(r.serverId)) continue;
            merged.push(r);
          }
          merged.sort((a, b) => a.at.localeCompare(b.at));
          return merged;
        });

        // retry rows that never reached the server
        const pending = attempts.filter((a) => !a.serverId);
        for (const a of pending) {
          void pushAttempt(p.id, a).then((id) => {
            if (id) setAttempts((cur) => cur.map((c) => (c.clientId === a.clientId ? { ...c, serverId: id } : c)));
          });
        }
      } catch {
        setSync("error");
      }
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ready]);

  async function pushAttempt(userId: number, a: LocalAttempt): Promise<number | null> {
    try {
      const res = await fetch("/api/attempts", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({
          userId,
          skill: a.skill,
          expected: a.expected,
          given: a.given,
          correct: a.correct,
          responseMs: a.responseMs,
          difficulty: a.difficulty,
          demo: !!a.demo,
          at: a.at,
        }),
      });
      const data = await res.json();
      return data.row?.id ?? null;
    } catch {
      setSync("error");
      return null;
    }
  }

  const logAttempt: Ctx["logAttempt"] = useCallback(
    (a) => {
      const row: LocalAttempt = { ...a, clientId: uid(), at: new Date().toISOString() };
      setAttempts((cur) => [...cur, row]);
      setSync("saving");
      const pid = profile?.id;
      if (pid) {
        void pushAttempt(pid, row).then((id) => {
          if (id) {
            setAttempts((cur) => cur.map((c) => (c.clientId === row.clientId ? { ...c, serverId: id } : c)));
            setSync("idle");
          }
        });
      } else {
        setSync("idle");
      }
    },
    [profile],
  );

  const stats = useMemo(() => aggregate(attempts), [attempts]);
  const level = Math.min(12, 1 + Math.floor(stats.total / 40));
  const todayCount = useMemo(() => {
    const k = new Date().toISOString().slice(0, 10);
    return attempts.filter((a) => a.at.slice(0, 10) === k).length;
  }, [attempts]);

  const rename = useCallback(
    (name: string) => {
      setProfile((p) => {
        if (!p) return p;
        const next = { ...p, name };
        try {
          localStorage.setItem(K.profile, JSON.stringify(next));
        } catch {
          /* ignore */
        }
        if (p.id) void fetch("/api/profile", {
          method: "PATCH",
          headers: { "content-type": "application/json" },
          body: JSON.stringify({ id: p.id, name }),
        }).catch(() => undefined);
        return next;
      });
    },
    [],
  );

  const setPref = <K2 extends keyof Prefs>(key: K2, value: Prefs[K2]) =>
    setPrefs((p) => ({ ...p, [key]: value }));

  const seedDemo = useCallback(() => {
    const skills: Skill[] = ["note", "interval", "chord", "melody", "sight", "piano"];
    const base: Record<string, number> = { note: 0.9, interval: 0.76, chord: 0.62, melody: 0.7, sight: 0.88, piano: 0.8 };
    const rows: LocalAttempt[] = [];
    for (let d = 6; d >= 0; d--) {
      const count = 8 + Math.floor(Math.random() * 14);
      for (let i = 0; i < count; i++) {
        const skill = skills[Math.floor(Math.random() * skills.length)];
        const drift = (6 - d) * 0.012;
        const correct = Math.random() < Math.min(0.97, base[skill] + drift);
        rows.push({
          clientId: uid(),
          skill,
          expected: "—",
          given: "—",
          correct,
          responseMs: Math.round(900 + Math.random() * (correct ? 2200 : 3400)),
          difficulty: 1 + Math.floor(Math.random() * 3),
          at: todayISO(d),
          demo: true,
        });
      }
    }
    setAttempts((cur) => [...cur, ...rows]);
    if (profile?.id) {
      rows.forEach((r) => {
        void pushAttempt(profile.id, r).then((id) => {
          if (id) setAttempts((cur) => cur.map((c) => (c.clientId === r.clientId ? { ...c, serverId: id } : c)));
        });
      });
    }
  }, [profile]);

  const clearData = useCallback(() => {
    setAttempts([]);
    try {
      localStorage.removeItem(K.attempts);
    } catch {
      /* ignore */
    }
    if (profile?.id) {
      void fetch(`/api/attempts?userId=${profile.id}`, { method: "DELETE" }).catch(() => undefined);
    }
  }, [profile]);

  const value: Ctx = {
    lang,
    noteSystem,
    theme,
    dir,
    t: useMemo(() => makeT(lang), [lang]),
    setLang: (l) => setPref("lang", l),
    setNoteSystem: (n) => setPref("noteSystem", n),
    setTheme: (th) => setPref("theme", th),
    profile,
    rename,
    attempts,
    logAttempt,
    stats,
    level,
    todayCount,
    sync,
    volume: prefs.volume,
    setVolume: (v) => {
      setPref("volume", v);
      applyVolume(v);
    },
    midiOn: prefs.midiOn,
    setMidiOn: (v) => setPref("midiOn", v),
    seedDemo,
    clearData,
    go: setSection,
    section,
  };

  return <AppCtx.Provider value={value}>{children}</AppCtx.Provider>;
}

export function useApp(): Ctx {
  const ctx = useContext(AppCtx);
  if (!ctx) throw new Error("useApp must be used inside AppProvider");
  return ctx;
}
