import type { NextConfig } from "next";

/**
 * این پروژه برای اجرای کامل و آفلاین داخل اپ اندروید ساخته می‌شود:
 * خروجی یک سایت ایستا در پوشهٔ `out` است که داخل assets اپ کپی می‌شود.
 */
const nextConfig: NextConfig = {
  output: "export",
  trailingSlash: true,
  images: { unoptimized: true },
  typescript: { ignoreBuildErrors: false },
};

export default nextConfig;
