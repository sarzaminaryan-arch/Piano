import { Bi } from "./music";

export interface Lesson {
  id: string;
  title: Bi;
  body: Bi;
  href: string;
}
export interface Course {
  id: "beginner" | "intermediate" | "advanced";
  title: Bi;
  desc: Bi;
  lessons: Lesson[];
}
export const COURSES: Course[] = [
  {
    id: "beginner",
    title: { fa: "مقدماتی", en: "Beginner" },
    desc: { fa: "آشنایی با کلاویه، نام نت‌ها و کلیدهای سل و فا", en: "Keyboard, note names, treble and bass clefs" },
    lessons: [
      { id: "b1", title: { fa: "کلاویه و نام نت‌ها", en: "Keyboard & note names" }, body: { fa: "پیانو از هفت نت اصلی دو، ر، می، فا، سل، لا، سی تشکیل شده که پشت‌سرهم تکرار می‌شوند. نت دو همیشه سمت چپ گروه دو سیاه‌کلید است. گوش بدهید و نت‌ها را بشناسید.", en: "The piano repeats seven natural notes: C D E F G A B. C is always left of the group of two black keys. Listen and name the notes." }, href: "/ear/note?level=1" },
      { id: "b2", title: { fa: "کلید سل", en: "Treble clef" }, body: { fa: "کلید سل نت‌های بالای پیانو (دست راست) را نشان می‌دهد. خطوط از پایین: می، سل، سی، ر، فا.", en: "The treble clef shows the higher notes (right hand). Lines from the bottom: E G B D F." }, href: "/reading/treble?level=1" },
      { id: "b3", title: { fa: "کلید فا", en: "Bass clef" }, body: { fa: "کلید فا نت‌های بم (دست چپ) را نشان می‌دهد. خطوط از پایین: سل، سی، ر، فا، لا.", en: "The bass clef shows lower notes (left hand). Lines from the bottom: G B D F A." }, href: "/reading/bass?level=1" },
      { id: "b4", title: { fa: "اکتاو و ثبت‌ها", en: "Octaves & registers" }, body: { fa: "یک نت در اکتاوهای مختلف نام یکسان ولی ارتفاع متفاوت دارد. تشخیص نت در محدوده‌ی C3 تا C6 را تمرین کنید.", en: "The same note name appears in different octaves. Practise naming notes between C3 and C6." }, href: "/ear/note?level=3" },
      { id: "b5", title: { fa: "نخستین فاصله‌ها", en: "First intervals" }, body: { fa: "فاصله یعنی تفاوت ارتفاع دو نت. با دوم بزرگ، سوم بزرگ، پنجم درست و اکتاو شروع کنید.", en: "An interval is the distance between two pitches. Start with major 2nd, major 3rd, perfect 5th and octave." }, href: "/ear/interval?level=1" },
      { id: "b6", title: { fa: "آکورد ماژور و مینور", en: "Major vs minor chords" }, body: { fa: "ماژور روشن و شاد، مینور تیره و غمگین است. تفاوت فقط در یک نیم‌پرده‌ی نت سوم است.", en: "Major sounds bright, minor sounds dark. The only difference is one semitone in the 3rd." }, href: "/ear/chord?level=1" },
    ],
  },
  {
    id: "intermediate",
    title: { fa: "متوسط", en: "Intermediate" },
    desc: { fa: "دیز و بمل، همه‌ی فاصله‌ها، گام‌ها و خطوط اضافه", en: "Accidentals, all intervals, scales and ledger lines" },
    lessons: [
      { id: "i1", title: { fa: "دیز و بمل", en: "Sharps & flats" }, body: { fa: "دیز نت را نیم‌پرده بالا و بمل نیم‌پرده پایین می‌برد. سیاه‌کلیدها دو نام دارند (دو دیز = ر بمل).", en: "A sharp raises a note a semitone; a flat lowers it. Black keys have two names (C♯ = D♭)." }, href: "/reading/accidentals?level=1" },
      { id: "i2", title: { fa: "همه‌ی فاصله‌ها", en: "All intervals" }, body: { fa: "فاصله‌های کوچک، بزرگ و درست را با آهنگ‌های مرجع به خاطر بسپارید.", en: "Learn minor, major and perfect intervals with reference songs." }, href: "/ear/interval?level=3" },
      { id: "i3", title: { fa: "آکورد کاسته و افزوده", en: "Diminished & augmented" }, body: { fa: "آکورد کاسته پرتنش و آکورد افزوده معلق و رؤیایی است.", en: "Diminished is tense; augmented is floating and dreamy." }, href: "/ear/chord?level=2" },
      { id: "i4", title: { fa: "گام‌ها و مدها", en: "Scales & modes" }, body: { fa: "گام ماژور و انواع مینور؛ تفاوت‌ها را در درجه‌های سوم، ششم و هفتم بشنوید.", en: "Major and the minors; hear the differences in degrees 3, 6 and 7." }, href: "/ear/scale?level=2" },
      { id: "i5", title: { fa: "خطوط اضافه", en: "Ledger lines" }, body: { fa: "نت‌های بالاتر یا پایین‌تر از حامل روی خطوط کوچک اضافه نوشته می‌شوند. دو (C4) در هر دو کلید یک خط اضافه دارد.", en: "Notes above or below the staff sit on short ledger lines. Middle C has one ledger line in both clefs." }, href: "/reading/ledger?level=1" },
      { id: "i6", title: { fa: "دیکته‌ی ملودی", en: "Melodic dictation" }, body: { fa: "ملودی کوتاه را بشنوید و ترتیب نت‌ها را تشخیص دهید.", en: "Hear a short melody and identify the order of notes." }, href: "/ear/melody?level=2" },
    ],
  },
  {
    id: "advanced",
    title: { fa: "پیشرفته", en: "Advanced" },
    desc: { fa: "سرکلید، خواندن آکورد، آکوردهای هفتم و ریتم", en: "Key signatures, chord reading, 7th chords and rhythm" },
    lessons: [
      { id: "a1", title: { fa: "تشخیص سرکلید", en: "Key signatures" }, body: { fa: "تعداد دیز یا بمل‌های ابتدای حامل، گام را مشخص می‌کند.", en: "The number of sharps or flats at the start of the staff identifies the key." }, href: "/reading/keysig?level=3" },
      { id: "a2", title: { fa: "خواندن آکورد", en: "Reading chords" }, body: { fa: "آکوردها به صورت نت‌های روی‌هم نوشته می‌شوند؛ آن‌ها را بخوانید و روی پیانو اجرا کنید.", en: "Chords are stacked notes; read them and play them on the piano." }, href: "/reading/chordread?level=3" },
      { id: "a3", title: { fa: "آکوردهای هفتم", en: "7th chords by ear" }, body: { fa: "دومینانت هفتم، ماژور هفتم و مینور هفتم را از هم تشخیص دهید.", en: "Tell dominant 7th, major 7th and minor 7th apart." }, href: "/ear/chord?level=4" },
      { id: "a4", title: { fa: "الگوهای ریتمیک", en: "Rhythm patterns" }, body: { fa: "نقطه‌دار، چنگ و سکوت را در میزان ۴/۴ و ۳/۴ تشخیص دهید.", en: "Recognise dotted notes, eighths and rests in 4/4 and 3/4." }, href: "/ear/rhythm?level=3" },
      { id: "a5", title: { fa: "فاصله‌های پایین‌رو و هم‌زمان", en: "Descending & harmonic intervals" }, body: { fa: "فاصله‌ها را در جهت‌های مختلف و به صورت هم‌زمان تشخیص دهید.", en: "Identify intervals in every direction and played together." }, href: "/ear/interval?level=5" },
      { id: "a6", title: { fa: "نت‌خوانی دو دست", en: "Sight-reading both hands" }, body: { fa: "نت‌های کلید سل و فا را به‌صورت تصادفی بخوانید و روی کلاویه اجرا کنید.", en: "Read random treble and bass notes and play them on the keyboard." }, href: "/reading/grand?level=4" },
    ],
  },
];
export const ALL_LESSONS = COURSES.flatMap((c) => c.lessons.map((l) => ({ ...l, course: c.id })));
