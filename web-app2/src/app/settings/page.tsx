"use client";
import { useState } from "react";
import { useApp } from "@/components/AppProvider";
import { InputPanel } from "@/components/InputPanel";
import { api, saveSkillStates, saveWeak } from "@/lib/api";
import { piano } from "@/lib/audio";
import { usePianoInput } from "@/lib/input";

export default function Settings() {
  const { t, n, settings, setSettings } = useApp();
  const [msg, setMsg] = useState("");
  const input = usePianoInput(settings.inputMode, {}, true);

  const Seg = ({ items, value, onPick }: { items: { id: string; label: string }[]; value: string; onPick: (id: string) => void }) => (
    <div className="grid auto-cols-fr grid-flow-col gap-2">
      {items.map((i) => (
        <button key={i.id} onClick={() => onPick(i.id)} className={`btn ${value === i.id ? "btn-gold" : "btn-ghost"}`}>
          {i.label}
        </button>
      ))}
    </div>
  );
  const Row = ({ label, children }: { label: string; children: React.ReactNode }) => (
    <div className="card space-y-2">
      <div className="text-sm font-bold text-muted">{label}</div>
      {children}
    </div>
  );
  return (
    <div className="mx-auto max-w-xl space-y-4">
      <h1 className="text-2xl font-bold">{t("settings.title")}</h1>
      <Row label={t("settings.language")}>
        <Seg
          value={settings.language}
          onPick={(id) => setSettings({ language: id as "fa" | "en" })}
          items={[{ id: "fa", label: "فارسی" }, { id: "en", label: "English" }]}
        />
      </Row>
      <Row label={t("settings.naming")}>
        <Seg
          value={settings.noteNaming}
          onPick={(id) => setSettings({ noteNaming: id as "solfege" | "letters" })}
          items={[{ id: "solfege", label: t("naming.solfege") }, { id: "letters", label: t("naming.letters") }]}
        />
      </Row>
      <Row label={t("settings.theme")}>
        <Seg
          value={settings.theme}
          onPick={(id) => setSettings({ theme: id as "dark" | "light" })}
          items={[{ id: "dark", label: "🌙 " + t("settings.theme.dark") }, { id: "light", label: "☀️ " + t("settings.theme.light") }]}
        />
      </Row>
      <Row label={t("settings.volume")}>
        <div className="flex items-center gap-3">
          <input type="range" min={0} max={1} step={0.05} value={settings.volume} onChange={(e) => setSettings({ volume: Number(e.target.value) })} className="flex-1" />
          <button
            className="btn btn-ghost"
            onClick={() => {
              piano.ensure();
              piano.play([{ midis: [60, 64, 67], t: 0, d: 1.5 }]);
            }}
          >
            🔊 {t("settings.testSound")}
          </button>
        </div>
      </Row>
      <Row label={t("settings.goal")}>
        <div className="flex items-center gap-3">
          <input type="range" min={5} max={100} step={5} value={settings.dailyGoal} onChange={(e) => setSettings({ dailyGoal: Number(e.target.value) })} className="flex-1" />
          <span className="num w-10 text-center font-bold text-gold">{n(settings.dailyGoal)}</span>
        </div>
      </Row>
      <div>
        <div className="mb-2 text-sm font-bold text-muted">{t("settings.input")}</div>
        <InputPanel source={settings.inputMode} onSource={(s) => setSettings({ inputMode: s })} state={input} />
      </div>
      {/* دربارهٔ اپ و منابع — این بخش عمداً فقط به انگلیسی نوشته شده است */}
      <div className="card space-y-2" dir="ltr" style={{ textAlign: "left" }}>
        <div className="text-sm font-bold text-muted">About &amp; Credits</div>
        <p className="text-lg font-bold text-gold">Piano Academy</p>
        <p className="text-sm font-bold">I built this app with love for my artist daughter — from dad. ❤️</p>
        <div className="space-y-1 text-sm text-muted">
          <div className="flex justify-between gap-3">
            <span>Developer</span>
            <span className="font-bold text-fg">mohamadrezalak</span>
          </div>
          <div className="flex justify-between gap-3">
            <span>Version</span>
            <span className="font-bold text-fg">1.0.0 (build 2)</span>
          </div>
          <div className="flex justify-between gap-3">
            <span>License</span>
            <span className="text-end">Apache 2.0 (app) · SIL OFL 1.1 (Vazirmatn font)</span>
          </div>
          <div className="flex justify-between gap-3">
            <span>Built with</span>
            <span className="text-end">Next.js · React · Tailwind CSS · Web Audio</span>
          </div>
          <div className="flex justify-between gap-3">
            <span>Privacy</span>
            <span className="text-end">No internet · no ads · all data stays on this device</span>
          </div>
        </div>
        <p className="text-xs text-muted">© 2026 mohamadrezalak. All rights reserved.</p>
      </div>

      <Row label={t("settings.data")}>
        <p className="text-sm text-muted">{t("settings.offlineNote")}</p>
        <button
          className="btn btn-ghost !text-bad"
          onClick={async () => {
            if (!confirm(t("settings.resetConfirm"))) return;
            try {
              await api("/api/profile", { method: "DELETE" });
            } catch {}
            saveSkillStates({});
            saveWeak([]);
            setMsg(t("settings.resetDone"));
          }}
        >
          🗑 {t("settings.reset")}
        </button>
        {msg && <p className="text-sm text-good">{msg}</p>}
      </Row>
    </div>
  );
}
