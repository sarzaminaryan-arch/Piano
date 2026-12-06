# piano_laxpartem — اپ اندروید آموزش پیانو (نسخهٔ ۰٫۲٫۰)

اپ اندروید آموزش پیانو برای Yamaha P-145 (اتصال با کابل USB)، فارسی و راست‌به‌چپ، بدون اینترنت و بدون تبلیغات.
توسعه‌دهنده: mohamadrezalak

> این مخزن حالا خودِ پروژه است، نه فایل ZIP. کد در `app/` است و ساخت با Gradle wrapper انجام می‌شود.

## چطور APK بگیرم؟ (از طریق گیت‌هاب)

1. هر تغییری را Commit کنید (یا در تب **Actions** گزینهٔ **Run workflow** را بزنید).
2. ساخت خودکار شروع می‌شود (حدود ۵ تا ۱۰ دقیقه). علامت سبز یعنی موفق بود.
3. روی همان اجرا (نام آن «Build APK») کلیک کنید و پایین صفحه، بخش **Artifacts**، فایل
   **piano_laxpartem-debug-apk** را دانلود کنید.
4. فایل دانلودشده یک ZIP است؛ از حالت فشرده خارج کنید. داخلش `app-debug.apk` است. آن را به گوشی
   بفرستید و نصب کنید (اجازهٔ «نصب از منبع ناشناس» را باید یک بار بدهید).

اگر ساخت قرمز شد: روی اجرای قرمز بروید، بخش «Unit tests» یا «Build debug APK» را باز کنید، متن خطا را
کپی کنید و بفرستید.

## ساخت روی کامپیوتر

پیش‌نیاز: JDK 17 و Android SDK (compileSdk 34).

```bash
./gradlew testDebugUnitTest   # تست‌های واحد (بدون نیاز به گوشی)
./gradlew assembleDebug       # ساخت APK در app/build/outputs/apk/debug/
```

نسخهٔ Gradle از `gradle/wrapper/gradle-wrapper.properties` می‌آید (8.9) و نسخهٔ کتابخانه‌ها از
`gradle/libs.versions.toml` — برای به‌روزرسانی، فقط همان فایل‌ها را عوض کنید.

## ساختار پروژه

همهٔ کد داخل `app/src/main/java/com/mohamadrezalak/pianolaxpartem/` است:

| پوشه | کار | وضعیت |
|---|---|---|
| `core/` | اجزای مشترک: منو و مسیرها، تم و فونت، ثبت خطا و کرش، تست سلامت | ✅ |
| `feature/home` | صفحهٔ اصلی | ✅ |
| `feature/piano` | اتصال به پیانو (MIDI USB/بلوتوث)، انتخاب هوشمند دستگاه، پدال، نت‌های ورودی، کیبورد روی صفحه | ✅ |
| `feature/diagnostics` | عیب‌یابی: اطلاعات گوشی، گزارش، کپی گزارش، تست سلامت | ✅ |
| `feature/settings` | تنظیمات: تم و نمایش نام نت‌ها | ✅ |
| `feature/theory` | نام‌گذاری نت‌ها (دو ر می / C D E) | 🟡 کتابخانه آماده، صفحه در نوبت |
| `feature/audio` | صدا و میکروفون | ⬜ نوبت بعد |
| `feature/storage` | ذخیرهٔ داده | ⬜ |
| `feature/learning` | یادگیری | ⬜ |
| `feature/songtutor` | آهنگ‌آموز | ⬜ |
| `feature/coach` | مربی مهارت | ⬜ |
| `feature/studio` | استودیو و ضبط | ⬜ |

هر بخش یک «ماژول» (`...Module.kt`) دارد و در `core/navigation/FeatureRegistry.kt` ثبت شده است.
برای ساختن یک بخش، فقط ماژول همان بخش را عوض می‌کنند؛ بقیهٔ اپ دست نمی‌خورد.

متن‌های فارسی در `app/src/main/res/values/strings.xml` هستند.

## تست‌ها

`app/src/test/` — تست‌های واحد که روی کامپیوتر و در CI اجرا می‌شوند:

- `MidiParserTest` — خواندن MIDI: running status، Active Sensing یاماها، SysEx، پدال، پیام‌های تقسیم‌شده
- `NoteInputHubTest` — مسیر مشترک نت‌ها، پدال، همه‌نت‌خاموش
- `PianoDeviceSelectorTest` — انتخاب دستگاه درست وقتی چند دستگاه MIDI وصل است
- `NoteNamingTest` — نام‌گذاری نت‌ها و اکتاو (C4 = 60)

## فونت

فونت وزیرمتن (Vazirmatn) با مجوز SIL OFL داخل اپ قرار دارد. متن مجوز در پوشهٔ `licenses/` است.

## حریم خصوصی

اپ هیچ مجوز اینترنتی ندارد؛ هیچ داده‌ای از گوشی خارج نمی‌شود. گزارش‌های خطا فقط در حافظهٔ خصوصی اپ
(`files/diagnostics/app_log.txt`) ذخیره می‌شوند و با دکمهٔ «کپی گزارش» در دسترس شما هستند.
