"use client";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useApp } from "@/components/AppProvider";
import { Lang } from "@/lib/music";

export default function Welcome() {
  const { t, lang, completeOnboarding, settings, profile } = useApp();
  const router = useRouter();
  const [name, setName] = useState(profile.name);
  const [level, setLevel] = useState<"beginner" | "intermediate" | "advanced">(profile.level);
  const [l, setL] = useState<Lang>(lang);
  const { setSettings } = useApp();

  const pickLang = (x: Lang) => {
    setL(x);
    setSettings({ language: x, noteNaming: x === "fa" ? "solfege" : settings.noteNaming });
  };
  return (
    <div className="mx-auto flex min-h-screen max-w-lg flex-col justify-center gap-5 px-5 py-8">
      <div className="text-center">
        <div className="mx-auto mb-3 grid h-20 w-20 place-items-center rounded-3xl bg-gold text-5xl text-goldink shadow-lg">♪</div>
        <h1 className="text-3xl font-bold">{t("welcome.title")}</h1>
        <p className="mt-1 text-sm text-gold">{t("app.tag")}</p>
        <p className="mt-2 text-muted">{t("welcome.sub")}</p>
      </div>
      <div className="card space-y-5">
        <div>
          <div className="mb-2 text-sm font-bold text-muted">{t("welcome.choose")}</div>
          <div className="grid grid-cols-2 gap-2">
            <button onClick={() => pickLang("fa")} className={`btn ${l === "fa" ? "btn-gold" : "btn-ghost"}`}>فارسی</button>
            <button onClick={() => pickLang("en")} className={`btn ${l === "en" ? "btn-gold" : "btn-ghost"}`}>English</button>
          </div>
        </div>
        <label className="block">
          <span className="mb-2 block text-sm font-bold text-muted">{t("welcome.name")}</span>
          <input value={name} onChange={(e) => setName(e.target.value)} maxLength={40} className="w-full rounded-xl border border-line bg-surface2 px-4 py-3 outline-none focus:border-gold" />
        </label>
        <div>
          <div className="mb-2 text-sm font-bold text-muted">{t("welcome.level")}</div>
          <div className="space-y-2">
            {(["beginner", "intermediate", "advanced"] as const).map((k) => (
              <button key={k} onClick={() => setLevel(k)} className={`w-full rounded-xl border-2 p-3 text-start ${level === k ? "border-gold bg-gold/15" : "border-line bg-surface2"}`}>
                <div className="font-bold">{t(`level.${k}`)}</div>
                <div className="text-sm text-muted">{t(`level.${k}.d`)}</div>
              </button>
            ))}
          </div>
        </div>
        <button
          className="btn btn-gold w-full text-lg"
          onClick={() => {
            completeOnboarding({ language: l }, { name: name.trim(), level });
            router.push("/");
          }}
        >
          {t("welcome.go")} ›
        </button>
      </div>
    </div>
  );
}
