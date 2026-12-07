import type { Metadata, Viewport } from "next";
import type { ReactNode } from "react";
import "./globals.css";

export const metadata: Metadata = {
  title: "Piano Academy — آکادمی پیانو",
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
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link
          href="https://fonts.googleapis.com/css2?family=Vazirmatn:wght@300;400;600;800&family=EB+Garamond:ital,wght@0,500;1,400;1,500&family=IBM+Plex+Mono:wght@400;500;600&family=Noto+Music&display=swap"
          rel="stylesheet"
        />
      </head>
      <body>{children}</body>
    </html>
  );
}
