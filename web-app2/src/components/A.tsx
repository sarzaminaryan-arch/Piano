"use client";
import type { AnchorHTMLAttributes, ReactNode } from "react";

type Props = AnchorHTMLAttributes<HTMLAnchorElement> & { href: string; children?: ReactNode };

/**
 * لینک سادهٔ <a> به جای next/link.
 *
 * چرا؟ چون اپ کاملاً آفلاین از داخل APK سرو می‌شود؛ ناوبری Next با «RSC payload»
 * به فایل‌های .txt وابسته است و در WebView شکننده بود. با <a> هر صفحه به‌صورت
 * یک سند ایستای کامل از assets باز می‌شود — بدون هیچ وابستگی به روتینگ کلاینتی.
 */
export default function Link({ href, children, ...rest }: Props) {
  return (
    <a href={href} {...rest}>
      {children}
    </a>
  );
}
