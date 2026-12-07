import type { NextConfig } from "next";

/**
 * خروجی این پروژه یک سایت ایستا (پوشهٔ `out`) است که داخل APK اندروید
 * قرار می‌گیرد و کاملاً آفلاین اجرا می‌شود.
 */
const nextConfig: NextConfig = {
  output: "export",
  trailingSlash: true,
  images: { unoptimized: true },
};

export default nextConfig;
