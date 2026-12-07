"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { ReactNode, useEffect, useState } from "react";
import { useApp } from "./AppProvider";

const NAV = [
  { href: "/", key: "nav.home", icon: "🏠" },
  { href: "/ear", key: "nav.ear", icon: "👂" },
  { href: "/reading", key: "nav.reading", icon: "🎼" },
  { href: "/piano", key: "nav.piano", icon: "🎹" },
  { href: "/exams", key: "nav.exams", icon: "📝" },
  { href: "/progress", key: "nav.progress", icon: "📈" },
  { href: "/courses", key: "nav.courses", icon: "📚" },
  { href: "/settings", key: "nav.settings", icon: "⚙️" },
  { href: "/profile", key: "nav.profile", icon: "👤" },
];
const MOBILE = ["/", "/ear", "/reading", "/piano", "/progress"];

export function Shell({ children }: { children: ReactNode }) {
  const { ready, onboarded, t } = useApp();
  const path = usePathname();
  const router = useRouter();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    if (ready && !onboarded && path !== "/welcome") router.replace("/welcome");
  }, [ready, onboarded, path, router]);
  useEffect(() => {
    const id = setTimeout(() => setOpen(false), 0);
    return () => clearTimeout(id);
  }, [path]);

  if (!ready || (!onboarded && path !== "/welcome")) {
    return (
      <div className="grid min-h-screen place-items-center text-gold">
        <div className="text-5xl">🎹</div>
      </div>
    );
  }
  if (path === "/welcome") return <>{children}</>;

  const active = (h: string) => (h === "/" ? path === "/" : path.startsWith(h));
  return (
    <div className="min-h-screen md:flex">
      <aside className="hidden w-64 shrink-0 border-e border-line bg-surface p-4 md:sticky md:top-0 md:flex md:h-screen md:flex-col">
        <Link href="/" className="mb-6 flex items-center gap-3">
          <span className="grid h-11 w-11 place-items-center rounded-2xl bg-gold text-2xl text-goldink">♪</span>
          <span>
            <span className="block text-lg font-bold leading-tight">{t("app.name")}</span>
            <span className="block text-[11px] text-muted">Ear • Reading • Piano</span>
          </span>
        </Link>
        <nav className="flex flex-1 flex-col gap-1 overflow-y-auto">
          {NAV.map((i) => (
            <Link
              key={i.href}
              href={i.href}
              className={`flex items-center gap-3 rounded-xl px-3 py-2.5 font-medium transition ${
                active(i.href) ? "bg-gold text-goldink" : "text-fg hover:bg-surface2"
              }`}
            >
              <span>{i.icon}</span>
              {t(i.key)}
            </Link>
          ))}
        </nav>
      </aside>

      <div className="min-w-0 flex-1">
        <header className="sticky top-0 z-30 flex items-center justify-between border-b border-line bg-bg/90 px-4 py-3 backdrop-blur md:hidden">
          <Link href="/" className="flex items-center gap-2 font-bold">
            <span className="grid h-8 w-8 place-items-center rounded-xl bg-gold text-goldink">♪</span>
            {t("app.name")}
          </Link>
          <button className="btn btn-ghost !px-3 !py-2" aria-label={t("nav.menu")} onClick={() => setOpen((o) => !o)}>
            ☰
          </button>
        </header>
        {open && (
          <div className="fixed inset-x-0 top-[57px] z-40 border-b border-line bg-surface p-3 shadow-xl md:hidden">
            <div className="grid grid-cols-3 gap-2">
              {NAV.map((i) => (
                <Link key={i.href} href={i.href} className={`rounded-xl p-3 text-center text-sm font-bold ${active(i.href) ? "bg-gold text-goldink" : "bg-surface2"}`}>
                  <div className="text-xl">{i.icon}</div>
                  {t(i.key)}
                </Link>
              ))}
            </div>
          </div>
        )}
        <main className="mx-auto w-full max-w-5xl px-4 pb-28 pt-5 md:pb-10 md:pt-8">{children}</main>
        <nav className="fixed inset-x-0 bottom-0 z-30 grid grid-cols-5 border-t border-line bg-surface/95 backdrop-blur md:hidden">
          {NAV.filter((i) => MOBILE.includes(i.href)).map((i) => (
            <Link key={i.href} href={i.href} className={`flex flex-col items-center gap-0.5 py-2 text-[11px] font-bold ${active(i.href) ? "text-gold" : "text-muted"}`}>
              <span className="text-xl">{i.icon}</span>
              <span className="max-w-full truncate px-1">{t(i.key)}</span>
            </Link>
          ))}
        </nav>
      </div>
    </div>
  );
}
