"use client";
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, ReactNode } from "react";
import { api, flushQueue, getUserId, sendOrQueue } from "@/lib/api";
import { digits, translate } from "@/lib/i18n";
import { Lang, NameCtx, NoteNaming } from "@/lib/music";
import { piano } from "@/lib/audio";

export interface Settings {
  language: Lang;
  noteNaming: NoteNaming;
  theme: "dark" | "light";
  volume: number;
  inputMode: "screen" | "midi" | "mic";
  dailyGoal: number;
}
export interface Profile {
  name: string;
  level: "beginner" | "intermediate" | "advanced";
  createdAt?: string;
}
const DEFAULT_SETTINGS: Settings = {
  language: "fa",
  noteNaming: "solfege",
  theme: "dark",
  volume: 0.8,
  inputMode: "screen",
  dailyGoal: 20,
};
interface Ctx {
  ready: boolean;
  onboarded: boolean;
  lang: Lang;
  dir: "rtl" | "ltr";
  settings: Settings;
  profile: Profile;
  nameCtx: NameCtx;
  t: (k: string, v?: Record<string, string | number>) => string;
  n: (x: string | number) => string;
  setSettings: (p: Partial<Settings>) => void;
  setProfile: (p: Partial<Profile>) => void;
  completeOnboarding: (s: Partial<Settings>, p: Partial<Profile>) => void;
}
const AppCtx = createContext<Ctx | null>(null);
export const useApp = () => {
  const c = useContext(AppCtx);
  if (!c) throw new Error("AppProvider missing");
  return c;
};

export function AppProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [onboarded, setOnboarded] = useState(false);
  const [settings, setSettingsState] = useState<Settings>(DEFAULT_SETTINGS);
  const [profile, setProfileState] = useState<Profile>({ name: "", level: "beginner" });
  const syncTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    let s = DEFAULT_SETTINGS;
    let p: Profile = { name: "", level: "beginner" };
    try {
      const ls = localStorage.getItem("pa_settings");
      if (ls) s = { ...s, ...JSON.parse(ls) };
      const lp = localStorage.getItem("pa_profile");
      if (lp) p = { ...p, ...JSON.parse(lp) };
    } catch {}
    const ob = localStorage.getItem("pa_onboarded") === "1";
    getUserId();
    setSettingsState(s);
    setProfileState(p);
    setOnboarded(ob);
    setReady(true);
    void flushQueue();
    api<{ user: { name: string; level: Profile["level"]; createdAt: string } }>("/api/profile")
      .then((r) => setProfileState((cur) => ({ ...cur, createdAt: r.user.createdAt })))
      .catch(() => {});
    const on = () => void flushQueue();
    window.addEventListener("online", on);
    // داخل اپ اندروید فایل‌ها از خود برنامه سرو می‌شوند و Service Worker لازم نیست.
    const isNativeShell = typeof location !== "undefined" && /appassets\.androidplatform\.net|^https?:\/\/127\.0\.0\.1/.test(location.origin);
    if (!isNativeShell && "serviceWorker" in navigator) navigator.serviceWorker.register("/sw.js").catch(() => {});
    return () => window.removeEventListener("online", on);
  }, []);

  useEffect(() => {
    if (!ready) return;
    const d = document.documentElement;
    d.lang = settings.language;
    d.dir = settings.language === "fa" ? "rtl" : "ltr";
    d.dataset.theme = settings.theme;
    piano.setVolume(settings.volume);
    localStorage.setItem("pa_settings", JSON.stringify(settings));
  }, [settings, ready]);
  useEffect(() => {
    if (ready) localStorage.setItem("pa_profile", JSON.stringify(profile));
  }, [profile, ready]);

  const scheduleSync = useCallback((s: Settings, p: Profile) => {
    if (syncTimer.current) clearTimeout(syncTimer.current);
    syncTimer.current = setTimeout(() => {
      void sendOrQueue("/api/profile", { name: p.name, level: p.level, settings: s }, "PUT");
    }, 600);
  }, []);

  const setSettings = useCallback(
    (patch: Partial<Settings>) => {
      const next = { ...settings, ...patch };
      setSettingsState(next);
      scheduleSync(next, profile);
    },
    [settings, profile, scheduleSync],
  );
  const setProfile = useCallback(
    (patch: Partial<Profile>) => {
      const next = { ...profile, ...patch };
      setProfileState(next);
      scheduleSync(settings, next);
    },
    [settings, profile, scheduleSync],
  );
  const completeOnboarding = useCallback(
    (s: Partial<Settings>, p: Partial<Profile>) => {
      const ns = { ...settings, ...s };
      const np = { ...profile, ...p };
      setSettingsState(ns);
      setProfileState(np);
      localStorage.setItem("pa_onboarded", "1");
      setOnboarded(true);
      scheduleSync(ns, np);
    },
    [settings, profile, scheduleSync],
  );

  const lang = settings.language;
  const value = useMemo<Ctx>(
    () => ({
      ready,
      onboarded,
      lang,
      dir: lang === "fa" ? "rtl" : "ltr",
      settings,
      profile,
      nameCtx: { lang, naming: settings.noteNaming },
      t: (k, v) => translate(lang, k, v ? Object.fromEntries(Object.entries(v).map(([a, b]) => [a, typeof b === "number" ? digits(b, lang) : b])) : undefined),
      n: (x) => digits(x, lang),
      setSettings,
      setProfile,
      completeOnboarding,
    }),
    [ready, onboarded, lang, settings, profile, setSettings, setProfile, completeOnboarding],
  );
  return <AppCtx.Provider value={value}>{children}</AppCtx.Provider>;
}
