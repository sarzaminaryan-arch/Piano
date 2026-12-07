import { GLYPHS } from "@/lib/glyphs";
import { Spelled, keySigSteps, step } from "@/lib/music";

export interface Col {
  notes: Spelled[];
  state?: "todo" | "current" | "done" | "wrong";
}
const GAP = 12;
const BOTTOM_Y = 114;
const S = GAP / 250;
const BOTTOM_STEP = { treble: 30, bass: 18 };

function Glyph({ name, x, y, fill }: { name: string; x: number; y: number; fill: string }) {
  const g = GLYPHS[name];
  return <path d={g.d} fill={fill} transform={`translate(${x - g.b[0] * S},${y}) scale(${S},${-S})`} />;
}
const colorOf = (s?: Col["state"]) =>
  s === "current" ? "var(--gold)" : s === "done" ? "var(--good)" : s === "wrong" ? "var(--bad)" : "currentColor";

export function Staff({
  clef,
  columns,
  keysig = 0,
  scale = 1.35,
}: {
  clef: "treble" | "bass";
  columns: Col[];
  keysig?: number;
  scale?: number;
}) {
  const bStep = BOTTOM_STEP[clef];
  const yOf = (st: number) => BOTTOM_Y - (st - bStep) * (GAP / 2);
  const ksSteps = keySigSteps(keysig, clef);
  const ksW = ksSteps.length ? ksSteps.length * 11 + 8 : 0;
  const startX = 46 + ksW;
  const multi = columns.length > 1;
  const chordy = columns.some((c) => c.notes.length > 2);
  const spacing = multi ? 34 : 0;
  const colX = (i: number) => startX + (multi ? 26 : 62) + i * spacing + (chordy ? 12 : 0);
  const width = Math.max(multi ? colX(columns.length - 1) + 30 : 230, 190);

  let minY = yOf(bStep + 8) - 26;
  let maxY = BOTTOM_Y + 30;
  const lines: number[] = [];
  const elems: React.ReactNode[] = [];

  columns.forEach((c, ci) => {
    const cx = colX(ci);
    const col = colorOf(c.state);
    const steps = c.notes.map(step);
    const ys = steps.map(yOf);
    if (!steps.length) return;
    const lo = Math.min(...steps);
    const hi = Math.max(...steps);
    // ledger lines
    const ledger: number[] = [];
    for (let s = bStep - 2; s >= lo; s -= 2) ledger.push(s);
    for (let s = bStep + 10; s <= hi; s += 2) ledger.push(s);
    ledger.forEach((s) =>
      elems.push(<line key={`l${ci}-${s}`} x1={cx - 13} x2={cx + 13} y1={yOf(s)} y2={yOf(s)} stroke="currentColor" strokeWidth={1.4} />),
    );
    // stem
    const avg = steps.reduce((a, b) => a + b, 0) / steps.length;
    const up = avg < bStep + 4;
    const yMin = Math.min(...ys);
    const yMax = Math.max(...ys);
    const stemX = up ? cx + 6 : cx - 6;
    const y1 = up ? yMax : yMin;
    const y2 = up ? Math.min(yMin - 36, yOf(bStep + 4) - 6) : Math.max(yMax + 36, yOf(bStep + 4) + 6);
    elems.push(<line key={`s${ci}`} x1={stemX} x2={stemX} y1={y1} y2={y2} stroke={col} strokeWidth={1.5} />);
    minY = Math.min(minY, y2 - 6, yMin - 12);
    maxY = Math.max(maxY, y2 + 6, yMax + 12);
    // heads & accidentals
    let k = 0;
    c.notes.forEach((n, ni) => {
      const y = ys[ni];
      elems.push(<ellipse key={`h${ci}-${ni}`} cx={cx} cy={y} rx={6.8} ry={4.8} transform={`rotate(-20 ${cx} ${y})`} fill={col} />);
      if (n.a !== 0) {
        const ax = cx - 20 - k * 11;
        k++;
        elems.push(<Glyph key={`a${ci}-${ni}`} name={n.a > 0 ? "sharp" : "flat"} x={ax} y={y + (n.a > 0 ? 131 : 70) * S} fill={col} />);
      }
    });
  });
  void lines;

  const vbY = Math.floor(minY);
  const vbH = Math.ceil(maxY - minY);
  return (
    <svg
      viewBox={`0 ${vbY} ${width} ${vbH}`}
      style={{ width: "100%", maxWidth: width * scale, color: "var(--fg)" }}
      className="mx-auto block"
      role="img"
      aria-label="staff"
    >
      {[0, 1, 2, 3, 4].map((i) => (
        <line key={i} x1={4} x2={width - 4} y1={BOTTOM_Y - i * GAP} y2={BOTTOM_Y - i * GAP} stroke="currentColor" strokeWidth={1.3} opacity={0.75} />
      ))}
      <line x1={4} x2={4} y1={BOTTOM_Y - 4 * GAP} y2={BOTTOM_Y} stroke="currentColor" strokeWidth={1.5} />
      {clef === "treble" ? (
        <Glyph name="treble" x={10} y={BOTTOM_Y + 6} fill="currentColor" />
      ) : (
        <Glyph name="bass" x={10} y={BOTTOM_Y - 4 * GAP - 0.1 * GAP + GLYPHS.bass.b[3] * S} fill="currentColor" />
      )}
      {ksSteps.map((s, i) => (
        <Glyph key={i} name={keysig > 0 ? "sharp" : "flat"} x={46 + i * 11} y={yOf(s) + (keysig > 0 ? 131 : 70) * S} fill="currentColor" />
      ))}
      {elems}
    </svg>
  );
}
