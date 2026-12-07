const DUR: Record<string, number> = { q: 1, e: 0.5, h: 2, dq: 1.5, qr: 1, er: 0.5 };

export function RhythmView({ tokens, unit = 34, active = false }: { tokens: string[]; unit?: number; active?: boolean }) {
  const total = tokens.reduce((s, t) => s + DUR[t], 0);
  const W = total * unit + 24;
  const Y = 40;
  let t = 0;
  const items = tokens.map((tk, i) => {
    const x = 12 + t * unit;
    const info = { tk, x, t, i };
    t += DUR[tk];
    return info;
  });
  const els: React.ReactNode[] = [];
  const beamed = new Set<number>();
  items.forEach((it, idx) => {
    const next = items[idx + 1];
    if (it.tk === "e" && next?.tk === "e" && Number.isInteger(it.t)) {
      beamed.add(idx);
      beamed.add(idx + 1);
      const x1 = it.x + 14;
      const x2 = next.x + 14;
      els.push(
        <g key={`b${idx}`}>
          <line x1={x1} y1={8} x2={x2} y2={8} stroke="currentColor" strokeWidth={4} />
        </g>,
      );
    }
  });
  items.forEach((it, idx) => {
    const cx = it.x + 8;
    const sx = cx + 5.5;
    if (it.tk === "qr")
      els.push(<path key={idx} d={`M${cx - 2},${Y - 16} l8,8 l-8,9 l8,8 l-4,3`} stroke="currentColor" strokeWidth={2.4} fill="none" strokeLinecap="round" />);
    else if (it.tk === "er")
      els.push(
        <g key={idx}>
          <circle cx={cx} cy={Y - 10} r={2.6} fill="currentColor" />
          <path d={`M${cx + 5},${Y - 12} L${cx - 2},${Y + 10}`} stroke="currentColor" strokeWidth={2} fill="none" />
        </g>,
      );
    else {
      const hollow = it.tk === "h";
      els.push(
        <g key={idx}>
          <ellipse cx={cx} cy={Y} rx={6.5} ry={4.7} transform={`rotate(-20 ${cx} ${Y})`} fill={hollow ? "none" : "currentColor"} stroke="currentColor" strokeWidth={hollow ? 2 : 0} />
          <line x1={sx} y1={Y} x2={sx} y2={beamed.has(idx) ? 8 : 6} stroke="currentColor" strokeWidth={1.6} />
          {it.tk === "e" && !beamed.has(idx) && <path d={`M${sx},6 q10,8 5,20`} stroke="currentColor" strokeWidth={2} fill="none" />}
          {it.tk === "dq" && <circle cx={cx + 12} cy={Y - 2} r={1.9} fill="currentColor" />}
        </g>,
      );
    }
  });
  return (
    <svg viewBox={`0 0 ${W} 60`} style={{ width: "100%", maxWidth: W * 1.2 }} className={`mx-auto block ${active ? "text-gold" : ""}`}>
      <line x1={2} x2={W - 2} y1={Y} y2={Y} stroke="currentColor" strokeWidth={1.2} opacity={0.5} />
      <line x1={2} x2={2} y1={Y - 14} y2={Y + 14} stroke="currentColor" strokeWidth={1.6} />
      <line x1={W - 2} x2={W - 2} y1={Y - 14} y2={Y + 14} stroke="currentColor" strokeWidth={1.6} />
      {els}
    </svg>
  );
}
