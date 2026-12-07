import type { Metadata, Viewport } from "next";
import type { ReactNode } from "react";
import "@fontsource/vazirmatn/arabic-400.css";
import "@fontsource/vazirmatn/arabic-500.css";
import "@fontsource/vazirmatn/arabic-700.css";
import "@fontsource/vazirmatn/latin-400.css";
import "@fontsource/vazirmatn/latin-500.css";
import "@fontsource/vazirmatn/latin-700.css";
import "./globals.css";
import { AppProvider } from "@/components/AppProvider";
import { Shell } from "@/components/Shell";

export const metadata: Metadata = {
  title: "Piano Academy | آکادمی پیانو",
  description: "Ear training, sight reading and piano skills — آموزش شنیداری، نت‌خوانی و مهارت پیانو",
};
export const viewport: Viewport = { themeColor: "#0b1530", width: "device-width", initialScale: 1 };

const boot = `try{var s=JSON.parse(localStorage.getItem('pa_settings')||'{}');var d=document.documentElement;var l=s.language||'fa';d.lang=l;d.dir=l==='fa'?'rtl':'ltr';d.dataset.theme=s.theme||'dark';}catch(e){}`;

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="fa" dir="rtl" data-theme="dark" suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: boot }} />
      </head>
      <body className="min-h-screen antialiased">
        <AppProvider>
          <Shell>{children}</Shell>
        </AppProvider>
      </body>
    </html>
  );
}
