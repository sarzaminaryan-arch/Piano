"use client";

import React from "react";
import { useApp } from "@/lib/store";

export const SECTIONS = [
  "home",
  "ear",
  "sight",
  "piano",
  "exams",
  "progress",
  "courses",
  "settings",
] as const;

export function Eyebrow({ children }: { children: React.ReactNode }) {
  return <div className="eyebrow">{children}</div>;
}

export function Caption({ children }: { children: React.ReactNode }) {
  return <p className="caption max-w-2xl">{children}</p>;
}

export function SectionHead({
  index,
  title,
  caption,
  right,
}: {
  index: number;
  title: string;
  caption: string;
  right?: React.ReactNode;
}) {
  return (
    <header className="mb-7 flex flex-wrap items-end justify-between gap-4 border-b border-[var(--hair)] pb-5">
      <div>
        <Eyebrow>{String(index).padStart(2, "0")} / {title}</Eyebrow>
        <h1 className="mt-2 text-3xl font-extrabold leading-tight sm:text-4xl">{title}</h1>
        <p className="caption mt-1">{caption}</p>
      </div>
      {right}
    </header>
  );
}

export function Meter({
  value,
  label,
  sub,
  tone = "brass",
}: {
  value: number; // 0..1
  label: string;
  sub?: string;
  tone?: "brass" | "copper";
}) {
  const pct = Math.round(Math.max(0, Math.min(1, value)) * 100);
  const color = tone === "copper" ? "var(--copper)" : "var(--brass)";
  return (
    <div>
      <div className="flex items-baseline justify-between gap-3">
        <span className="text-[13px] font-semibold">{label}</span>
        <span className="metric text-[13px]" style={{ color }}>
          {pct}%
        </span>
      </div>
      <div
        className="mt-1.5 h-[6px] w-full overflow-hidden rounded-full"
        style={{ background: "var(--panel-2)", boxShadow: "inset 0 0 0 1px var(--hair)" }}
        role="progressbar"
        aria-valuenow={pct}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label={label}
      >
        <div
          className="h-full rounded-full transition-[width] duration-500 ease-out"
          style={{ width: `${pct}%`, background: color }}
        />
      </div>
      {sub && <div className="mt-1 text-[11px] text-[var(--muted)]">{sub}</div>}
    </div>
  );
}

export function Ring({
  value,
  size = 78,
  caption,
  captionSub,
}: {
  value: number;
  size?: number;
  caption: string;
  captionSub?: string;
}) {
  const stroke = 7;
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  const pct = Math.max(0, Math.min(1, value));
  const color = pct >= 0.85 ? "var(--brass)" : pct >= 0.6 ? "var(--brass)" : "var(--copper)";
  return (
    <div className="flex flex-col items-center gap-1.5">
      <div className="relative" style={{ width: size, height: size }}>
        <svg width={size} height={size} className="-rotate-90">
          <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--hair)" strokeWidth={stroke} />
          <circle
            cx={size / 2}
            cy={size / 2}
            r={r}
            fill="none"
            stroke={color}
            strokeWidth={stroke}
            strokeLinecap="round"
            strokeDasharray={`${c * pct} ${c}`}
            className="transition-[stroke-dasharray] duration-700 ease-out"
          />
        </svg>
        <div className="absolute inset-0 flex items-center justify-center">
          <span className="metric text-lg font-semibold" style={{ color }}>
            {Math.round(pct * 100)}
          </span>
        </div>
      </div>
      <div className="text-center text-[12px] font-semibold leading-tight">{caption}</div>
      {captionSub && <div className="metric text-[10px] text-[var(--muted)]">{captionSub}</div>}
    </div>
  );
}

export function Stat({
  value,
  label,
  tone,
}: {
  value: string;
  label: string;
  tone?: string;
}) {
  return (
    <div className="border-t border-[var(--hair)] pt-3">
      <div className="metric text-3xl font-semibold leading-none sm:text-4xl" style={{ color: tone }}>
        {value}
      </div>
      <div className="mt-1.5 text-[12px] text-[var(--muted)]">{label}</div>
    </div>
  );
}

/** Piano-key navigation strip: fixed to the leading edge on desktop. */
export function NavRail() {
  const { t, section, go, lang } = useApp();
  return (
    <>
      {/* desktop rail */}
      <nav
        aria-label="Primary"
        className="fixed inset-y-0 z-40 hidden w-[168px] flex-col border-e border-[var(--hair)] lg:flex"
        style={{ insetInlineStart: 0, background: "var(--panel-2)" }}
      >
        <div className="px-4 py-5">
          <div className="flex items-center gap-2">
            <Mark />
            <div>
              <div className="text-[13px] font-extrabold leading-none">{t("brand")}</div>
              <div className="caption text-[11px] leading-tight">Piano Academy</div>
            </div>
          </div>
        </div>
        <div className="flex flex-1 flex-col gap-px overflow-y-auto pb-4">
          {SECTIONS.map((s, i) => {
            const active = section === s;
            return (
              <button
                key={s}
                type="button"
                onClick={() => go(s)}
                className="group relative flex items-center gap-3 px-4 py-3 text-start transition-colors"
                style={{
                  background: active ? "var(--brass)" : "transparent",
                  color: active ? "var(--brass-ink)" : "var(--fg)",
                }}
              >
                <span
                  className="metric text-[10px]"
                  style={{ color: active ? "var(--brass-ink)" : "var(--muted)" }}
                >
                  {String(i + 1).padStart(2, "0")}
                </span>
                <span className="text-[13.5px] font-semibold">{t(`nav.${s}`)}</span>
                {active && (
                  <span
                    className="absolute inset-y-1 w-[3px]"
                    style={{ insetInlineEnd: -1, background: "var(--brass-ink)" }}
                  />
                )}
              </button>
            );
          })}
        </div>
        <div className="border-t border-[var(--hair)] px-4 py-3">
          <div className="caption text-[11px]">{t("tagline")}</div>
        </div>
      </nav>

      {/* mobile bar */}
      <nav
        aria-label="Primary"
        className="fixed inset-x-0 bottom-0 z-40 flex overflow-x-auto border-t border-[var(--hair)] lg:hidden"
        style={{ background: "var(--panel-2)", scrollbarWidth: "none" }}
      >
        {SECTIONS.map((s) => {
          const active = section === s;
          return (
            <button
              key={s}
              type="button"
              onClick={() => go(s)}
              className="min-w-[86px] shrink-0 px-3 py-2.5 text-[12px] font-semibold transition-colors"
              style={{
                background: active ? "var(--brass)" : "transparent",
                color: active ? "var(--brass-ink)" : "var(--muted)",
              }}
            >
              {t(`nav.${s}`)}
            </button>
          );
        })}
      </nav>

      {/* language quick-switch */}
      <button
        type="button"
        onClick={() => {
          const evt = new CustomEvent("pa:toggle-lang");
          window.dispatchEvent(evt);
        }}
        className="fixed z-40 hidden lg:block"
        style={{
          insetInlineEnd: 18,
          top: 16,
          padding: "6px 12px",
          border: "1px solid var(--hair)",
          borderRadius: 3,
          background: "var(--panel)",
          color: "var(--muted)",
          fontSize: 12,
          fontWeight: 600,
        }}
        aria-label="Switch language"
      >
        {lang === "fa" ? "EN" : "فا"}
      </button>
      <span className="sr-only">{lang}</span>
    </>
  );
}

/** The academy mark: a staff crossing a gold key. */
export function Mark({ size = 26 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 32 32" aria-hidden="true">
      <rect x="1" y="1" width="30" height="30" rx="3" fill="var(--panel)" stroke="var(--hair)" />
      {[10, 15, 20].map((y) => (
        <line key={y} x1="5" x2="27" y1={y} y2={y} stroke="var(--fg)" strokeWidth="1" opacity="0.6" />
      ))}
      <rect x="18" y="6" width="6" height="20" rx="1" fill="var(--brass)" />
      <circle cx="12" cy="20" r="3.4" fill="var(--brass)" />
      <rect x="14" y="7" width="3" height="13" fill="var(--brass)" />
    </svg>
  );
}
