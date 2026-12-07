"use client";
import { InputSource, InputState } from "@/lib/input";
import { midiName } from "@/lib/music";
import { useApp } from "./AppProvider";

export function InputPanel({
  source,
  onSource,
  state,
  compact = false,
}: {
  source: InputSource;
  onSource: (s: InputSource) => void;
  state: InputState;
  compact?: boolean;
}) {
  const { t, nameCtx, n } = useApp();
  const opts: { id: InputSource; icon: string }[] = [
    { id: "screen", icon: "📱" },
    { id: "midi", icon: "🎹" },
    { id: "mic", icon: "🎤" },
  ];
  return (
    <div className="card">
      <div className="mb-2 text-sm font-bold text-muted">{t("piano.source")}</div>
      <div className="grid grid-cols-3 gap-2">
        {opts.map((o) => (
          <button
            key={o.id}
            onClick={() => onSource(o.id)}
            className={`rounded-xl border-2 px-2 py-2.5 text-sm font-bold ${source === o.id ? "border-gold bg-gold text-goldink" : "border-line bg-surface2"}`}
          >
            <div className="text-xl">{o.icon}</div>
            {t(`piano.src.${o.id}`)}
          </button>
        ))}
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-2 text-sm">
        <span
          className={`chip ${state.status === "ready" ? "!border-good !text-good" : state.status === "denied" || state.status === "unsupported" ? "!border-bad !text-bad" : ""}`}
        >
          {t(`piano.status.${state.status}`)}
        </span>
        {state.devices.length > 0 && !compact && <span className="text-muted">{state.devices.join(", ")}</span>}
      </div>
      {source === "mic" && state.status === "ready" && (
        <div className="mt-3">
          <div className="h-2 overflow-hidden rounded-full bg-surface2">
            <div className="h-full bg-gold transition-all" style={{ width: `${Math.min(100, state.level * 600)}%` }} />
          </div>
          {!compact && <p className="mt-2 text-xs text-muted">{t("piano.micNote")}</p>}
        </div>
      )}
      {source === "mic" && state.midi !== null && state.freq && (
        <div className="mt-2 text-xs text-muted num">
          {midiName(state.midi, nameCtx)} · {n(state.freq.toFixed(1))} Hz · {t("piano.cents", { c: state.cents ?? 0 })}
        </div>
      )}
    </div>
  );
}
