# piano-145B-parmis 🎹❤️

> **هدیه‌ای برای دخترم ❤️**
> از طرف بابا — mohamadrezalak

اپ اندروید آموزش پیانو برای **Yamaha P-145** (اتصال با کابل USB / MIDI)، فارسی و راست‌به‌چپ،
**بدون اینترنت** و **بدون تبلیغات**.

| مورد | مقدار |
|---|---|
| نام اپ | `piano-145B-parmis` |
| توسعه‌دهنده | **mohamadrezalak** |
| نسخه | 1.0.0 (145B) — `versionCode 145` |
| شناسهٔ بسته | `com.mohamadrezalak.piano145bparmis` |
| مجوز | Apache License 2.0 (جزئیات: [LICENSES.md](LICENSES.md)) |
| سازگاری | اندروید ۷ و بالاتر (API 24 → 34)، همهٔ گوشی‌ها |

## ⬇️ دانلود و نصب

- **دانلود از گوگل درایو (فایل APK):**
  https://drive.google.com/file/d/1e-XhERQsKMerh4wS2KnAlOf4dAxTQGcc/view?usp=drivesdk
- **پوشهٔ گوگل درایو (APK + راهنمای نصب):**
  https://drive.google.com/drive/folders/1d7D0kvFuxjbLgiBE8ba5RqNR1chNO72j
- **راهنمای نصب (متن):** <https://drive.google.com/file/d/16uXR31IF_GgrMmTGbWr3TnwDRXBtsca2/view>
- **صفحهٔ انتشار گیت‌هاب:** https://github.com/sarzaminaryan-arch/Piano/releases/tag/v1.0.0-145B-parmis
- فایل نصب: `piano-145B-parmis-1.0.0.apk` (۶٫۴ مگابایت)
- SHA-256 فایل APK: `a22ca7fb266404bd22d64ac4100b0d2a9fd7de3a369a081acc5ce309f23573ce`

### چطور روی گوشی نصب کنم؟

1. فایل `piano-145B-parmis-1.0.0.apk` را روی گوشی دانلود کنید (یا از کامپیوتر با کابل/بلوتوث بفرستید).
2. روی فایل بزنید؛ اندروید می‌پرسد «نصب از این منبع» — اجازه بدهید
   (تنظیمات ← امنیت ← نصب برنامه‌های ناشناس ← مرورگر/فایل‌منیجر شما).
3. **نصب** را بزنید. آیکون 🎹❤️ در صفحهٔ برنامه‌ها ظاهر می‌شود.
4. اگر گوشی هشدار «Play Protect» داد، گزینهٔ «نصب کن» را انتخاب کنید (اپ امضای معتبر دارد؛ فقط در گوگل‌پلی منتشر نشده است).

> اپ هیچ مجوز اینترنتی نمی‌خواهد و هیچ داده‌ای از گوشی خارج نمی‌شود.

## ✨ چه چیزهایی داخلش هست؟

- صفحهٔ اصلی با پیام «هدیه‌ای برای دخترم ❤️» و نام سازنده.
- اتصال به پیانو با کابل USB (MIDI) + کیبورد روی صفحه برای تمرین بدون پیانو.
- نام‌گذاری نت‌ها به فارسی (دو ر می) یا انگلیسی (C D E).
- تم روشن/تیره/مطابق سیستم، فونت وزیرمتن، راست‌به‌چپ کامل.
- بخش عیب‌یابی و «تست سلامت» برای وقتی چیزی درست کار نکرد.
- بخش «دربارهٔ برنامه» با نام سازنده، مجوزها، متن کامل لیسانس‌ها، اثر انگشت امضای دیجیتال و حریم خصوصی.

## 🔐 امضا و مجوزها

APK با یک **کلید ثابت** امضا شده تا نسخه‌های بعدی روی همین نسخه به‌روزرسانی شوند:

| مورد | مقدار |
|---|---|
| فایل کلید | `release-keystore.jks` |
| Alias | `piano145bparmis` |
| گذرواژه (مخزن و کلید) | `piano145bparmis` |
| امضا | RSA 2048 / SHA256withRSA — طرح‌های v1 + v2 + v3 |
| اثر انگشت SHA-256 | `D08F5ADAEE5C7473234472E935C133387A950FA5CCFFFE7D8D0EF91602C33FB9` |
| اثر انگشت SHA-1 | `D66C7E7E0A069A5CDF1F3FF87364C58743E0FAC4` |

- مجوز اپ: **Apache License 2.0** → [LICENSE](LICENSE) و [NOTICE](NOTICE)
- کتابخانه‌ها (AndroidX / Compose / Kotlin): Apache License 2.0
- فونت وزیرمتن: SIL Open Font License 1.1 → [licenses/Vazirmatn-OFL.txt](licenses/Vazirmatn-OFL.txt)
- متن کامل مجوزها داخل خود اپ هم هست (تنظیمات ← دربارهٔ برنامه ← «متن کامل مجوزها»).

برای بررسی امضای فایل نصب روی گوشی، اپ‌هایی مثل *APK Signature Checker* اثر انگشت بالا را نشان می‌دهند.

## 🛠️ ساخت دوباره (Build)

ساخت خودکار با GitHub Actions انجام می‌شود (`.github/workflows/build-apk.yml`):

1. هر تغییر را Commit و Push کنید (یا از تب **Actions** → **Run workflow**).
2. حدود ۵ تا ۱۰ دقیقه صبر کنید.
3. از همان اجرا، پایین صفحه، بخش **Artifacts** فایل `piano-145B-parmis-release-apk` را بردارید.

ساخت روی کامپیوتر خودتان:

```bash
gradle assembleRelease      # فایل: app/build/outputs/apk/release/app-release.apk
```

**هشدار مهم:** فایل `release-keystore.jks` و گذرواژه‌هایش را گم نکنید؛ بدون آن هیچ به‌روزرسانی‌ای
روی نسخهٔ نصب‌شده ممکن نیست (باید اپ را حذف و دوباره نصب کنید).

## 📁 ساختار پروژه

| مسیر | کار |
|---|---|
| `app/src/main/java/com/mohamadrezalak/pianolaxpartem/` | کد اپ (Compose) |
| `core/` | منو و مسیرها، تم و فونت، ثبت خطا، تست سلامت، امضا |
| `feature/home` | صفحهٔ اصلی (پیام هدیه) |
| `feature/piano` | اتصال MIDI، نت‌های ورودی، کیبورد روی صفحه |
| `feature/settings` | تنظیمات + دربارهٔ برنامه و مجوزها |
| `feature/diagnostics` | عیب‌یابی و گزارش |
| `app/src/main/res/values/strings.xml` | همهٔ متن‌های فارسی |
| `app/src/main/assets/LICENSES.txt` | متن کامل مجوزها که داخل اپ خوانده می‌شود |
| `icon/icon-1024.png` | آیکون اصلی اپ |
