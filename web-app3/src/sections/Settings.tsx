"use client";

import { useState } from "react";
import { useApp } from "@/lib/store";
import { Eyebrow, SectionHead } from "@/components/ui";

export function Settings() {
  const {
    t,
    lang,
    setLang,
    noteSystem,
    setNoteSystem,
    theme,
    setTheme,
    volume,
    setVolume,
    profile,
    rename,
    midiOn,
    setMidiOn,
    stats,
    seedDemo,
    clearData,
    sync,
  } = useApp();

  const [name, setName] = useState(profile?.name ?? "");
  const [saved, setSaved] = useState(false);

  const saveName = () => {
    rename(name.trim() || (lang === "fa" ? "هنرجو" : "Student"));
    setSaved(true);
    window.setTimeout(() => setSaved(false), 1800);
  };

  return (
    <section>
      <SectionHead index={8} title={t("settings.title")} caption={t("settings.aboutBody")} />

      <div className="grid gap-5 lg:grid-cols-2">
        {/* profile */}
        <div className="panel p-6">
          <Eyebrow>{t("settings.profile")}</Eyebrow>
          <label className="mt-4 block text-[13px] font-semibold" htmlFor="pa-name">
            {t("settings.name")}
          </label>
          <div className="mt-2 flex gap-2">
            <input
              id="pa-name"
              className="field"
              value={name}
              placeholder={profile?.name ?? ""}
              onChange={(e) => setName(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && saveName()}
            />
            <button type="button" className="btn btn-gold shrink-0" onClick={saveName}>
              {saved ? t("common.saved") : t("settings.saved").split(" ")[0]}
            </button>
          </div>
          <div className="mt-5 grid grid-cols-3 gap-4 border-t border-[var(--hair)] pt-4">
            <Field label={t("home.level")} value={`L${Math.min(12, 1 + Math.floor(stats.total / 40))}`} />
            <Field label={t("progress.attempts")} value={String(stats.total)} />
            <Field label={t("home.streak")} value={String(stats.streak)} />
          </div>
          <p className="caption mt-3">
            #{profile?.id ?? "—"} · {sync === "saving" ? t("common.loading") : sync === "error" ? t("common.offline") : t("common.saved")}
          </p>
        </div>

        {/* language & appearance */}
        <div className="panel p-6">
          <Eyebrow>{t("settings.language")}</Eyebrow>
          <Group
            label={t("settings.language")}
            value={lang}
            onPick={(v) => setLang(v as "fa" | "en")}
            options={[
              { k: "fa", l: "فارسی (راست‌به‌چپ)" },
              { k: "en", l: "English (LTR)" },
            ]}
          />
          <Group
            label={t("settings.noteSystem")}
            value={noteSystem}
            onPick={(v) => setNoteSystem(v as "fa" | "en")}
            options={[
              { k: "fa", l: t("noteFa") },
              { k: "en", l: t("noteEn") },
            ]}
          />
          <Group
            label={t("settings.theme")}
            value={theme}
            onPick={(v) => setTheme(v as "navy" | "paper")}
            options={[
              { k: "navy", l: t("navy") },
              { k: "paper", l: t("paper") },
            ]}
          />
        </div>

        {/* sound & midi */}
        <div className="panel p-6">
          <Eyebrow>{t("settings.sound")}</Eyebrow>
          <div className="mt-4 flex items-center gap-4">
            <input
              id="pa-vol"
              type="range"
              min={0}
              max={100}
              value={Math.round(volume * 100)}
              onChange={(e) => setVolume(Number(e.target.value) / 100)}
              className="w-full accent-[var(--brass)]"
            />
            <span className="metric w-14 text-end text-[14px]">{Math.round(volume * 100)}%</span>
          </div>
          <label className="mt-5 flex cursor-pointer items-center justify-between border-t border-[var(--hair)] pt-4 text-[13.5px] font-semibold">
            <span>{t("settings.midiIn")}</span>
            <button
              type="button"
              role="switch"
              aria-checked={midiOn}
              onClick={() => setMidiOn(!midiOn)}
              className="relative h-6 w-12 rounded-full transition-colors"
              style={{ background: midiOn ? "var(--brass)" : "var(--hair)" }}
            >
              <span
                className="absolute top-0.5 h-5 w-5 rounded-full bg-white transition-all"
                style={{ insetInlineStart: midiOn ? 26 : 2 }}
              />
            </button>
          </label>
          <p className="caption mt-3">{t("piano.midiHelp")}</p>
        </div>

        {/* data */}
        <div className="panel p-6">
          <Eyebrow>{t("settings.data")}</Eyebrow>
          <p className="mt-3 text-[14px] leading-relaxed text-[var(--muted)]">{t("progress.seedNote")}</p>
          <div className="mt-4 flex flex-wrap gap-2">
            <button type="button" className="btn" onClick={seedDemo}>
              {t("progress.seed")}
            </button>
            <button
              type="button"
              className="btn"
              style={{ color: "var(--copper)" }}
              onClick={() => {
                if (confirm(t("progress.clear") + "?")) clearData();
              }}
            >
              {t("progress.clear")}
            </button>
          </div>

          {/* About & Credits — این بخش عمداً فقط به انگلیسی نوشته شده است */}
          <div className="mt-6 border-t border-[var(--hair)] pt-4" dir="ltr" style={{ textAlign: "left" }}>
            <Eyebrow>About &amp; Credits</Eyebrow>
            <p className="mt-2 text-[15px] font-semibold leading-relaxed" style={{ color: "var(--brass)" }}>
              I built this app with love for my artist daughter — from dad. ❤️
            </p>
            <div className="mt-3 space-y-1 text-[12.5px] text-[var(--muted)]">
              {[
                ["App", "Piano Atelier"],
                ["Developer", "mohamadrezalak"],
                ["Version", "1.0.0 (build 3)"],
                ["License", "Apache 2.0 (app) · MIT (Next.js / React / Tailwind) · OFL 1.1 (Vazirmatn, EB Garamond, IBM Plex Mono, Noto Music)"],
                ["Privacy", "No internet · no ads · no tracking · all data stays on this device"],
              ].map(([k, v]) => (
                <div key={k} className="flex justify-between gap-4">
                  <span className="shrink-0">{k}</span>
                  <span className="text-end" style={{ color: "var(--fg)" }}>
                    {v}
                  </span>
                </div>
              ))}
            </div>
            <p className="metric mt-3 text-[11.5px] text-[var(--muted)]">© 2026 mohamadrezalak — All rights reserved.</p>
          </div>
        </div>
      </div>
    </section>
  );
}

function Group({
  label,
  value,
  options,
  onPick,
}: {
  label: string;
  value: string;
  options: { k: string; l: string }[];
  onPick: (k: string) => void;
}) {
  return (
    <div className="mt-4">
      <div className="mb-2 text-[13px] font-semibold">{label}</div>
      <div className="flex flex-wrap gap-2">
        {options.map((o) => (
          <button
            key={o.k}
            type="button"
            onClick={() => onPick(o.k)}
            className="chip !min-h-0 !flex-row !px-4 !py-2 text-[13px]"
            data-state={value === o.k ? "correct" : undefined}
          >
            {o.l}
          </button>
        ))}
      </div>
    </div>
  );
}

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <div className="metric text-xl font-semibold" style={{ color: "var(--brass)" }}>
        {value}
      </div>
      <div className="text-[11.5px] text-[var(--muted)]">{label}</div>
    </div>
  );
}
