/* Music theory core: naming, staff geometry, intervals, chords. */

export type NoteSystem = "fa" | "en";
export type Clef = "treble" | "bass";

export const LETTERS = ["C", "D", "E", "F", "G", "A", "B"];
export const PERSIAN_LETTERS = ["دو", "ر", "می", "فا", "سل", "لا", "سی"];

export const LETTER_SEMITONE: Record<string, number> = {
  C: 0,
  D: 2,
  E: 4,
  F: 5,
  G: 7,
  A: 9,
  B: 11,
};

const SHARP_SPELLING: Record<number, { letter: string; acc: number }> = {
  0: { letter: "C", acc: 0 },
  1: { letter: "C", acc: 1 },
  2: { letter: "D", acc: 0 },
  3: { letter: "D", acc: 1 },
  4: { letter: "E", acc: 0 },
  5: { letter: "F", acc: 0 },
  6: { letter: "F", acc: 1 },
  7: { letter: "G", acc: 0 },
  8: { letter: "G", acc: 1 },
  9: { letter: "A", acc: 0 },
  10: { letter: "A", acc: 1 },
  11: { letter: "B", acc: 0 },
};

const FLAT_SPELLING: Record<number, { letter: string; acc: number }> = {
  0: { letter: "C", acc: 0 },
  1: { letter: "D", acc: -1 },
  2: { letter: "D", acc: 0 },
  3: { letter: "E", acc: -1 },
  4: { letter: "E", acc: 0 },
  5: { letter: "F", acc: 0 },
  6: { letter: "G", acc: -1 },
  7: { letter: "G", acc: 0 },
  8: { letter: "A", acc: -1 },
  9: { letter: "A", acc: 0 },
  10: { letter: "B", acc: -1 },
  11: { letter: "B", acc: 0 },
};

export const ACC_SIGN = ["♭", "", "♯"];
export const ACC_NAME = { fa: ["بمل", "بکار", "دیز"], en: ["flat", "natural", "sharp"] };

export function midiToFreq(midi: number): number {
  return 440 * Math.pow(2, (midi - 69) / 12);
}

export function octaveOf(midi: number): number {
  return Math.floor(midi / 12) - 1;
}

export type Spelled = {
  midi: number;
  letter: string;
  acc: number;
  octave: number;
  persian: string;
  id: string;
};

export function spell(midi: number, prefer: "sharp" | "flat" = "sharp"): Spelled {
  const pc = ((midi % 12) + 12) % 12;
  const table = prefer === "flat" ? FLAT_SPELLING : SHARP_SPELLING;
  const s = table[pc];
  // the written octave follows the letter as written, not the sounding pitch class
  const octave = Math.floor((midi - s.acc) / 12) - 1;
  const persian = PERSIAN_LETTERS[LETTERS.indexOf(s.letter)];
  return {
    midi,
    letter: s.letter,
    acc: s.acc,
    octave,
    persian,
    id: `${s.letter}${s.acc === 1 ? "#" : s.acc === -1 ? "b" : ""}`,
  };
}

/** Main name shown to the learner (letter or Persian syllable). */
export function nameOf(midi: number, system: NoteSystem, prefer: "sharp" | "flat" = "sharp"): string {
  const s = spell(midi, prefer);
  return system === "fa" ? s.persian : s.letter;
}

/** Full identifier, e.g. "C♯4" / "دو♯۴". */
export function fullName(midi: number, system: NoteSystem, prefer: "sharp" | "flat" = "sharp"): string {
  const s = spell(midi, prefer);
  const acc = s.acc ? ACC_SIGN[s.acc + 1] : "";
  const oct = system === "fa" ? faDigits(s.octave) : String(s.octave);
  return `${system === "fa" ? s.persian : s.letter}${acc}${oct}`;
}

export function faDigits(value: string | number): string {
  const map = ["۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"];
  return String(value).replace(/[0-9]/g, (d) => map[Number(d)]);
}

/* ---------- staff geometry ---------- */

function diatonicIndex(midi: number, prefer: "sharp" | "flat"): number {
  const s = spell(midi, prefer);
  return LETTERS.indexOf(s.letter) + 7 * s.octave;
}

/** Half-steps above the bottom staff line. 0 = bottom line, 8 = top line. */
export function staffPosition(midi: number, clef: Clef, prefer: "sharp" | "flat" = "sharp"): number {
  const d = diatonicIndex(midi, prefer);
  if (clef === "treble") return d - (LETTERS.indexOf("E") + 7 * 4); // E4 bottom line
  return d - (LETTERS.indexOf("G") + 7 * 2); // G2 bottom line
}

export const CLEF_RANGE: Record<Clef, { low: number; high: number }> = {
  treble: { low: 55, high: 79 }, // G3 – B5
  bass: { low: 36, high: 60 }, // C2 – C4
};

export function defaultClef(midi: number): Clef {
  return midi >= 60 ? "treble" : "bass";
}

/* ---------- intervals ---------- */

export type Interval = {
  id: string;
  semi: number;
  fa: string;
  en: string;
  short: string;
  character: { fa: string; en: string };
};

export const INTERVALS: Interval[] = [
  { id: "m2", semi: 1, fa: "دوم کوچک", en: "Minor 2nd", short: "m2",
    character: { fa: "۱ نیم‌پرده — کشش تیز و حل‌شونده، مثل نیم‌پردهٔ بین سی و دو.", en: "1 semitone — tense and resolving, like B to C." } },
  { id: "M2", semi: 2, fa: "دوم بزرگ", en: "Major 2nd", short: "M2",
    character: { fa: "۲ نیم‌پرده — فاصلهٔ گامی، پایهٔ ملودی‌های ساده.", en: "2 semitones — a stepwise distance, the basis of simple melodies." } },
  { id: "m3", semi: 3, fa: "سوم کوچک", en: "Minor 3rd", short: "m3",
    character: { fa: "۳ نیم‌پرده — حس غمگین و آرام، رنگ اصلی آکورد مینور.", en: "3 semitones — darker and melancholic: the minor colour." } },
  { id: "M3", semi: 4, fa: "سوم بزرگ", en: "Major 3rd", short: "M3",
    character: { fa: "۴ نیم‌پرده — روشن و پایدار، هستهٔ آکورد ماژور.", en: "4 semitones — bright and stable: the core of a major chord." } },
  { id: "P4", semi: 5, fa: "چهارم درست", en: "Perfect 4th", short: "P4",
    character: { fa: "۵ نیم‌پرده — باز و محکم، صدای «پرسشی» دارد.", en: "5 semitones — open and firm, with a questioning sound." } },
  { id: "TT", semi: 6, fa: "چهارم افزوده", en: "Tritone", short: "TT",
    character: { fa: "۶ نیم‌پرده — ناپایدارترین فاصله، دو نت هم‌نام ندارد.", en: "6 semitones — the most unstable interval, historically avoided." } },
  { id: "P5", semi: 7, fa: "پنجم درست", en: "Perfect 5th", short: "P5",
    character: { fa: "۷ نیم‌پرده — باز، پایدار و قدرتمند؛ پایهٔ هارمونی.", en: "7 semitones — open, stable and strong: the frame of harmony." } },
  { id: "m6", semi: 8, fa: "ششم کوچک", en: "Minor 6th", short: "m6",
    character: { fa: "۸ نیم‌پرده — نرم و کمی غمگین، در گذرهای ملودیک پرکاربرد.", en: "8 semitones — soft and slightly sad, common in melodic leaps." } },
  { id: "M6", semi: 9, fa: "ششم بزرگ", en: "Major 6th", short: "M6",
    character: { fa: "۹ نیم‌پرده — گرم و شاد، شبیه سوم بزرگِ باز.", en: "9 semitones — warm and cheerful, like a wide major third." } },
  { id: "m7", semi: 10, fa: "هفتم کوچک", en: "Minor 7th", short: "m7",
    character: { fa: "۱۰ نیم‌پرده — کشش قوی برای حل شدن به سمت یکم.", en: "10 semitones — strong pull toward resolution, core of dominant 7ths." } },
  { id: "M7", semi: 11, fa: "هفتم بزرگ", en: "Major 7th", short: "M7",
    character: { fa: "۱۱ نیم‌پرده — درخشش روشن و مدرن، لحن جاز.", en: "11 semitones — bright and modern, a jazz colour." } },
  { id: "P8", semi: 12, fa: "اکتاو", en: "Octave", short: "P8",
    character: { fa: "۱۲ نیم‌پرده — همان نت در دو اکتاو بالاتر، کاملاً پایدار.", en: "12 semitones — the same note an octave higher, perfectly stable." } },
];

export const INTERVAL_BY_ID: Record<string, Interval> = Object.fromEntries(
  INTERVALS.map((i) => [i.id, i]),
);

/* ---------- chords ---------- */

export type ChordQuality = {
  id: string;
  fa: string;
  en: string;
  semis: number[];
  formula: { fa: string; en: string };
  character: { fa: string; en: string };
};

export const CHORDS: ChordQuality[] = [
  { id: "maj", fa: "ماژور", en: "Major", semis: [0, 4, 7],
    formula: { fa: "سوم بزرگ + سوم کوچک", en: "M3 + m3" },
    character: { fa: "روشن، پایدار و شاد؛ پایهٔ هارمونی کلاسیک.", en: "Bright, stable and happy — the classical foundation." } },
  { id: "min", fa: "مینور", en: "Minor", semis: [0, 3, 7],
    formula: { fa: "سوم کوچک + سوم بزرگ", en: "m3 + M3" },
    character: { fa: "غمگین و آرام؛ سوم کوچک در پایهٔ آکورد.", en: "Sad and calm — the minor third sits at the bottom." } },
  { id: "dim", fa: "کاسته", en: "Diminished", semis: [0, 3, 6],
    formula: { fa: "سوم کوچک + سوم کوچک", en: "m3 + m3" },
    character: { fa: "منقبض و ناپایدار؛ اضطراب زیادی دارد.", en: "Compressed and unstable, full of tension." } },
  { id: "aug", fa: "افزوده", en: "Augmented", semis: [0, 4, 8],
    formula: { fa: "سوم بزرگ + سوم بزرگ", en: "M3 + M3" },
    character: { fa: "باز و معلق؛ انگار هنوز به جایی نرسیده.", en: "Wide and floating, as if it has not landed anywhere." } },
  { id: "dom7", fa: "هفتم غالب", en: "Dominant 7th", semis: [0, 4, 7, 10],
    formula: { fa: "ماژور + سوم کوچک", en: "Major triad + m3" },
    character: { fa: "به شدت می‌خواهد به یکم حل شود؛ قلب موسیقی تنال.", en: "Strongly wants to resolve to the tonic." } },
  { id: "maj7", fa: "هفتم ماژور", en: "Major 7th", semis: [0, 4, 7, 11],
    formula: { fa: "ماژور + سوم بزرگ", en: "Major triad + M3" },
    character: { fa: "روشن و ملایم، لحن رؤیایی و جاز.", en: "Soft and luminous, a dreamy jazz colour." } },
  { id: "min7", fa: "هفتم مینور", en: "Minor 7th", semis: [0, 3, 7, 10],
    formula: { fa: "مینور + سوم کوچک", en: "Minor triad + m3" },
    character: { fa: "نرم و دلنشین، در پاپ و جاز بسیار کاربرد دارد.", en: "Mellow and smooth, common in pop and jazz." } },
];

export const CHORD_BY_ID: Record<string, ChordQuality> = Object.fromEntries(
  CHORDS.map((c) => [c.id, c]),
);

/* ---------- scales (melody context) ---------- */

export const MAJOR_SCALE = [0, 2, 4, 5, 7, 9, 11];
export const MINOR_SCALE = [0, 2, 3, 5, 7, 8, 10];

export function transpose(midi: number, semi: number): number {
  return midi + semi;
}
