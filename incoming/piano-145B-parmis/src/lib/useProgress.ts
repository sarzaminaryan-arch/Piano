"use client";
import { useCallback, useEffect, useState } from "react";
import { api, loadSkillStates, saveSkillStates, saveWeak } from "./api";
import { SkillState } from "./adaptive";

export interface ProgressData {
  total: number;
  correct: number;
  accuracy: number | null;
  avgMs: number;
  practiceMs: number;
  retention: number | null;
  streak: number;
  todayCount: number;
  skills: { skill: string; total: number; accuracy: number; avgMs: number; level: number }[];
  states: Record<string, SkillState>;
  weekly: { date: string; total: number; correct: number }[];
  weak: { skill: string; itemKey: string; expected: string; wrong: number; total: number }[];
  sessions: { id: number; kind: string; skill: string; total: number; correct: number; durationMs: number; createdAt: string }[];
  achievements: { code: string; at: string }[];
  lessons: string[];
}

export function useProgress() {
  const [data, setData] = useState<ProgressData | null>(null);
  const [error, setError] = useState(false);
  const [version, setVersion] = useState(0);
  useEffect(() => {
    let alive = true;
    api<ProgressData>(`/api/progress?tz=${new Date().getTimezoneOffset()}`)
      .then((d) => {
        if (!alive) return;
        setData(d);
        saveSkillStates({ ...loadSkillStates(), ...d.states });
        saveWeak(d.weak.map((w) => w.itemKey));
      })
      .catch(() => alive && setError(true));
    return () => {
      alive = false;
    };
  }, [version]);
  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { data, error, reload };
}
