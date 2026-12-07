/* Question generation + adaptive difficulty + reporting maths. */
import {
  CHORDS,
  CHORD_BY_ID,
  INTERVALS,
  INTERVAL_BY_ID,
  LETTERS,
  PERSIAN_LETTERS,
  type Clef,
  defaultClef,
  faDigits,
  spell,
  staffPosition,
} from "./music";
import type { NoteSystem } from "./music";

export type Skill = "note" | "interval" | "chord" | "melody" | "sight" | "piano" | "exam";
export type Kind = "note" | "interval" | "chord" | "melody" | "sight" | "piano";

export type Option = { id: string; label: string; sub?: string };

export type Question = {
  skill: Skill;
  kind: Kind;
  midis: number[];
  answer: string;
  options: Option[];
  clef?: Clef;
  prefer?: "sharp" | "flat";
  direction?: "ascending" | "descending";
  explain: { fa: string; en: string };
  difficulty: number;
};

const rand = (min: number, max: number) => Math.floor(Math.random() * (max - min + 1)) + min;
const pick = <T,>(arr: T[]): T => arr[rand(0, arr.length - 1)];
const shuffle = <T,>(arr: T[]): T[] => {
  const a = [...arr];
  for (let i = a.length - 1; i > 0; i--) {
    const j = rand(0, i);
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
};

const ANCHORS: Record<number, { fa: string; en: string }> = {
  48: { fa: "اولین دوی سمت چپ پیانو", en: "the first C on the left of the keyboard" },
  60: { fa: "دوی میانی، کنار نشان پیانو", en: "middle C, beside the piano's centre" },
  69: { fa: "لای کوک استاندارد ۴۴۰ هرتز", en: "the tuning note A440" },
  84: { fa: "بالاترین دوی پیانوی استاندارد", en: "the top C of a standard piano" },
};

function optionLabel(id: string, system: NoteSystem): Option {
  const m = /^([A-G])(#|b)?$/.exec(id);
  if (!m) return { id, label: id };
  const letter = m[1];
  const acc = m[2] ?? "";
  const idx = LETTERS.indexOf(letter);
  const accFa = acc === "#" ? "♯" : acc === "b" ? "♭" : "";
  if (system === "fa") return { id, label: `${PERSIAN_LETTERS[idx]}${accFa}`, sub: id };
  return { id, label: `${letter}${acc}`, sub: PERSIAN_LETTERS[idx] };
}

function noteRange(difficulty: number): [number, number] {
  if (difficulty <= 1) return [48, 72]; // C3 – C5
  if (difficulty === 2) return [48, 79]; // C3 – B5
  return [43, 84]; // G2 – C6
}

/* ---------- builders ---------- */

export function noteQuestion(
  difficulty: number,
  system: NoteSystem,
  recent: string[],
  skill: Skill = "note",
): Question {
  const [lo, hi] = noteRange(difficulty);
  let midi = rand(lo, hi);
  let guard = 0;
  while (recent.includes(spell(midi).id) && guard++ < 12) midi = rand(lo, hi);
  const prefer: "sharp" | "flat" = Math.random() < 0.5 ? "sharp" : "flat";
  const spelled = spell(midi, prefer);
  const answerId = spelled.id;

  const poolSize = difficulty <= 1 ? 4 : difficulty === 2 ? 7 : 12;
  const pool: string[] =
    poolSize <= 7
      ? LETTERS.map((l) => l)
      : ["C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"];
  const distractors = shuffle(pool.filter((p) => p !== answerId)).slice(0, poolSize - 1);
  const options = shuffle([answerId, ...distractors]).map((id) => optionLabel(id, system));

  const anchor = ANCHORS[midi];
  const letterFa = spelled.persian;
  const explain = {
    fa: anchor
      ? `پاسخ درست ${letterFa} (${spelled.letter}${spelled.acc ? (spelled.acc === 1 ? "♯" : "♭") : ""}${spelled.octave}) بود — ${anchor.fa}.`
      : `پاسخ درست ${letterFa} (${spelled.letter}${spelled.acc ? (spelled.acc === 1 ? "♯" : "♭") : ""}${spelled.octave}) بود. روی پیانو از نزدیک‌ترین نت لنگر فاصله را بشمار.`,
    en: `The answer was ${spelled.letter}${spelled.acc ? (spelled.acc === 1 ? "#" : "b") : ""}${spelled.octave}${
      anchor ? ` — ${anchor.en}.` : ". Count from the nearest landmark key."
    }`,
  };

  return { skill, kind: "note", midis: [midi], answer: answerId, options, prefer, explain, difficulty };
}

export function intervalQuestion(difficulty: number, system: NoteSystem, recent: string[]): Question {
  const allowed =
    difficulty <= 1
      ? ["P4", "P5", "P8", "M3", "m3"]
      : difficulty === 2
        ? ["m2", "M2", "m3", "M3", "P4", "P5", "m6", "M6", "P8"]
        : INTERVALS.map((i) => i.id);
  const id = pick(allowed.filter((a) => !recent.includes(a)) .length ? allowed.filter((a) => !recent.includes(a)) : allowed);
  const iv = INTERVAL_BY_ID[id];
  const direction: "ascending" | "descending" = difficulty <= 1 ? "ascending" : pick(["ascending", "descending"]);
  const root = rand(48, 72);
  const second = direction === "ascending" ? root + iv.semi : root - iv.semi;
  if (second < 40 || second > 84) return intervalQuestion(difficulty, system, recent);

  const pool = allowed.length > 6 ? allowed : shuffle(allowed).slice(0, Math.max(5, allowed.length));
  const options = shuffle([id, ...pool.filter((p) => p !== id).slice(0, 4)]).map((x) => {
    const it = INTERVAL_BY_ID[x];
    return system === "fa"
      ? { id: x, label: it.fa, sub: it.en }
      : { id: x, label: it.en, sub: it.fa };
  });

  const dirFa = direction === "ascending" ? "صعودی" : "نزولی";
  const dirEn = direction;
  return {
    skill: "interval",
    kind: "interval",
    midis: [root, second],
    answer: id,
    options,
    direction,
    explain: {
      fa: `${iv.fa} — ${iv.character.fa} (${dirFa})`,
      en: `${iv.en} — ${iv.character.en} (${dirEn})`,
    },
    difficulty,
  };
}

export function chordQuestion(difficulty: number, system: NoteSystem, recent: string[]): Question {
  const allowed =
    difficulty <= 1
      ? ["maj", "min"]
      : difficulty === 2
        ? ["maj", "min", "dim", "aug"]
        : CHORDS.map((c) => c.id);
  const filtered = allowed.filter((a) => !recent.includes(a));
  const id = pick(filtered.length ? filtered : allowed);
  const q = CHORD_BY_ID[id];
  const root = rand(45, 65);
  const midis = q.semis.map((s) => root + s);

  const options = shuffle([id, ...allowed.filter((a) => a !== id).slice(0, 4)]).map((x) => {
    const c = CHORD_BY_ID[x];
    return system === "fa" ? { id: x, label: c.fa, sub: c.en } : { id: x, label: c.en, sub: c.fa };
  });

  return {
    skill: "chord",
    kind: "chord",
    midis,
    answer: id,
    options,
    explain: {
      fa: `${q.fa} — ${q.formula.fa}. ${q.character.fa}`,
      en: `${q.en} — ${q.formula.en}. ${q.character.en}`,
    },
    difficulty,
  };
}

export function melodyQuestion(difficulty: number, system: NoteSystem, recent: string[]): Question {
  const length = difficulty <= 1 ? 3 : difficulty === 2 ? 4 : 5;
  const scale = Math.random() < 0.5 ? [0, 2, 4, 5, 7, 9, 11] : [0, 2, 3, 5, 7, 8, 10];
  const root = rand(55, 64);
  const midis: number[] = [];
  let step = rand(0, 6);
  for (let i = 0; i < length; i++) {
    midis.push(root + scale[step] + (i > 0 && Math.random() < 0.18 ? 12 : 0));
    const move = pick([-2, -1, -1, 1, 1, 2]);
    step = Math.max(0, Math.min(6, step + move));
  }

  const key = midis.map((m) => spell(m).id).join(" ");
  const makeOptions = (): Option[] => {
    const set = new Set<string>([key]);
    let guard = 0;
    while (set.size < 3 && guard++ < 40) {
      const alt = midis.map((m) => {
        const shift = pick([-2, -1, 1, 2, 5, -5]);
        return spell(Math.max(48, Math.min(84, m + shift))).id;
      });
      set.add(alt.join(" "));
    }
    return shuffle([...set]).map((seq) => ({
      id: seq,
      label: seq
        .split(" ")
        .map((x) => optionLabel(x, system).label)
        .join(" "),
      sub: seq,
    }));
  };

  const recentHit = recent.includes(key);
  const options = recentHit ? shuffle([key, ...makeOptions().map((o) => o.id).filter((x) => x !== key)].slice(0, 3)).map((seq) => ({
    id: seq,
    label: seq.split(" ").map((x) => optionLabel(x, system).label).join(" "),
    sub: seq,
  })) : makeOptions();

  const contour = midis[midis.length - 1] > midis[0] ? "صعودی" : midis[midis.length - 1] < midis[0] ? "نزولی" : "برگشتی";
  const contourEn = midis[midis.length - 1] > midis[0] ? "rising" : midis[midis.length - 1] < midis[0] ? "falling" : "turning";

  return {
    skill: "melody",
    kind: "melody",
    midis,
    answer: key,
    options,
    explain: {
      fa: `ترتیب درست ${midis.map((m) => spell(m).persian).join("، ")} بود؛ ملودی ${contour} بود و ${midis.length} نت داشت.`,
      en: `The sequence was ${midis.map((m) => spell(m).letter).join(" ")} — a ${contourEn} ${midis.length}-note phrase.`,
    },
    difficulty,
  };
}

export function sightQuestion(
  difficulty: number,
  system: NoteSystem,
  recent: string[],
  clefPref: Clef | "auto" = "auto",
): Question {
  const prefer: "sharp" | "flat" = Math.random() < 0.5 ? "sharp" : "flat";
  const [lo, hi]: [number, number] =
    difficulty <= 1 ? [60, 76] : difficulty === 2 ? [53, 79] : [48, 81];
  let midi = rand(lo, hi);
  let guard = 0;
  const id = (m: number) => `${spell(m, prefer).letter}${spell(m, prefer).acc}${staffPosition(m, defaultClef(m), prefer)}`;
  while (recent.includes(id(midi)) && guard++ < 12) midi = rand(lo, hi);

  const clef: Clef = clefPref === "auto" ? defaultClef(midi) : clefPref;
  const spelled = spell(midi, prefer);
  const answerId = `${spelled.letter}${spelled.acc === 1 ? "#" : spelled.acc === -1 ? "b" : ""}`;

  const pool = LETTERS.map((l) => l);
  const distractors = shuffle(pool.filter((p) => p !== answerId)).slice(0, difficulty <= 1 ? 4 : 6);
  const options = shuffle([answerId, ...distractors]).map((x) => optionLabel(x, system));

  const pos = staffPosition(midi, clef, prefer);
  const place =
    pos % 2 === 0
      ? { fa: `روی خط ${faDigits(pos / 2 + 1)}`, en: `on line ${pos / 2 + 1}` }
      : { fa: `در فاصلهٔ ${faDigits((pos + 1) / 2)}`, en: `in space ${(pos + 1) / 2}` };
  const below = pos < 0;
  const above = pos > 8;

  return {
    skill: "sight",
    kind: "sight",
    midis: [midi],
    answer: answerId,
    options,
    clef,
    prefer,
    explain: {
      fa: `این نت ${spelled.persian} (${spelled.letter}${spelled.acc ? (spelled.acc === 1 ? "♯" : "♭") : ""}${spelled.octave}) است و ${place.fa} حامل ${clef === "treble" ? "کلید سل" : "کلید فا"} قرار می‌گیرد${below ? " و به خط اضافه نیاز دارد" : above ? " و بالای حامل است و خط اضافه می‌خواهد" : ""}.`,
      en: `This note is ${spelled.letter}${spelled.acc ? (spelled.acc === 1 ? "#" : "b") : ""}${spelled.octave} and sits ${place.en} of the ${clef === "treble" ? "G" : "F"} clef staff${below ? ", needing a ledger line below" : above ? ", above the staff on a ledger line" : ""}.`,
    },
    difficulty,
  };
}

/** Keyboard drill: the learner must hit the exact key (octave matters). */
export function pianoQuestion(difficulty: number, system: NoteSystem, recent: string[]): Question {
  const [lo, hi] = difficulty <= 1 ? [55, 67] : difficulty === 2 ? [48, 76] : [43, 79];
  let midi = rand(lo, hi);
  let guard = 0;
  while (recent.includes(String(midi)) && guard++ < 10) midi = rand(lo, hi);
  const spelled = spell(midi);
  const answerId = String(midi);
  const near = [midi - 2, midi - 1, midi + 1, midi + 2].filter((m) => m >= 40 && m <= 88);
  const options = shuffle([midi, ...near.slice(0, 3)]).map((m) => ({
    ...optionLabel(spell(m).id, system),
    id: String(m),
  }));
  return {
    skill: "piano",
    kind: "piano",
    midis: [midi],
    answer: answerId,
    options,
    explain: {
      fa: `کلید درست ${spelled.persian} ${spelled.octave} بود — ${near.length ? "به کلیدهای همسایه دقت کنید؛ فاصلهٔ یک پرده دقیقاً یک کلید فاصله دارد." : ""}`,
      en: `The correct key was ${spelled.letter}${spelled.octave}. Watch the neighbouring keys — a semitone is exactly one key away.`,
    },
    difficulty,
  };
}

export function generate(
  kind: Kind,
  difficulty: number,
  system: NoteSystem,
  recent: string[],
  clef?: Clef | "auto",
): Question {
  switch (kind) {
    case "interval":
      return intervalQuestion(difficulty, system, recent);
    case "chord":
      return chordQuestion(difficulty, system, recent);
    case "melody":
      return melodyQuestion(difficulty, system, recent);
    case "sight":
      return sightQuestion(difficulty, system, recent, clef);
    case "piano":
      return pianoQuestion(difficulty, system, recent);
    default:
      return noteQuestion(difficulty, system, recent);
  }
}

/** Play the audio for a question (sight/piano are answered by reading/playing). */
export function playQuestion(q: Question, play: {
  note: (m: number) => void;
  chord: (ms: number[]) => void;
  seq: (ms: number[], step?: number) => void;
  pair: (a: number, b: number) => void;
}) {
  if (q.kind === "chord") play.chord(q.midis);
  else if (q.kind === "melody") play.seq(q.midis, 0.6);
  else if (q.kind === "interval") play.pair(q.midis[0], q.midis[1]);
  else play.note(q.midis[0]);
}

/* ---------- adaptive difficulty ---------- */

export function nextDifficulty(current: number, accuracy: number): number {
  if (accuracy < 0.6) return Math.max(1, current - 1);
  if (accuracy > 0.85) return Math.min(3, current + 1);
  return current;
}

/* ---------- reporting ---------- */

export type LocalAttempt = {
  clientId: string;
  serverId?: number;
  skill: Skill;
  expected: string;
  given: string;
  correct: boolean;
  responseMs: number;
  difficulty: number;
  at: string; // ISO
  demo?: boolean;
};

export type SkillStat = {
  skill: Skill;
  attempts: number;
  correct: number;
  accuracy: number;
  avgMs: number;
  lastAt: string;
};

export type Stats = {
  total: number;
  correct: number;
  accuracy: number;
  avgMs: number;
  bySkill: Record<string, SkillStat>;
  days: { date: string; count: number; correct: number }[];
  streak: number;
};

const DAY = 86400000;
const dayKey = (iso: string) => new Date(iso).toISOString().slice(0, 10);

export function aggregate(rows: LocalAttempt[]): Stats {
  const bySkill: Record<string, SkillStat> = {};
  let correct = 0;
  let ms = 0;
  const dayMap = new Map<string, { count: number; correct: number }>();

  for (const r of rows) {
    if (!bySkill[r.skill]) {
      bySkill[r.skill] = { skill: r.skill, attempts: 0, correct: 0, accuracy: 0, avgMs: 0, lastAt: r.at };
    }
    const s = bySkill[r.skill];
    s.attempts++;
    if (r.correct) {
      s.correct++;
      correct++;
    }
    s.avgMs = (s.avgMs * (s.attempts - 1) + r.responseMs) / s.attempts;
    s.lastAt = r.at > s.lastAt ? r.at : s.lastAt;
    ms += r.responseMs;

    const k = dayKey(r.at);
    const d = dayMap.get(k) ?? { count: 0, correct: 0 };
    d.count++;
    if (r.correct) d.correct++;
    dayMap.set(k, d);
  }

  for (const s of Object.values(bySkill)) s.accuracy = s.attempts ? s.correct / s.attempts : 0;

  const days = [...dayMap.entries()]
    .map(([date, v]) => ({ date, count: v.count, correct: v.correct }))
    .sort((a, b) => a.date.localeCompare(b.date));

  // consecutive days ending today or yesterday
  let streak = 0;
  const today = new Date();
  for (let i = 0; i < 400; i++) {
    const k = new Date(today.getTime() - i * DAY).toISOString().slice(0, 10);
    if (dayMap.has(k)) streak++;
    else if (i > 0) break;
    else continue;
  }

  return {
    total: rows.length,
    correct,
    accuracy: rows.length ? correct / rows.length : 0,
    avgMs: rows.length ? ms / rows.length : 0,
    bySkill,
    days,
    streak,
  };
}

export type CoachAdvice = { text: { fa: string; en: string }; skill: Skill | null };

export function coachAdvice(stats: Stats): CoachAdvice {
  const candidates = Object.values(stats.bySkill).filter((s) => s.attempts >= 3);
  if (!candidates.length) return { text: { fa: "", en: "" }, skill: null };

  const now = Date.now();
  const stale = candidates
    .filter((s) => now - new Date(s.lastAt).getTime() > 3 * DAY)
    .sort((a, b) => a.accuracy - b.accuracy)[0];
  if (stale) {
    return {
      skill: stale.skill,
      text: {
        fa: `چند روزی ${skillFa(stale.skill)} تمرین نشده و دقت به ${Math.round(stale.accuracy * 100)}٪ رسیده. با یک دور مرور کوتاه شروع کنید.`,
        en: `${skillEn(stale.skill)} has slipped to ${Math.round(stale.accuracy * 100)}% after a few days off. Start with a short review round.`,
      },
    };
  }

  const sorted = [...candidates].sort((a, b) => a.accuracy - b.accuracy);
  const worst = sorted[0];
  const best = sorted[sorted.length - 1];

  if (worst.accuracy < 0.6) {
    return {
      skill: worst.skill,
      text: {
        fa: `دقت در ${skillFa(worst.skill)} به ${Math.round(worst.accuracy * 100)}٪ رسیده (${worst.correct} درست از ${worst.attempts}). سؤال‌ها را ساده‌تر می‌کنم و محدودهٔ نت‌ها را باریک‌تر می‌کنم تا از ۶۰٪ بگذرد.`,
        en: `Accuracy in ${skillEn(worst.skill)} is ${Math.round(worst.accuracy * 100)}% (${worst.correct} of ${worst.attempts}). I will simplify the questions and narrow the range until it climbs past 60%.`,
      },
    };
  }
  if (worst.accuracy > 0.85 && worst.skill !== best.skill) {
    return {
      skill: best.skill,
      text: {
        fa: `${skillFa(best.skill)} روی ${Math.round(best.accuracy * 100)}٪ است. وقت بالا بردن دشواری و باز کردن محدودهٔ نت‌هاست.`,
        en: `${skillEn(best.skill)} sits at ${Math.round(best.accuracy * 100)}%. Time to raise the difficulty and widen the note range.`,
      },
    };
  }
  return {
    skill: worst.skill,
    text: {
      fa: `${skillFa(worst.skill)} روی ${Math.round(worst.accuracy * 100)}٪ است. همین سطح را ادامه دهید؛ ${worst.attempts} پاسخ ثبت شده و میانگین پاسخ ${Math.round(worst.avgMs / 100) / 10} ثانیه است.`,
      en: `${skillEn(worst.skill)} sits at ${Math.round(worst.accuracy * 100)}%. Hold this level — ${worst.attempts} answers logged at ${(worst.avgMs / 1000).toFixed(1)}s average.`,
    },
  };
}

export function skillFa(s: string): string {
  const map: Record<string, string> = {
    note: "تشخیص نت",
    interval: "تشخیص فاصله",
    chord: "تشخیص آکورد",
    melody: "تشخیص ملودی",
    sight: "نت‌خوانی",
    piano: "تمرین کلاویه",
    exam: "آزمون",
  };
  return map[s] ?? s;
}

export function skillEn(s: string): string {
  const map: Record<string, string> = {
    note: "Note identification",
    interval: "Interval recognition",
    chord: "Chord recognition",
    melody: "Melody",
    sight: "Sight reading",
    piano: "Keyboard drills",
    exam: "Exams",
  };
  return map[s] ?? s;
}

export const SKILL_ORDER: Skill[] = ["note", "interval", "chord", "melody", "sight", "piano"];
