# مجوزها و امضاها (Licenses & Signing) — piano-145B-parmis

اپ **piano-145B-parmis** (توسعه‌دهنده: **mohamadrezalak**) — هدیه‌ای برای دخترم ❤️

## ۱) مجوز خود اپ

| مورد | مقدار |
|---|---|
| نام اپ | `piano-145B-parmis` |
| شناسهٔ بسته (package) | `com.mohamadrezalak.piano145bparmis` |
| سازنده / دارندهٔ حق نشر | mohamadrezalak |
| مجوز | **Apache License 2.0** (متن کامل در فایل `LICENSE`) |
| حق نشر | © 2026 mohamadrezalak |

استفاده برای خود و خانواده آزاد است؛ توزیع مجدد باید با حفظ همین فایل‌های مجوز و اعلان (NOTICE) باشد.

## ۲) مجوز کتابخانه‌ها و دارایی‌های شخص ثالث

| جزء | نسخه | مجوز |
|---|---|---|
| AndroidX Core KTX | 1.13.1 | Apache License 2.0 |
| AndroidX Activity Compose | 1.9.1 | Apache License 2.0 |
| AndroidX Lifecycle (runtime, runtime-compose) | 2.8.4 | Apache License 2.0 |
| AndroidX Navigation Compose | 2.7.7 | Apache License 2.0 |
| Jetpack Compose (BOM 2024.06.00: ui, foundation, material3, material-icons) | 2024.06.00 | Apache License 2.0 |
| Kotlin Standard Library | 1.9.x | Apache License 2.0 |
| kotlinx.coroutines (android) | 1.8.1 | Apache License 2.0 |
| فونت وزیرمتن (Vazirmatn) | 33.x | SIL Open Font License 1.1 |

متن کامل مجوز فونت: `licenses/Vazirmatn-OFL.txt`
متن کامل مجوز Apache 2.0: `licenses/Apache-2.0.txt` و `LICENSE`
متن ترکیبی که داخل خود اپ هم خوانده می‌شود: `app/src/main/assets/LICENSES.txt`

## ۳) امضای دیجیتال اپ (Signing)

APK با یک کلید ثابت امضا می‌شود تا نسخه‌های بعدی روی همین نسخه نصب (به‌روزرسانی) شوند.

| مورد | مقدار |
|---|---|
| فایل کلید | `release-keystore.jks` (JKS) |
| Alias | `piano145bparmis` |
| گذرواژهٔ مخزن | `piano145bparmis` |
| گذرواژهٔ کلید | `piano145bparmis` |
| الگوریتم کلید | RSA 2048 |
| الگوریتم امضا | SHA256withRSA |
| اثر انگشت گواهی (SHA-1) | `D66C7E7E0A069A5CDF1F3FF87364C58743E0FAC4` |
| اثر انگشت گواهی (SHA-256) | `D08F5ADAEE5C7473234472E935C133387A950FA5CCFFFE7D8D0EF91602C33FB9` |
| اعتبار گواهی | ۳۰ سال |
| Scheme امضا | v1 (JAR) + v2 + v3 (توسط AGP) |

> نکته: گذرواژه‌ها در فایل `app/build.gradle.kts` و همین‌جا نوشته شده‌اند تا هر بار ساخت، امضا یکسان بماند.
> اگر روزی خواستید همین اپ را در Google Play بگذارید، همین کلید را نگه دارید و از نسخهٔ AAB استفاده کنید.

## ۴) سازگاری

- کمینه: اندروید ۷ (API 24)
- بیشینه/هدف: اندروید ۱۴ (API 34)
- معماری: بدون کد بومی، پس روی `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` نصب می‌شود.
- بدون مجوز اینترنت؛ هیچ داده‌ای از گوشی خارج نمی‌شود.

## ۵) حریم خصوصی

اپ هیچ مجوز خطرناکی (اینترنت، دوربین، مخاطبین، موقعیت، حافظه) درخواست نمی‌کند. تنها ویژگی‌های اختیاری MIDI/USB Host اعلام شده‌اند و اجباری نیستند.
