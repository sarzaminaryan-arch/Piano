"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { nextDifficulty, generate, playQuestion, type Kind, type Question } from "./engine";
import type { Clef } from "./music";
import { useApp } from "./store";
import { playChord, playIntervalPair, playNote, playSequence } from "./audio";

const AUDIO = {
  note: (m: number) => playNote(m),
  chord: (ms: number[]) => playChord(ms),
  seq: (ms: number[], step = 0.6) => playSequence(ms, step),
  pair: (a: number, b: number) => playIntervalPair(a, b),
};

export type Trainer = ReturnType<typeof useTrainer>;

/**
 * One training round: generates a question, times the answer, records the
 * attempt and adapts difficulty. Guards live in refs so microphone / MIDI
 * callbacks (which capture an old render) can never double-record.
 */
export function useTrainer(initialKind: Kind, opts?: { clef?: Clef | "auto" }) {
  const { noteSystem, logAttempt } = useApp();
  const [kind, setKindState] = useState<Kind>(initialKind);
  const [difficulty, setDifficulty] = useState(1);
  const [q, setQ] = useState<Question | null>(null);
  const [choice, setChoice] = useState<string | null>(null);
  const [answered, setAnswered] = useState(false);
  const [lastCorrect, setLastCorrect] = useState<boolean | null>(null);
  const [playing, setPlaying] = useState(false);
  const [recent, setRecent] = useState<string[]>([]);
  const [session, setSession] = useState({ total: 0, correct: 0, ms: 0 });

  const qRef = useRef<Question | null>(null);
  const answeredRef = useRef(false);
  const startedAtRef = useRef<number>(0);
  const sessionRef = useRef({ total: 0, correct: 0, ms: 0 });
  const difficultyRef = useRef(1);
  const recentRef = useRef<string[]>([]);
  const kindRef = useRef<Kind>(initialKind);

  const build = useCallback(
    (k: Kind, d: number, rec: string[]) => {
      const next = generate(k, d, noteSystem, rec, opts?.clef);
      qRef.current = next;
      answeredRef.current = false;
      startedAtRef.current = performance.now();
      recentRef.current = rec;
      kindRef.current = k;
      setQ(next);
      setChoice(null);
      setAnswered(false);
      setLastCorrect(null);
      setPlaying(false);
      setRecent(rec);
      return next;
    },
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [noteSystem, opts?.clef],
  );

  useEffect(() => {
    build(initialKind, 1, []);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // answer labels follow the chosen note-naming system
  useEffect(() => {
    if (!qRef.current) return;
    build(kindRef.current, difficultyRef.current, recentRef.current);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [noteSystem]);

  const setKind = (k: Kind) => {
    setKindState(k);
    setDifficulty(1);
    difficultyRef.current = 1;
    build(k, 1, []);
  };

  const play = useCallback(() => {
    const cur = qRef.current;
    if (!cur) return;
    startedAtRef.current = performance.now();
    setPlaying(true);
    playQuestion(cur, AUDIO);
    window.setTimeout(() => setPlaying(false), 900);
  }, []);

  const answer = useCallback(
    (id: string, override?: { correct?: boolean; given?: string }) => {
      const cur = qRef.current;
      if (!cur || answeredRef.current) return;
      answeredRef.current = true;

      const ms = Math.max(
        60,
        Math.min(60000, Math.round(performance.now() - (startedAtRef.current || performance.now()))),
      );
      const correct = override?.correct ?? id === cur.answer;
      const given = override?.given ?? id;
      setChoice(id);
      setAnswered(true);
      setLastCorrect(correct);

      const s = sessionRef.current;
      const total = s.total + 1;
      const correctTotal = s.correct + (correct ? 1 : 0);
      const sumMs = s.ms + ms;
      sessionRef.current = { total, correct: correctTotal, ms: sumMs };
      setSession({ total, correct: correctTotal, ms: sumMs });

      logAttempt({
        skill: cur.skill,
        expected: cur.answer,
        given,
        correct,
        responseMs: ms,
        difficulty: cur.difficulty,
      });

      recentRef.current = [...recentRef.current.slice(-4), cur.answer];
      setRecent(recentRef.current);

      const nextDiff = nextDifficulty(difficultyRef.current, correctTotal / total);
      difficultyRef.current = nextDiff;
      setDifficulty(nextDiff);
    },
    [logAttempt],
  );

  const next = useCallback(() => {
    build(kindRef.current, difficultyRef.current, [...recentRef.current].slice(-5));
  }, [build]);

  return {
    q,
    kind,
    setKind,
    difficulty,
    answered,
    choice,
    lastCorrect,
    answer,
    next,
    play,
    playing,
    session,
    accuracy: session.total ? session.correct / session.total : 0,
    recent,
  };
}
