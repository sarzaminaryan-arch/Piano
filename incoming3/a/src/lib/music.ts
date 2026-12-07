export type Lang = "fa" | "en";
export type NoteNaming = "solfege" | "letters";
export interface NameCtx {
  lang: Lang;
  naming: NoteNaming;
}

export interface Spelled {
  l: number; // letter index C=0..B=6
  a: number; // accidental -1,0,1
  o: number; // octave (scientific)
}

export const LETTER_PC = [0, 2, 4, 5, 7, 9, 11];
const LETTERS = ["C", "D", "E", "F", "G", "A", "B"];
const SOL_EN = ["Do", "Re", "Mi", "Fa", "Sol", "La", "Si"];
const SOL_FA = ["دو", "ر", "می", "فا", "سل", "لا", "سی"];

export function step(s: Spelled) {
  return s.o * 7 + s.l;
}
export function spelledToMidi(s: Spelled) {
  return (s.o + 1) * 12 + LETTER_PC[s.l] + s.a;
}
export function midiToSpelled(midi: number, flat = false): Spelled {
  const o = Math.floor(midi / 12) - 1;
  const pc = ((midi % 12) + 12) % 12;
  const nat = LETTER_PC.indexOf(pc);
  if (nat >= 0) return { l: nat, a: 0, o };
  if (flat) {
    const l = LETTER_PC.indexOf(pc + 1);
    return { l, a: -1, o };
  }
  const l = LETTER_PC.indexOf(pc - 1);
  return { l, a: 1, o };
}
export function accSym(a: number) {
  return a === 1 ? "♯" : a === -1 ? "♭" : "";
}
export function letterName(l: number, ctx: NameCtx) {
  if (ctx.naming === "letters") return LETTERS[l];
  return ctx.lang === "fa" ? SOL_FA[l] : SOL_EN[l];
}
export function spelledName(s: { l: number; a: number }, ctx: NameCtx) {
  return letterName(s.l, ctx) + accSym(s.a);
}
export function pcName(pc: number, ctx: NameCtx, flat = false) {
  const s = midiToSpelled(60 + pc, flat);
  return spelledName(s, ctx);
}
/** For black keys: "C♯/D♭" style, for white: plain. */
export function pcBoth(pc: number, ctx: NameCtx) {
  if (LETTER_PC.includes(pc)) return pcName(pc, ctx);
  return `${pcName(pc, ctx)}/${pcName(pc, ctx, true)}`;
}
export function midiName(midi: number, ctx: NameCtx, flat = false) {
  const s = midiToSpelled(midi, flat);
  return `${spelledName(s, ctx)}${s.o}`;
}
export function midiFreq(midi: number) {
  return 440 * Math.pow(2, (midi - 69) / 12);
}
export function freqToMidi(f: number) {
  return 69 + 12 * Math.log2(f / 440);
}
export const isBlack = (midi: number) => [1, 3, 6, 8, 10].includes(((midi % 12) + 12) % 12);

export interface Bi {
  fa: string;
  en: string;
}
export const pick = (b: Bi, lang: Lang) => b[lang];

// ---------- Definitions ----------
export interface IntervalDef {
  id: string;
  semis: number;
  fa: string;
  en: string;
  song: Bi;
}
export const INTERVALS: IntervalDef[] = [
  { id: "m2", semis: 1, fa: "دوم کوچک", en: "Minor 2nd", song: { fa: "تم فیلم «آرواره‌ها»", en: "Theme from Jaws" } },
  { id: "M2", semis: 2, fa: "دوم بزرگ", en: "Major 2nd", song: { fa: "آغاز «Happy Birthday»", en: "Start of “Happy Birthday”" } },
  { id: "m3", semis: 3, fa: "سوم کوچک", en: "Minor 3rd", song: { fa: "آغاز «Greensleeves»", en: "Start of “Greensleeves”" } },
  { id: "M3", semis: 4, fa: "سوم بزرگ", en: "Major 3rd", song: { fa: "آغاز «When the Saints»", en: "Start of “When the Saints”" } },
  { id: "P4", semis: 5, fa: "چهارم درست", en: "Perfect 4th", song: { fa: "مارش عروسی", en: "“Here Comes the Bride”" } },
  { id: "TT", semis: 6, fa: "تریتون (۴ افزوده)", en: "Tritone", song: { fa: "آغاز «Maria» (وست‌ساید)", en: "“Maria” (West Side Story)" } },
  { id: "P5", semis: 7, fa: "پنجم درست", en: "Perfect 5th", song: { fa: "آغاز «Twinkle Twinkle»", en: "Start of “Twinkle Twinkle”" } },
  { id: "m6", semis: 8, fa: "ششم کوچک", en: "Minor 6th", song: { fa: "تم «عشق» (Love Story)", en: "“Love Story” theme" } },
  { id: "M6", semis: 9, fa: "ششم بزرگ", en: "Major 6th", song: { fa: "آغاز «My Bonnie»", en: "Start of “My Bonnie”" } },
  { id: "m7", semis: 10, fa: "هفتم کوچک", en: "Minor 7th", song: { fa: "آغاز «Somewhere»", en: "“Somewhere” (West Side Story)" } },
  { id: "M7", semis: 11, fa: "هفتم بزرگ", en: "Major 7th", song: { fa: "آغاز «Take On Me»", en: "Start of “Take On Me”" } },
  { id: "P8", semis: 12, fa: "اکتاو", en: "Octave", song: { fa: "آغاز «Somewhere Over the Rainbow»", en: "“Somewhere Over the Rainbow”" } },
];

export interface ChordDef {
  id: string;
  fa: string;
  en: string;
  short: string;
  tones: number[];
  steps: number[]; // letter steps for spelling (0,2,4,6)
  tip: Bi;
}
export const CHORDS: ChordDef[] = [
  { id: "maj", fa: "ماژور", en: "Major", short: "", tones: [0, 4, 7], steps: [0, 2, 4], tip: { fa: "صدایی روشن و شاد؛ سوم بزرگ + پنجم درست.", en: "Bright and happy; major 3rd + perfect 5th." } },
  { id: "min", fa: "مینور", en: "Minor", short: "m", tones: [0, 3, 7], steps: [0, 2, 4], tip: { fa: "صدایی تیره و غمگین؛ سوم کوچک + پنجم درست.", en: "Dark and sad; minor 3rd + perfect 5th." } },
  { id: "dim", fa: "کاسته", en: "Diminished", short: "dim", tones: [0, 3, 6], steps: [0, 2, 4], tip: { fa: "پرتنش و ناپایدار؛ دو سوم کوچک روی هم.", en: "Tense and unstable; two stacked minor 3rds." } },
  { id: "aug", fa: "افزوده", en: "Augmented", short: "aug", tones: [0, 4, 8], steps: [0, 2, 4], tip: { fa: "رؤیایی و معلق؛ دو سوم بزرگ روی هم.", en: "Dreamy and suspended; two stacked major 3rds." } },
  { id: "dom7", fa: "هفتم دومینانت", en: "Dominant 7th", short: "7", tones: [0, 4, 7, 10], steps: [0, 2, 4, 6], tip: { fa: "بلوزی و پرکشش؛ می‌خواهد به آکورد بعدی حل شود.", en: "Bluesy and pulling; wants to resolve." } },
  { id: "maj7", fa: "هفتم ماژور", en: "Major 7th", short: "maj7", tones: [0, 4, 7, 11], steps: [0, 2, 4, 6], tip: { fa: "نرم، ژاپنی‌وار و جاز؛ ماژور با هفتم بزرگ.", en: "Soft and jazzy; major triad + major 7th." } },
  { id: "min7", fa: "هفتم مینور", en: "Minor 7th", short: "m7", tones: [0, 3, 7, 10], steps: [0, 2, 4, 6], tip: { fa: "گرم و آرام؛ مینور با هفتم کوچک.", en: "Warm and mellow; minor triad + minor 7th." } },
];

export interface ScaleDef {
  id: string;
  fa: string;
  en: string;
  notes: number[];
  tip: Bi;
}
export const SCALES: ScaleDef[] = [
  { id: "major", fa: "ماژور", en: "Major", notes: [0, 2, 4, 5, 7, 9, 11, 12], tip: { fa: "الگو: تن تن نیم تن تن تن نیم.", en: "Pattern: W W H W W W H." } },
  { id: "minor", fa: "مینور طبیعی", en: "Natural minor", notes: [0, 2, 3, 5, 7, 8, 10, 12], tip: { fa: "الگو: تن نیم تن تن نیم تن تن؛ سوم، ششم و هفتم کوچک.", en: "Pattern: W H W W H W W; lowered 3rd, 6th, 7th." } },
  { id: "harmonic", fa: "مینور هارمونیک", en: "Harmonic minor", notes: [0, 2, 3, 5, 7, 8, 11, 12], tip: { fa: "فاصله‌ی ۱.۵ تنی بین درجه‌ی ششم و هفتم شنیده می‌شود.", en: "Listen for the 1½-step leap between degrees 6 and 7." } },
  { id: "melodic", fa: "مینور ملودیک", en: "Melodic minor", notes: [0, 2, 3, 5, 7, 9, 11, 12], tip: { fa: "مینور با ششم و هفتم بزرگ در مسیر صعودی.", en: "Minor with raised 6th and 7th ascending." } },
  { id: "dorian", fa: "دورین", en: "Dorian", notes: [0, 2, 3, 5, 7, 9, 10, 12], tip: { fa: "مینور با درجه‌ی ششم بزرگ؛ حال‌وهوای جاز و فولک.", en: "Minor with a major 6th; jazzy/folk colour." } },
  { id: "mixolydian", fa: "میکسولیدین", en: "Mixolydian", notes: [0, 2, 4, 5, 7, 9, 10, 12], tip: { fa: "ماژور با هفتم کوچک؛ حال‌وهوای راک و بلوز.", en: "Major with a minor 7th; rock/blues colour." } },
  { id: "pentatonic", fa: "پنتاتونیک ماژور", en: "Major pentatonic", notes: [0, 2, 4, 7, 9, 12], tip: { fa: "فقط ۵ نت؛ بدون نیم‌پرده، بسیار گوش‌نواز.", en: "Only 5 notes; no half steps, very open." } },
  { id: "blues", fa: "بلوز", en: "Blues", notes: [0, 3, 5, 6, 7, 10, 12], tip: { fa: "پنتاتونیک مینور با «نت بلو» (پنجم کاسته).", en: "Minor pentatonic plus the “blue note” (♭5)." } },
  { id: "phrygian", fa: "فریجین", en: "Phrygian", notes: [0, 1, 3, 5, 7, 8, 10, 12], tip: { fa: "مینور با دوم کوچک؛ حس اسپانیایی.", en: "Minor with a ♭2; Spanish flavour." } },
  { id: "lydian", fa: "لیدین", en: "Lydian", notes: [0, 2, 4, 6, 7, 9, 11, 12], tip: { fa: "ماژور با چهارم افزوده؛ حس رؤیایی.", en: "Major with a ♯4; dreamy, floating." } },
];

// Key signatures: fifths -7..7
const KEY_MAJOR: Record<number, { l: number; a: number }> = {
  0: { l: 0, a: 0 }, 1: { l: 4, a: 0 }, 2: { l: 1, a: 0 }, 3: { l: 5, a: 0 }, 4: { l: 2, a: 0 }, 5: { l: 6, a: 0 }, 6: { l: 3, a: 1 }, 7: { l: 0, a: 1 },
  [-1]: { l: 3, a: 0 }, [-2]: { l: 6, a: -1 }, [-3]: { l: 2, a: -1 }, [-4]: { l: 5, a: -1 }, [-5]: { l: 1, a: -1 }, [-6]: { l: 4, a: -1 }, [-7]: { l: 0, a: -1 },
};
const KEY_MINOR: Record<number, { l: number; a: number }> = {
  0: { l: 5, a: 0 }, 1: { l: 2, a: 0 }, 2: { l: 6, a: 0 }, 3: { l: 3, a: 1 }, 4: { l: 0, a: 1 }, 5: { l: 4, a: 1 }, 6: { l: 1, a: 1 }, 7: { l: 5, a: 1 },
  [-1]: { l: 1, a: 0 }, [-2]: { l: 4, a: 0 }, [-3]: { l: 0, a: 0 }, [-4]: { l: 3, a: 0 }, [-5]: { l: 6, a: -1 }, [-6]: { l: 2, a: -1 }, [-7]: { l: 5, a: -1 },
};
export function keyTonic(fifths: number, minor: boolean) {
  return (minor ? KEY_MINOR : KEY_MAJOR)[fifths];
}
const SHARP_ORDER = [3, 0, 4, 1, 5, 2, 6]; // F C G D A E B
const FLAT_ORDER = [6, 2, 5, 1, 4, 0, 3]; // B E A D G C F
/** staff steps for each accidental in key signature */
export function keySigSteps(fifths: number, clef: "treble" | "bass") {
  const out: number[] = [];
  const n = Math.abs(fifths);
  const sharpTop = [38, 35, 39, 36, 33, 37, 34]; // F5 C5 G5 D5 A4 E5 B4
  const flatTop = [34, 37, 33, 36, 32, 35, 31]; // B4 E5 A4 D5 G4 C5 F4
  for (let i = 0; i < n; i++) {
    const s = fifths > 0 ? sharpTop[i] : flatTop[i];
    out.push(clef === "treble" ? s : s - 14);
  }
  void SHARP_ORDER;
  void FLAT_ORDER;
  return out;
}

export function spellChord(rootL: number, rootA: number, rootOct: number, def: ChordDef): Spelled[] {
  const rootPc = LETTER_PC[rootL] + rootA;
  return def.tones.map((semi, i) => {
    const st = def.steps[i];
    const l = (rootL + st) % 7;
    const o = rootOct + Math.floor((rootL + st) / 7);
    const target = (rootPc + semi + 120) % 12;
    let a = target - LETTER_PC[l];
    if (a > 6) a -= 12;
    if (a < -6) a += 12;
    return { l, a, o };
  });
}

// ---------- Rhythm ----------
export const RHYTHM_TOKENS: Record<string, number> = { q: 1, e: 0.5, h: 2, dq: 1.5, qr: 1, hr: 2, er: 0.5 };
export interface TokenBi {
  fa: string;
  en: string;
}

// ---------- Pieces ----------
export interface Piece {
  id: string;
  title: Bi;
  clef: "treble" | "bass";
  notes: string[]; // e.g. "E4","F#4","Bb3"
}
export function parseNote(n: string): Spelled {
  const m = /^([A-G])([#b]?)(-?\d)$/.exec(n);
  if (!m) throw new Error("bad note " + n);
  return { l: LETTERS.indexOf(m[1]), a: m[2] === "#" ? 1 : m[2] === "b" ? -1 : 0, o: parseInt(m[3], 10) };
}
export const PIECES: Piece[] = [
  { id: "ode", title: { fa: "سرود شادی (بتهوون)", en: "Ode to Joy (Beethoven)" }, clef: "treble", notes: ["E4", "E4", "F4", "G4", "G4", "F4", "E4", "D4", "C4", "C4", "D4", "E4", "E4", "D4", "D4"] },
  { id: "twinkle", title: { fa: "ستاره‌ی کوچک", en: "Twinkle Twinkle Little Star" }, clef: "treble", notes: ["C4", "C4", "G4", "G4", "A4", "A4", "G4", "F4", "F4", "E4", "E4", "D4", "D4", "C4"] },
  { id: "mary", title: { fa: "مری یک بره داشت", en: "Mary Had a Little Lamb" }, clef: "treble", notes: ["E4", "D4", "C4", "D4", "E4", "E4", "E4", "D4", "D4", "D4", "E4", "G4", "G4"] },
  { id: "bass1", title: { fa: "تمرین دست چپ", en: "Left-hand warm-up" }, clef: "bass", notes: ["C3", "D3", "E3", "F3", "G3", "F3", "E3", "D3", "C3"] },
  { id: "bass2", title: { fa: "آرپژ دست چپ", en: "Left-hand arpeggio" }, clef: "bass", notes: ["C3", "E3", "G3", "C4", "G3", "E3", "C3"] },
];
