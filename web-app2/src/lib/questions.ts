import type { PlayEvent } from "./audio";
import {
  CHORDS,
  INTERVALS,
  LETTER_PC,
  NameCtx,

  SCALES,
  Spelled,
  accSym,
  keySigSteps,
  keyTonic,
  midiFreq,
  midiName,
  midiToSpelled,
  pcBoth,
  pcName,
  spellChord,
  spelledName,
  spelledToMidi,
  step,
} from "./music";

export type SkillId =
  | "note" | "interval" | "chord" | "scale" | "melody" | "rhythm"
  | "treble" | "bass" | "accidentals" | "ledger" | "keysig" | "chordread";

export const EAR_SKILLS: SkillId[] = ["note", "interval", "chord", "scale", "melody", "rhythm"];
export const READ_SKILLS: SkillId[] = ["treble", "bass", "accidentals", "ledger", "keysig", "chordread"];
export const ALL_SKILLS: SkillId[] = [...EAR_SKILLS, ...READ_SKILLS];

export interface QOption {
  id: string;
  label: string;
  tokens?: string[];
}
export interface Question {
  skill: SkillId;
  itemKey: string;
  difficulty: number;
  kind: "audio" | "staff" | "rhythm";
  promptKey: string;
  play: PlayEvent[];
  staff?: { clef: "treble" | "bass"; notes: Spelled[]; keysig?: number };
  rhythmMeter?: number;
  options: QOption[];
  correctId: string;
  expectedLabel: string;
  target?: number[];
  centerMidi?: number;
  explain: string;
}
export interface GenOpts {
  recent: string[];
  weak: string[];
}

const rnd = (n: number) => Math.floor(Math.random() * n);
const choice = <T,>(a: T[]): T => a[rnd(a.length)];
const between = (a: number, b: number) => a + rnd(b - a + 1);
function shuffle<T>(a: T[]): T[] {
  const r = [...a];
  for (let i = r.length - 1; i > 0; i--) {
    const j = rnd(i + 1);
    [r[i], r[j]] = [r[j], r[i]];
  }
  return r;
}
function chooseItem<T extends { key: string }>(items: T[], o: GenOpts): T {
  const weak = items.filter((i) => o.weak.includes(i.key));
  let pool = weak.length && Math.random() < 0.3 ? weak : items;
  const avoid = o.recent.slice(-Math.min(3, items.length - 1));
  const fresh = pool.filter((i) => !avoid.includes(i.key));
  if (!fresh.length) pool = items.filter((i) => !avoid.includes(i.key));
  else pool = fresh;
  return choice(pool.length ? pool : items);
}
const L = (ctx: NameCtx, fa: string, en: string) => (ctx.lang === "fa" ? fa : en);
const NATURALS = [0, 2, 4, 5, 7, 9, 11];
const ALL12 = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11];

function ptNote(m: number, t: number, d: number, v: number): PlayEvent {
  return { midis: [m], t, d, v };
}

// ---------------- Ear: note ----------------
function genNote(level: number, ctx: NameCtx, o: GenOpts): Question {
  const cfgs = [
    { pcs: [0, 2, 4, 5, 7], lo: 60, hi: 67 },
    { pcs: NATURALS, lo: 60, hi: 71 },
    { pcs: NATURALS, lo: 48, hi: 84 },
    { pcs: ALL12, lo: 60, hi: 71 },
    { pcs: ALL12, lo: 48, hi: 84 },
  ];
  const c = cfgs[level - 1];
  const item = chooseItem(c.pcs.map((pc) => ({ key: `note:${pc}`, pc })), o);
  const cands: number[] = [];
  for (let m = c.lo; m <= c.hi; m++) if (m % 12 === item.pc) cands.push(m);
  const midi = choice(cands);
  const vel = 0.55 + Math.random() * 0.4;
  const hz = midiFreq(midi).toFixed(1);
  const reg = midi < 55 ? L(ctx, "بم", "low") : midi < 72 ? L(ctx, "میانی", "middle") : L(ctx, "زیر", "high");
  return {
    skill: "note", itemKey: item.key, difficulty: level, kind: "audio", promptKey: "q.note",
    play: [ptNote(midi, 0, 1.8, vel)],
    options: c.pcs.map((pc) => ({ id: String(pc), label: pcBoth(pc, ctx) })),
    correctId: String(item.pc),
    expectedLabel: pcBoth(item.pc, ctx),
    explain: L(
      ctx,
      `نت پخش‌شده «${midiName(midi, ctx)}» بود (فرکانس ≈ ${hz} هرتز، ثبت ${reg}). هر چه نت روی پیانو به سمت راست برود زیرتر می‌شود؛ دو (C) همیشه سمت چپ دو سیاه‌کلید گروه‌دوتایی است.`,
      `The note was “${midiName(midi, ctx)}” (≈ ${hz} Hz, ${reg} register). Notes get higher toward the right of the piano; C always sits just left of the group of two black keys.`,
    ),
  };
}

// ---------------- Ear: interval ----------------
function genInterval(level: number, ctx: NameCtx, o: GenOpts): Question {
  const pools = [
    ["M2", "M3", "P5", "P8"],
    ["M2", "m3", "M3", "P4", "P5", "M6", "P8"],
    ["m2", "M2", "m3", "M3", "P4", "P5", "m6", "M6", "m7", "M7", "P8"],
    INTERVALS.map((i) => i.id),
    INTERVALS.map((i) => i.id),
  ];
  const pool = pools[level - 1];
  const item = chooseItem(pool.map((id) => ({ key: `interval:${id}`, id })), o);
  const def = INTERVALS.find((i) => i.id === item.id)!;
  const mode = level >= 5 ? choice(["asc", "desc", "harm"]) : level === 4 ? choice(["asc", "desc"]) : "asc";
  const lo = between(48, 71 - (def.semis > 7 ? 5 : 0));
  const a = mode === "desc" ? lo + def.semis : lo;
  const b = mode === "desc" ? lo : lo + def.semis;
  const vel = 0.6 + Math.random() * 0.3;
  const play: PlayEvent[] =
    mode === "harm" ? [{ midis: [a, b], t: 0, d: 2.2, v: vel }] : [ptNote(a, 0, 1.1, vel), ptNote(b, 1.0, 1.6, vel)];
  const name = ctx.lang === "fa" ? def.fa : def.en;
  const how = mode === "harm" ? L(ctx, "هم‌زمان", "harmonic") : mode === "desc" ? L(ctx, "پایین‌رو", "descending") : L(ctx, "بالارو", "ascending");
  return {
    skill: "interval", itemKey: item.key, difficulty: level, kind: "audio", promptKey: "q.interval",
    play,
    options: pool.map((id) => {
      const d = INTERVALS.find((i) => i.id === id)!;
      return { id, label: ctx.lang === "fa" ? d.fa : d.en };
    }),
    correctId: def.id,
    expectedLabel: name,
    explain: L(
      ctx,
      `فاصله‌ی ${how} «${name}» بود: ${def.semis} نیم‌پرده. برای یادآوری: ${def.song.fa}.`,
      `It was a ${how} ${name}: ${def.semis} semitones. Memory aid: ${def.song.en}.`,
    ),
  };
}

// ---------------- Ear: chord ----------------
function genChord(level: number, ctx: NameCtx, o: GenOpts): Question {
  const pools = [["maj", "min"], ["maj", "min", "dim", "aug"], ["maj", "min", "dim", "aug", "dom7"], CHORDS.map((c) => c.id), CHORDS.map((c) => c.id)];
  const pool = pools[level - 1];
  const item = chooseItem(pool.map((id) => ({ key: `chord:${id}`, id })), o);
  const def = CHORDS.find((c) => c.id === item.id)!;
  const root = between(48, 60);
  let tones = def.tones.map((t) => root + t);
  if (level >= 5) {
    const inv = rnd(def.tones.length);
    for (let i = 0; i < inv; i++) tones = [...tones.slice(1), tones[0] + 12];
  }
  const vel = 0.6 + Math.random() * 0.3;
  const play: PlayEvent[] = [];
  let t = 0;
  if (level <= 2) {
    tones.forEach((m, i) => play.push(ptNote(m, i * 0.4, 0.6, vel)));
    t = tones.length * 0.4 + 0.5;
  }
  play.push({ midis: tones, t, d: 2.2, v: vel });
  const name = ctx.lang === "fa" ? def.fa : def.en;
  const names = def.tones.map((x) => pcName((root + x) % 12, ctx, [1, 3, 6, 8, 10].includes(root % 12) && false)).join(" – ");
  return {
    skill: "chord", itemKey: item.key, difficulty: level, kind: "audio", promptKey: "q.chord",
    play,
    options: pool.map((id) => {
      const d = CHORDS.find((c) => c.id === id)!;
      return { id, label: ctx.lang === "fa" ? d.fa : d.en };
    }),
    correctId: def.id,
    expectedLabel: name,
    explain: L(ctx, `آکورد «${name}» بود (${names}). ${def.tip.fa}`, `It was a ${name} chord (${names}). ${def.tip.en}`),
  };
}

// ---------------- Ear: scale ----------------
function genScale(level: number, ctx: NameCtx, o: GenOpts): Question {
  const pools = [
    ["major", "minor"],
    ["major", "minor", "harmonic", "pentatonic"],
    ["major", "minor", "harmonic", "melodic", "dorian", "mixolydian", "pentatonic"],
    ["major", "minor", "harmonic", "melodic", "dorian", "mixolydian", "pentatonic", "blues"],
    SCALES.map((s) => s.id),
  ];
  const pool = pools[level - 1];
  const item = chooseItem(pool.map((id) => ({ key: `scale:${id}`, id })), o);
  const def = SCALES.find((s) => s.id === item.id)!;
  const root = between(48, 60);
  const vel = 0.65;
  const play = def.notes.map((n, i) => ptNote(root + n, i * 0.45, 0.6, vel));
  const name = ctx.lang === "fa" ? def.fa : def.en;
  return {
    skill: "scale", itemKey: item.key, difficulty: level, kind: "audio", promptKey: "q.scale",
    play,
    options: pool.map((id) => {
      const d = SCALES.find((s) => s.id === id)!;
      return { id, label: ctx.lang === "fa" ? d.fa : d.en };
    }),
    correctId: def.id,
    expectedLabel: name,
    explain: L(ctx, `گام «${name}» بود. ${def.tip.fa}`, `It was the ${name} scale. ${def.tip.en}`),
  };
}

// ---------------- Ear: melody ----------------
const MAJ = [0, 2, 4, 5, 7, 9, 11];
function degMidi(tonic: number, deg: number) {
  return tonic + MAJ[((deg % 7) + 7) % 7] + 12 * Math.floor(deg / 7);
}
function genMelody(level: number, ctx: NameCtx, o: GenOpts): Question {
  const len = [3, 4, 4, 5, 6][level - 1];
  const maxDeg = level === 1 ? 4 : 7;
  const tonics = level >= 3 ? [60, 67, 65] : [60];
  const tonic = choice(tonics);
  const flat = tonic === 65;
  const mk = (): number[] => {
    const m: number[] = [rnd(maxDeg + 1)];
    for (let i = 1; i < len; i++) {
      const leap = level >= 3 ? 4 : 2;
      let n = m[i - 1] + between(-leap, leap);
      n = Math.max(0, Math.min(maxDeg, n));
      m.push(n);
    }
    return m;
  };
  let mel = mk();
  let tries = 0;
  while ((new Set(mel).size < 2 || o.recent.includes("melody:" + mel.join(""))) && tries++ < 20) mel = mk();
  const key = "melody:" + mel.join("");
  const dist: number[][] = [];
  tries = 0;
  while (dist.length < 3 && tries++ < 60) {
    const c = [...mel];
    const edits = between(1, level >= 4 ? 2 : 1);
    for (let e = 0; e < edits; e++) {
      const i = rnd(len);
      c[i] = Math.max(0, Math.min(maxDeg, c[i] + choice([-2, -1, 1, 2])));
    }
    const s = c.join("");
    if (s !== mel.join("") && !dist.some((d) => d.join("") === s)) dist.push(c);
  }
  const label = (m: number[]) => m.map((d) => pcName(degMidi(tonic, d) % 12, ctx, flat)).join(" – ");
  const all = shuffle([mel, ...dist]);
  const play = mel.map((d, i) => ptNote(degMidi(tonic, d), i * 0.6, 0.75, 0.7));
  return {
    skill: "melody", itemKey: key, difficulty: level, kind: "audio", promptKey: "q.melody",
    play,
    options: all.map((m) => ({ id: m.join(","), label: label(m) })),
    correctId: mel.join(","),
    expectedLabel: label(mel),
    explain: L(
      ctx,
      `ملودی درست: ${label(mel)}. نکته: هر نت را با صدای خودتان زمزمه کنید و جهت حرکت (بالا/پایین) را دنبال کنید.`,
      `Correct melody: ${label(mel)}. Tip: hum each note and follow the contour (up/down).`,
    ),
  };
}

// ---------------- Ear: rhythm ----------------
const CELLS: Record<number, string[][]> = {
  1: [["q"], ["h"], ["qr"]],
  2: [["q"], ["h"], ["qr"], ["e", "e"], ["e", "e"]],
  3: [["q"], ["h"], ["qr"], ["e", "e"], ["dq", "e"], ["e", "e", "e", "e"]],
  4: [["q"], ["h"], ["qr"], ["e", "e"], ["dq", "e"], ["e", "e", "e", "e"], ["e", "q", "e"]],
  5: [["q"], ["qr"], ["e", "e"], ["dq", "e"], ["e", "e", "e", "e"], ["e", "q", "e"], ["er", "e", "e", "e"], ["h"]],
};
const DUR: Record<string, number> = { q: 1, e: 0.5, h: 2, dq: 1.5, qr: 1, er: 0.5 };
function makeRhythm(level: number, meter: number): string[] {
  const cells = CELLS[level];
  for (let k = 0; k < 50; k++) {
    const out: string[] = [];
    let rem = meter;
    while (rem > 0) {
      const fit = cells.filter((c) => c.reduce((s, t) => s + DUR[t], 0) <= rem + 1e-9);
      const c = choice(fit);
      out.push(...c);
      rem -= c.reduce((s, t) => s + DUR[t], 0);
    }
    if (out.some((t) => !t.endsWith("r")) && out.filter((t) => t.endsWith("r")).length <= 1 && out.length >= 2) return out;
  }
  return ["q", "q", "h"].slice(0, meter === 3 ? 3 : 3);
}
const TOK_NAME = {
  q: { fa: "سیاه", en: "quarter" }, e: { fa: "چنگ", en: "eighth" }, h: { fa: "سفید", en: "half" },
  dq: { fa: "سیاه نقطه‌دار", en: "dotted quarter" }, qr: { fa: "سکوت سیاه", en: "quarter rest" }, er: { fa: "سکوت چنگ", en: "eighth rest" },
} as Record<string, { fa: string; en: string }>;
function genRhythm(level: number, ctx: NameCtx, o: GenOpts): Question {
  const meter = level >= 3 && Math.random() < 0.4 ? 3 : 4;
  let pat = makeRhythm(level, meter);
  let tries = 0;
  while (o.recent.includes("rhythm:" + pat.join("")) && tries++ < 15) pat = makeRhythm(level, meter);
  const sig = (p: string[]) => p.join(" ");
  const opts: string[][] = [pat];
  tries = 0;
  while (opts.length < 4 && tries++ < 80) {
    const p = makeRhythm(level, meter);
    if (!opts.some((x) => sig(x) === sig(p))) opts.push(p);
  }
  const beat = 0.6;
  const play: PlayEvent[] = [];
  let t = 0;
  for (const tk of pat) {
    if (!tk.endsWith("r")) play.push({ midis: [0], t: t * beat, d: DUR[tk] * beat, v: t % meter === 0 ? 1 : 0.7, kind: "click" });
    t += DUR[tk];
  }
  const desc = pat.map((tk) => (ctx.lang === "fa" ? TOK_NAME[tk].fa : TOK_NAME[tk].en)).join(L(ctx, "، ", ", "));
  return {
    skill: "rhythm", itemKey: "rhythm:" + pat.join(""), difficulty: level, kind: "rhythm", promptKey: meter === 3 ? "q.rhythm3" : "q.rhythm4",
    play, rhythmMeter: meter,
    options: shuffle(opts).map((p) => ({ id: sig(p), label: sig(p), tokens: p })),
    correctId: sig(pat),
    expectedLabel: sig(pat),
    explain: L(ctx, `الگوی درست: ${desc}. شمارش ضرب‌ها را با پا بگیرید و ببینید ضربه‌ها کجا می‌افتند.`, `Correct pattern: ${desc}. Tap the beat with your foot and notice where the onsets land.`),
  };
}

// ---------------- Reading ----------------
const STAFF_BOTTOM = { treble: 30, bass: 18 };
export function ledgerCount(clef: "treble" | "bass", st: number) {
  const b = STAFF_BOTTOM[clef];
  if (st < b - 1) return Math.floor((b - st) / 2);
  if (st > b + 9) return Math.floor((st - (b + 8)) / 2);
  return 0;
}
function positionDesc(clef: "treble" | "bass", st: number, ctx: NameCtx) {
  const b = STAFF_BOTTOM[clef];
  const off = st - b;
  if (off >= 0 && off <= 8) {
    const n = Math.floor(off / 2) + 1;
    return off % 2 === 0
      ? L(ctx, `روی خط ${n}م حامل (از پایین)`, `on line ${n} (from the bottom)`)
      : L(ctx, `در فاصله‌ی ${n}م حامل (از پایین)`, `in space ${n} (from the bottom)`);
  }
  const lc = ledgerCount(clef, st);
  const side = off < 0 ? L(ctx, "زیر", "below") : L(ctx, "بالای", "above");
  return lc > 0
    ? L(ctx, `${side} حامل با ${lc} خط اضافه`, `${side} the staff with ${lc} ledger line(s)`)
    : L(ctx, `${side} حامل، چسبیده به آن`, `${side} the staff, just touching it`);
}
function mnemonic(clef: "treble" | "bass", ctx: NameCtx) {
  return clef === "treble"
    ? L(ctx, "خطوط کلید سل از پایین: می، سل، سی، ر، فا (E G B D F)؛ فاصله‌ها: فا، لا، دو، می (FACE).", "Treble lines: E G B D F (Every Good Boy Does Fine); spaces: F A C E.")
    : L(ctx, "خطوط کلید فا از پایین: سل، سی، ر، فا، لا (G B D F A)؛ فاصله‌ها: لا، دو، می، سل (A C E G).", "Bass lines: G B D F A (Good Boys Do Fine Always); spaces: A C E G.");
}
function centerFor(m: number) {
  return Math.max(24, Math.min(96, Math.floor(m / 12) * 12));
}
function clefName(c: "treble" | "bass", ctx: NameCtx) {
  return c === "treble" ? L(ctx, "کلید سل", "treble clef") : L(ctx, "کلید فا", "bass clef");
}
function readQuestion(
  skill: SkillId, clef: "treble" | "bass", n: Spelled, level: number, ctx: NameCtx, key: string, optPcs: number[],
): Question {
  const midi = spelledToMidi(n);
  const pc = ((midi % 12) + 12) % 12;
  const nm = `${spelledName(n, ctx)}${n.o}`;
  const extra = n.a !== 0
    ? L(ctx, n.a > 0 ? " دیز (♯) نت را یک نیم‌پرده بالا می‌برد." : " بمل (♭) نت را یک نیم‌پرده پایین می‌آورد.", n.a > 0 ? " A sharp (♯) raises the note a semitone." : " A flat (♭) lowers the note a semitone.")
    : "";
  return {
    skill, itemKey: key, difficulty: level, kind: "staff", promptKey: "q.read",
    play: [ptNote(midi, 0, 1.6, 0.75)],
    staff: { clef, notes: [n] },
    options: optPcs.map((p) => ({ id: String(p), label: pcBoth(p, ctx) })),
    correctId: String(pc),
    expectedLabel: nm,
    target: [midi],
    centerMidi: centerFor(midi),
    explain: L(
      ctx,
      `این نت «${nm}» است؛ ${positionDesc(clef, step(n), ctx)} (${clefName(clef, ctx)}).${extra} ${mnemonic(clef, ctx)}`,
      `This is ${nm}, ${positionDesc(clef, step(n), ctx)} (${clefName(clef, ctx)}).${extra} ${mnemonic(clef, ctx)}`,
    ),
  };
}
function genClefNatural(clef: "treble" | "bass", level: number, ctx: NameCtx, o: GenOpts): Question {
  const ranges = clef === "treble"
    ? [[64, 71], [60, 72], [60, 76], [57, 81], [55, 84]]
    : [[43, 50], [43, 55], [36, 60], [33, 64], [28, 67]];
  const [lo, hi] = ranges[level - 1];
  const items: { key: string; m: number }[] = [];
  for (let m = lo; m <= hi; m++) {
    if (NATURALS.includes(m % 12)) {
      const s = midiToSpelled(m);
      items.push({ key: `${clef}:${spelledName(s, { lang: "en", naming: "letters" })}${s.o}`, m });
    }
  }
  const it = chooseItem(items, o);
  return readQuestion(clef, clef, midiToSpelled(it.m), level, ctx, it.key, NATURALS);
}
function genAccidentals(level: number, ctx: NameCtx, o: GenOpts): Question {
  const clef: "treble" | "bass" = level >= 3 ? choice(["treble", "bass"] as const) : "treble";
  const range = clef === "treble" ? (level <= 1 ? [60, 72] : level <= 4 ? [60, 81] : [55, 84]) : (level <= 4 ? [36, 60] : [31, 64]);
  const sharps = [0, 1, 3, 4, 5];
  const flats = [1, 2, 4, 5, 6];
  const items: { key: string; s: Spelled }[] = [];
  for (let o2 = 1; o2 <= 6; o2++) {
    for (const l of level === 1 ? sharps : sharps) {
      const s: Spelled = { l, a: 1, o: o2 };
      const m = spelledToMidi(s);
      if (m >= range[0] && m <= range[1]) items.push({ key: `acc:${l}s${o2}`, s });
    }
    if (level >= 2)
      for (const l of flats) {
        const s: Spelled = { l, a: -1, o: o2 };
        const m = spelledToMidi(s);
        if (m >= range[0] && m <= range[1]) items.push({ key: `acc:${l}f${o2}`, s });
      }
  }
  const it = chooseItem(items, o);
  const q = readQuestion("accidentals", clef, it.s, level, ctx, it.key, ALL12);
  return q;
}
function genLedger(level: number, ctx: NameCtx, o: GenOpts): Question {
  const clef: "treble" | "bass" = choice(["treble", "bass"] as const);
  const maxL = [1, 2, 3, 4, 4][level - 1];
  const items: { key: string; m: number }[] = [];
  for (let m = 24; m <= 96; m++) {
    if (!NATURALS.includes(m % 12)) continue;
    const s = midiToSpelled(m);
    const lc = ledgerCount(clef, step(s));
    if (lc >= 1 && lc <= maxL) items.push({ key: `ledger:${clef}:${m}`, m });
  }
  const it = chooseItem(items, o);
  const q = readQuestion("ledger", clef, midiToSpelled(it.m), level, ctx, it.key, NATURALS);
  return q;
}
function genKeysig(level: number, ctx: NameCtx, o: GenOpts): Question {
  const maxF = [2, 4, 7, 4, 7][level - 1];
  const minor = level >= 4;
  const pool: { key: string; f: number }[] = [];
  for (let f = -maxF; f <= maxF; f++) pool.push({ key: `keysig:${minor ? "m" : "M"}${f}`, f });
  const it = chooseItem(pool, o);
  const clef: "treble" | "bass" = level >= 3 ? choice(["treble", "bass"] as const) : "treble";
  const lab = (f: number) => {
    const t = keyTonic(f, minor);
    return `${spelledName(t, ctx)} ${minor ? L(ctx, "مینور", "minor") : L(ctx, "ماژور", "major")}`;
  };
  const others = shuffle(pool.filter((p) => p.f !== it.f)).slice(0, 5);
  const opts = shuffle([it, ...others]);
  const n = Math.abs(it.f);
  const kind = it.f > 0 ? L(ctx, "دیز", "sharp") : L(ctx, "بمل", "flat");
  const count = n === 0 ? L(ctx, "بدون علامت", "no accidentals") : L(ctx, `${n} ${kind}`, `${n} ${kind}${n > 1 ? "s" : ""}`);
  return {
    skill: "keysig", itemKey: it.key, difficulty: level, kind: "staff",
    promptKey: minor ? "q.keysig.minor" : "q.keysig.major",
    play: [],
    staff: { clef, notes: [], keysig: it.f },
    options: opts.map((p) => ({ id: String(p.f), label: lab(p.f) })),
    correctId: String(it.f),
    expectedLabel: lab(it.f),
    explain: L(
      ctx,
      `سرکلید با ${count} نشان‌دهنده‌ی «${lab(it.f)}» است. ترفند دیزها: آخرین دیز نیم‌پرده زیر تونیک ماژور است؛ برای بمل‌ها: ماقبل‌آخرین بمل نام گام ماژور است.`,
      `This key signature (${count}) is ${lab(it.f)}. Trick: for sharps, the last sharp is a half step below the major tonic; for flats, the second-to-last flat names the major key.`,
    ),
  };
}
function genChordRead(level: number, ctx: NameCtx, o: GenOpts): Question {
  type R = { l: number; a: number };
  const white: R[] = [0, 1, 2, 3, 4, 5, 6].map((l) => ({ l, a: 0 }));
  const accRoots: R[] = [{ l: 3, a: 1 }, { l: 6, a: -1 }, { l: 2, a: -1 }, { l: 5, a: -1 }];
  const combos: { root: R; chord: string }[] = [];
  const add = (r: R, c: string) => combos.push({ root: r, chord: c });
  if (level === 1) {
    [0, 3, 4].forEach((l) => add({ l, a: 0 }, "maj"));
    [5, 1, 2].forEach((l) => add({ l, a: 0 }, "min"));
  } else {
    white.forEach((r) => { add(r, "maj"); add(r, "min"); });
    if (level >= 3) {
      accRoots.forEach((r) => { add(r, "maj"); add(r, "min"); });
      white.forEach((r) => { add(r, "dim"); if (r.l !== 6) add(r, "aug"); });
    }
    if (level >= 4) white.forEach((r) => { add(r, "dom7"); add(r, "maj7"); add(r, "min7"); });
  }
  const items = combos.map((c) => ({ key: `chordread:${c.root.l}${c.root.a}${c.chord}`, ...c }));
  const it = chooseItem(items, o);
  const def = CHORDS.find((c) => c.id === it.chord)!;
  const clef: "treble" | "bass" = level >= 2 ? choice(["treble", "bass"] as const) : "treble";
  const base = clef === "treble" ? 4 : 3;
  let notes = spellChord(it.root.l, it.root.a, base, def);
  if (notes.some((n) => Math.abs(n.a) > 1)) notes = spellChord(0, 0, base, CHORDS[0]);
  const lab = (r: R, c: string) => {
    const d = CHORDS.find((x) => x.id === c)!;
    return `${spelledName(r, ctx)} ${ctx.lang === "fa" ? d.fa : d.en}`;
  };
  const idOf = (r: R, c: string) => `${(LETTER_PC[r.l] + r.a + 12) % 12}-${c}`;
  const correctId = idOf(it.root, it.chord);
  const opts = [it, ...shuffle(items.filter((x) => idOf(x.root, x.chord) !== correctId)).slice(0, 5)];
  const unique = opts.filter((x, i) => opts.findIndex((y) => idOf(y.root, y.chord) === idOf(x.root, x.chord)) === i);
  const midis = notes.map(spelledToMidi);
  const nm = notes.map((n) => spelledName(n, ctx)).join(" – ");
  return {
    skill: "chordread", itemKey: it.key, difficulty: level, kind: "staff", promptKey: "q.chordread",
    play: [{ midis, t: 0, d: 2.2, v: 0.7 }],
    staff: { clef, notes },
    options: shuffle(unique).map((x) => ({ id: idOf(x.root, x.chord), label: lab(x.root, x.chord) })),
    correctId,
    expectedLabel: lab(it.root, it.chord),
    target: midis,
    centerMidi: centerFor(midis[0] + 6),
    explain: L(
      ctx,
      `آکورد «${lab(it.root, it.chord)}» است (${nm}). آکوردها روی حامل به صورت نت‌های روی‌هم (خط‌به‌خط یا فاصله‌به‌فاصله) نوشته می‌شوند. ${def.tip.fa}`,
      `This is ${lab(it.root, it.chord)} (${nm}). Chords are written as stacked notes (line-line or space-space). ${def.tip.en}`,
    ),
  };
}

export function generateQuestion(skill: SkillId, level: number, ctx: NameCtx, o: GenOpts): Question {
  const lv = Math.max(1, Math.min(5, level));
  switch (skill) {
    case "note": return genNote(lv, ctx, o);
    case "interval": return genInterval(lv, ctx, o);
    case "chord": return genChord(lv, ctx, o);
    case "scale": return genScale(lv, ctx, o);
    case "melody": return genMelody(lv, ctx, o);
    case "rhythm": return genRhythm(lv, ctx, o);
    case "treble": return genClefNatural("treble", lv, ctx, o);
    case "bass": return genClefNatural("bass", lv, ctx, o);
    case "accidentals": return genAccidentals(lv, ctx, o);
    case "ledger": return genLedger(lv, ctx, o);
    case "keysig": return genKeysig(lv, ctx, o);
    case "chordread": return genChordRead(lv, ctx, o);
  }
}
export { keySigSteps, accSym };
