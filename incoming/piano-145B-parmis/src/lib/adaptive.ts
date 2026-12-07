// Simple, controllable adaptive-difficulty rule shared by client and server.
export const WINDOW = 8;
export const MAX_LEVEL = 5;

export interface SkillState {
  level: number;
  total: number;
  correct: number;
}

export function applyAttempt(
  s: SkillState,
  correct: boolean,
): { state: SkillState; change: -1 | 0 | 1 } {
  const total = s.total + 1;
  const ok = s.correct + (correct ? 1 : 0);
  if (total < WINDOW) return { state: { level: s.level, total, correct: ok }, change: 0 };
  const acc = ok / total;
  let level = s.level;
  let change: -1 | 0 | 1 = 0;
  if (acc < 0.6 && level > 1) {
    level -= 1;
    change = -1;
  } else if (acc > 0.85 && level < MAX_LEVEL) {
    level += 1;
    change = 1;
  }
  return { state: { level, total: 0, correct: 0 }, change };
}
