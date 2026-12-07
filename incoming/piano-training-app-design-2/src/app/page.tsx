"use client";

import { useEffect } from "react";
import { AppProvider, useApp } from "@/lib/store";
import { Mark, NavRail } from "@/components/ui";
import { Home } from "@/sections/Home";
import { Ear } from "@/sections/Ear";
import { Sight } from "@/sections/Sight";
import { Piano } from "@/sections/Piano";
import { Exams } from "@/sections/Exams";
import { Progress } from "@/sections/Progress";
import { Courses } from "@/sections/Courses";
import { Settings } from "@/sections/Settings";

function Shell() {
  const { section, t, lang, setLang, sync, go } = useApp();

  useEffect(() => {
    const handler = () => setLang(lang === "fa" ? "en" : "fa");
    window.addEventListener("pa:toggle-lang", handler);
    return () => window.removeEventListener("pa:toggle-lang", handler);
  }, [lang, setLang]);

  return (
    <div className="min-h-screen">
      <NavRail />

      <div className="lg:ps-[168px]">
        {/* mobile header */}
        <header
          className="sticky top-0 z-30 flex items-center justify-between border-b border-[var(--hair)] px-4 py-3 lg:hidden"
          style={{ background: "color-mix(in srgb, var(--bg) 92%, transparent)", backdropFilter: "blur(8px)" }}
        >
          <button type="button" className="flex items-center gap-2" onClick={() => go("home")}>
            <Mark />
            <span className="text-[13.5px] font-extrabold">{t("brand")}</span>
          </button>
          <div className="flex items-center gap-2">
            <span className="metric text-[10.5px] text-[var(--muted)]">
              {sync === "error" ? t("common.offline") : sync === "saving" ? "…" : t("common.saved")}
            </span>
            <button
              type="button"
              className="rounded-sm px-3 py-1.5 text-[12px] font-bold"
              style={{ border: "1px solid var(--hair)", background: "var(--panel)" }}
              onClick={() => setLang(lang === "fa" ? "en" : "fa")}
            >
              {lang === "fa" ? "EN" : "فا"}
            </button>
          </div>
        </header>

        <main className="px-4 pt-6 pb-28 sm:px-8 lg:pt-8 lg:pb-16">
          <div className="mx-auto w-full max-w-[1280px]">
            {section === "home" && <Home />}
            {section === "ear" && <Ear />}
            {section === "sight" && <Sight />}
            {section === "piano" && <Piano />}
            {section === "exams" && <Exams />}
            {section === "progress" && <Progress />}
            {section === "courses" && <Courses />}
            {section === "settings" && <Settings />}
          </div>
        </main>

        <footer className="border-t border-[var(--hair)] px-4 py-6 sm:px-8" style={{ background: "var(--panel-2)" }}>
          <div className="mx-auto flex max-w-[1280px] flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Mark size={20} />
              <span className="text-[13px] font-bold">{t("brand")}</span>
              <span className="caption ms-2">{t("tagline")}</span>
            </div>
            <span className="metric text-[11px] text-[var(--muted)]">
              {t("settings.version")} · {sync === "error" ? t("common.offline") : "offline-first"}
            </span>
          </div>
        </footer>
      </div>
    </div>
  );
}

export default function Page() {
  return (
    <AppProvider>
      <Shell />
    </AppProvider>
  );
}
