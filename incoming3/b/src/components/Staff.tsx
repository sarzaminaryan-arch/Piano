"use client";

import { type Clef, spell, staffPosition } from "@/lib/music";

type Props = {
  midi?: number | null;
  clef?: Clef;
  prefer?: "sharp" | "flat";
  /** shows where a wrong answer actually was */
  ghost?: number | null;
  muted?: boolean;
  width?: number;
  space?: number;
  className?: string;
};

/**
 * Hand-set staff: hairline rules, an engraved note head, ledger lines and
 * accidentals — drawn as geometry so it works without a music font.
 */
export function Staff({
  midi = null,
  clef = "treble",
  prefer = "sharp",
  ghost = null,
  muted = false,
  width = 620,
  space = 16,
  className = "",
}: Props) {
  const s = space;
  const top = 74;
  const bottom = top + 4 * s;
  const step = s / 2;
  const left = 26;
  const right = width - 26;
  const clefX = left + 8;
  const noteX = left + (right - left) * 0.58;

  const y = (pos: number) => bottom - pos * step;

  const lines = [0, 1, 2, 3, 4].map((i) => bottom - i * s);

  /*
   * Noto Music metrics (measured from the font, unitsPerEm = 1000):
   *   G clef bbox y -398 … 1334   → 1.732em tall, baseline sits 0.398em above its foot
   *   F clef bbox y  101 …  900   → 0.799em tall, whole glyph above the baseline
   * Sized so the G clef reaches 1.5 spaces above the staff and dips 1.25 below,
   * and the F clef body centres on the F line (pos 6).
   */
  const clefFont = clef === "treble" ? s * 3.897 : s * 3.88;
  const clefBaseline =
    clef === "treble"
      ? bottom - 0.3 * s
      : bottom - 6 * step + 0.5005 * clefFont;

  const pos = midi != null ? staffPosition(midi, clef, prefer) : null;
  const gpos = ghost != null ? staffPosition(ghost, clef, prefer) : null;

  const ledgers = (p: number | null): number[] => {
    if (p == null) return [];
    const out: number[] = [];
    if (p < 0) for (let q = -2; q >= p; q -= 2) out.push(q);
    if (p > 8) for (let q = 10; q <= p; q += 2) out.push(q);
    return out;
  };

  const renderNote = (p: number, m: number, color: string, animate: boolean) => {
    const ny = y(p);
    // engraved proportions: one staff-space wide, 0.7 space tall, tilted 20°
    const rx = s * 0.52;
    const ry = s * 0.36;
    const stemUp = p < 4;
    const stemX = stemUp ? noteX + rx * 0.92 : noteX - rx * 0.92;
    const stemLen = s * 3.4;
    const stemY2 = stemUp ? ny - stemLen : ny + stemLen;
    const sp = spell(m, prefer);
    const acc = sp.acc ? (sp.acc === 1 ? "♯" : "♭") : null;
    // accidental metrics from Noto Music: sharp/natural sit ~0.131em above the
    // baseline at their centre, the flat ~0.28em
    const accSize = s * 2;
    const accCenter = sp.acc === -1 ? 0.28 : 0.131;
    const accBaseline = ny + accCenter * accSize;

    return (
      <g key={`${p}-${m}-${color}`} className={animate ? "anim-engrave" : undefined} style={{ transformOrigin: `${noteX}px ${ny}px` }}>
        {ledgers(p).map((q) => (
          <line
            key={`lg${q}`}
            x1={noteX - rx - 14}
            x2={noteX + rx + 14}
            y1={y(q)}
            y2={y(q)}
            stroke="currentColor"
            strokeWidth={1.6}
            opacity={0.85}
          />
        ))}
        <line
          x1={stemX}
          x2={stemX}
          y1={ny}
          y2={stemY2}
          stroke={color}
          strokeWidth={1.8}
          strokeLinecap="round"
        />
        <ellipse
          cx={noteX}
          cy={ny}
          rx={rx}
          ry={ry}
          fill={color}
          transform={`rotate(-20 ${noteX} ${ny})`}
        />
        {acc && (
          <text
            x={noteX - rx - 9}
            y={accBaseline}
            fill={color}
            fontSize={accSize}
            fontFamily='"Noto Music", "Segoe UI Symbol", "Apple Symbols", serif'
            textAnchor="middle"
          >
            {acc}
          </text>
        )}
        <title>{spell(m, prefer).letter}</title>
      </g>
    );
  };

  return (
    <svg
      viewBox={`0 0 ${width} ${top + 4 * s + 40}`}
      className={`w-full ${className}`}
      role="img"
      aria-label={`Staff, ${clef === "treble" ? "G" : "F"} clef`}
      style={{ color: "var(--fg)" }}
    >
      {lines.map((ly, i) => (
        <line
          key={i}
          x1={left}
          x2={right}
          y1={ly}
          y2={ly}
          stroke="currentColor"
          strokeWidth={1.1}
          opacity={muted ? 0.32 : 0.7}
        />
      ))}

      {/* clef: Noto Music, with platform music-symbol fonts as fallback */}
      <text
        x={clefX}
        y={clefBaseline}
        fontSize={clefFont}
        fontFamily='"Noto Music", "Segoe UI Symbol", "Apple Symbols", "DejaVu Sans", serif'
        fill="currentColor"
        opacity={muted ? 0.4 : 0.92}
      >
        {clef === "treble" ? "𝄞" : "𝄢"}
      </text>

      {/* barline at the end of the plate */}
      <line x1={right} x2={right} y1={top - 4} y2={bottom + 4} stroke="currentColor" strokeWidth={1.1} opacity={0.5} />

      {gpos != null && renderNote(gpos, ghost as number, "var(--copper)", false)}
      {pos != null && midi != null && renderNote(pos, midi, "var(--brass)", true)}
    </svg>
  );
}

/** Grand staff: two staves joined by a brace; the note lands on its own side. */
export function GrandStaff(props: Props & { midi?: number | null }) {
  const { midi = null } = props;
  const onTreble = midi != null && midi >= 60;
  return (
    <div className="relative">
      <div className={onTreble ? "" : "opacity-35"}>
        <Staff {...props} clef="treble" midi={onTreble ? midi : null} ghost={onTreble ? props.ghost ?? null : null} />
      </div>
      <div className={onTreble ? "opacity-35" : ""}>
        <Staff {...props} clef="bass" midi={!onTreble && midi != null ? midi : null} ghost={!onTreble ? props.ghost ?? null : null} />
      </div>
      <svg
        className="pointer-events-none absolute inset-y-6"
        style={{ insetInlineStart: 4, width: 18, height: "calc(100% - 3rem)" }}
        viewBox="0 0 18 200"
        preserveAspectRatio="none"
        aria-hidden="true"
      >
        <path
          d="M15 2 C6 30 14 70 8 100 C2 130 12 170 15 198"
          fill="none"
          stroke="currentColor"
          strokeWidth={2.2}
          opacity={0.65}
        />
      </svg>
    </div>
  );
}
