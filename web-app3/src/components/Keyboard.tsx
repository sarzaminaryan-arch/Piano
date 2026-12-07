"use client";

import { useMemo } from "react";
import { LETTERS, spell } from "@/lib/music";

type Props = {
  low?: number;
  high?: number;
  active?: number[];
  /** gold ring on the key that answers the question */
  reveal?: number | null;
  onKey?: (midi: number) => void;
  showNames?: boolean;
  height?: number;
  disabled?: boolean;
  className?: string;
};

const isBlack = (m: number) => [1, 3, 6, 8, 10].includes(((m % 12) + 12) % 12);

export function Keyboard({
  low = 48,
  high = 83,
  active = [],
  reveal = null,
  onKey,
  showNames = false,
  height = 132,
  disabled = false,
  className = "",
}: Props) {
  const whites = useMemo(() => {
    const out: number[] = [];
    for (let m = low; m <= high; m++) if (!isBlack(m)) out.push(m);
    return out;
  }, [low, high]);

  const blacks = useMemo(() => {
    const out: { midi: number; left: number }[] = [];
    const w = 100 / whites.length;
    for (let m = low; m <= high; m++) {
      if (!isBlack(m)) continue;
      const before = whites.filter((x) => x < m).length;
      out.push({ midi: m, left: before * w - (w * 0.62) / 2 });
    }
    return out;
  }, [low, high, whites]);

  const w = 100 / whites.length;
  const activeSet = new Set(active);

  const press = (m: number) => {
    if (disabled) return;
    onKey?.(m);
  };

  return (
    <div
      className={`relative select-none ${className}`}
      style={{ height }}
      role="group"
      aria-label="Piano keyboard"
    >
      {whites.map((m) => {
        const s = spell(m);
        const isReveal = reveal === m;
        return (
          <button
            key={m}
            type="button"
            disabled={disabled}
            onClick={() => press(m)}
            className="wkey absolute top-0 flex flex-col items-end justify-end pb-1.5"
            style={{
              left: `${whites.indexOf(m) * w}%`,
              width: `${w}%`,
              height: "100%",
              zIndex: 1,
              borderColor: isReveal ? "var(--brass)" : undefined,
              boxShadow: isReveal ? "0 0 0 2px var(--brass), 0 0 22px -6px var(--brass)" : undefined,
            }}
            data-active={activeSet.has(m) || isReveal}
            aria-label={`${s.letter}${s.octave}`}
          >
            {showNames && !isBlack(m) && (
              <span
                className="metric text-[9px] leading-none"
                style={{ color: activeSet.has(m) || isReveal ? "var(--brass-ink)" : "#8b8577" }}
              >
                {s.letter}
                <sub className="text-[7px]">{s.octave}</sub>
              </span>
            )}
          </button>
        );
      })}

      {blacks.map(({ midi, left }) => {
        const s = spell(midi);
        const isReveal = reveal === midi;
        return (
          <button
            key={midi}
            type="button"
            disabled={disabled}
            onClick={() => press(midi)}
            className="bkey"
            style={{
              left: `${left}%`,
              width: `${w * 0.62}%`,
              height: `${height * 0.62}px`,
              borderColor: isReveal ? "var(--brass)" : undefined,
              background: isReveal
                ? "linear-gradient(180deg, var(--brass), #8a6412)"
                : undefined,
              boxShadow: isReveal ? "0 0 18px -4px var(--brass)" : undefined,
            }}
            data-active={activeSet.has(midi)}
            aria-label={`${s.letter}${s.acc === 1 ? "#" : s.acc === -1 ? "b" : ""}${s.octave}`}
          />
        );
      })}
    </div>
  );
}

/** Which octave labels a key sits in — used by the studio readout. */
export function keyLabel(midi: number): string {
  const s = spell(midi);
  const letter = LETTERS.indexOf(s.letter);
  void letter;
  return `${s.letter}${s.acc === 1 ? "#" : s.acc === -1 ? "b" : ""}${s.octave}`;
}
