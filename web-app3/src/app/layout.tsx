import type { Metadata, Viewport } from "next";
import type { ReactNode } from "react";
// فونت‌ها داخل خود اپ هستند (بدون نیاز به اینترنت و گوگل فونت)
import "@fontsource/vazirmatn/arabic-300.css";
import "@fontsource/vazirmatn/arabic-400.css";
import "@fontsource/vazirmatn/arabic-600.css";
import "@fontsource/vazirmatn/arabic-800.css";
import "@fontsource/vazirmatn/latin-300.css";
import "@fontsource/vazirmatn/latin-400.css";
import "@fontsource/vazirmatn/latin-600.css";
import "@fontsource/vazirmatn/latin-800.css";
import "@fontsource/eb-garamond/latin-500.css";
import "@fontsource/eb-garamond/latin-400-italic.css";
import "@fontsource/eb-garamond/latin-500-italic.css";
import "@fontsource/ibm-plex-mono/latin-400.css";
import "@fontsource/ibm-plex-mono/latin-500.css";
import "@fontsource/ibm-plex-mono/latin-600.css";
import "@fontsource/noto-music/400.css";
import "./globals.css";

export const metadata: Metadata = {
  title: "Piano Atelier — آتلیهٔ پیانو",
  description:
    "تربیت گوش، نت‌خوانی و مهارت پیانو — ear training, sight reading and piano skills with headphones, microphone or MIDI. / Ear Training • Sight Reading • Piano Skills.",
  keywords: ["piano", "ear training", "sight reading", "آموزش پیانو", "تربیت گوش", "نت‌خوانی", "MIDI"],
};

export const viewport: Viewport = {
  themeColor: "#0a1024",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="fa" dir="rtl" data-theme="navy">
      <body>{children}</body>
    </html>
  );
}
