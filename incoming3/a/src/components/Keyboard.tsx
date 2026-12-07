"use client";
import { useEffect, useRef } from "react";
import { piano } from "@/lib/audio";
import { NameCtx, isBlack, midiName } from "@/lib/music";

export function Keyboard({
  lo,
  hi,
  pressed,
  hint,
  good,
  bad,
  names,
  nameCtx,
  onDown,
  onUp,
  center,
  sound = true,
  height = 150,
}: {
  lo: number;
  hi: number;
  pressed?: Set<number>;
  hint?: number[];
  good?: number[];
  bad?: number[];
  names?: boolean;
  nameCtx?: NameCtx;
  onDown?: (m: number) => void;
  onUp?: (m: number) => void;
  center?: number;
  sound?: boolean;
  height?: number;
}) {
  const releases = useRef(new Map<number, () => void>());
  const wrap = useRef<HTMLDivElement>(null);
  const whites: number[] = [];
  for (let m = lo; m <= hi; m++) if (!isBlack(m)) whites.push(m);
  const W = 100 / whites.length;
  const KEYW = 34;

  useEffect(() => {
    const el = wrap.current;
    if (!el || center === undefined) return;
    const idx = whites.findIndex((m) => m >= center);
    const inner = el.scrollWidth;
    const target = (Math.max(0, idx) / whites.length) * inner + (inner / whites.length) * 3.5 - el.clientWidth / 2;
    el.scrollLeft = Math.max(0, target);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [center, lo, hi]);

  const down = (m: number) => (e: React.PointerEvent) => {
    e.stopPropagation();
    e.preventDefault();
    if (sound) releases.current.get(m)?.();
    if (sound) releases.current.set(m, piano.noteOn(m, 0.8));
    onDown?.(m);
  };
  const up = (m: number) => () => {
    const r = releases.current.get(m);
    if (r) {
      r();
      releases.current.delete(m);
      onUp?.(m);
    } else if (!sound) onUp?.(m);
  };

  const style = (m: number, black: boolean) => {
    if (bad?.includes(m)) return "var(--bad)";
    if (good?.includes(m)) return "var(--good)";
    if (pressed?.has(m)) return "var(--gold)";
    if (hint?.includes(m)) return "color-mix(in srgb, var(--gold) 55%, " + (black ? "#111" : "#fff") + ")";
    return black ? "#14161f" : "#fbfbf6";
  };

  return (
    <div ref={wrap} dir="ltr" className="overflow-x-auto rounded-2xl border border-line bg-black/30 p-1 select-none" style={{ touchAction: "pan-x" }}>
      <div className="relative" style={{ minWidth: whites.length * KEYW, width: "100%", height }}>
        <div className="flex h-full">
          {whites.map((m) => (
            <button
              key={m}
              type="button"
              aria-label={`key ${m}`}
              onPointerDown={down(m)}
              onPointerUp={up(m)}
              onPointerLeave={up(m)}
              onPointerCancel={up(m)}
              className="relative flex-1 rounded-b-lg border border-neutral-400 text-[11px] font-bold text-neutral-700"
              style={{ background: style(m, false), touchAction: "none" }}
            >
              <span className="pointer-events-none absolute inset-x-0 bottom-1.5 text-center">
                {names && nameCtx ? midiName(m, nameCtx) : ""}
              </span>
            </button>
          ))}
        </div>
        {Array.from({ length: hi - lo + 1 }, (_, i) => lo + i)
          .filter(isBlack)
          .map((m) => {
            const before = whites.filter((w) => w < m).length;
            if (before === 0 || before >= whites.length + 0) return null;
            return (
              <button
                key={m}
                type="button"
                aria-label={`key ${m}`}
                onPointerDown={down(m)}
                onPointerUp={up(m)}
                onPointerLeave={up(m)}
                onPointerCancel={up(m)}
                className="absolute top-0 z-10 rounded-b-md border border-black text-[9px] font-bold text-white"
                style={{
                  left: `${before * W - W * 0.3}%`,
                  width: `${W * 0.6}%`,
                  height: "62%",
                  background: style(m, true),
                  touchAction: "none",
                }}
              >
                <span className="pointer-events-none absolute inset-x-0 bottom-1 text-center">
                  {names && nameCtx ? midiName(m, nameCtx).replace(/\d/, "") : ""}
                </span>
              </button>
            );
          })}
      </div>
    </div>
  );
}
