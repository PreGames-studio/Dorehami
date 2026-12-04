# انتشار دژبان در کافه‌بازار

## تنظیمات پایدار پروژه

- شناسهٔ بسته: `com.gf2227.dezhban` (پس از انتشار قابل تغییر نیست)
- نسخهٔ فعلی: از `games/dejban/godot/export_presets.cfg` خوانده می‌شود.
- ABI انتشار: `arm64-v8a`؛ بررسی‌های نصب/اجرا روی همین هدف، در صفحات ۴ و ۱۶ KiB انجام می‌شوند.
- APK دیباگ `apk-latest` برای انتشار فروشگاهی استفاده نشود.

## امضای پایدار در GitHub Actions

گردش‌کار `Dejban (Godot) verify` گزینهٔ `store_release` دارد. پس از افزودن این GitHub Actions repository secrets در تنظیمات مخزن، workflow را از شاخهٔ `main` دستی اجرا کنید و فقط `store_release=true` را انتخاب کنید:

| Secret | مقدار |
| --- | --- |
| `DEZH_RELEASE_KEYSTORE_BASE64` | متن Base64 فایل PKCS#12 (`base64 -w0 dezhban-release.p12`) |
| `DEZH_RELEASE_KEYSTORE_PASSWORD` | گذرواژهٔ فایل PKCS#12 |
| `DEZH_RELEASE_KEY_ALIAS` | alias ثبت‌شده در فایل کلید |
| `DEZH_RELEASE_KEY_PASSWORD` | گذرواژهٔ کلید/alias |

Workflow باید ساخت Godot release، تطبیق SHA-256 گواهی APK با گواهی keystore، بررسی محتوا و هم‌ترازی ۱۶ KiB، نصب و اجرای ARM64 و آزمون تغییر پیکربندی را با موفقیت تمام کند. فقط در پایان، APK امضاشده را در GitHub Release با تگ `bazaar-release` قرار می‌دهد:

`https://github.com/PreGames-studio/Dorehami/releases/download/bazaar-release/dezhban.apk`

اگر secretها وجود نداشته باشند یا هر مرحله شکست بخورد، انتشار انجام نمی‌شود. نسخهٔ debug موجود در `apk-latest` دست‌نخورده می‌ماند.

## ارسال در کافه‌بازار

پس از موفقیت کامل workflow، فایل `dezhban.apk` از لینک بالا دریافت و از پنل توسعه‌دهندگان کافه‌بازار بارگذاری شود. تکمیل اطلاعات صفحهٔ بازی، تصاویر/اسکرین‌شات‌ها، رده‌بندی سنی، سیاست حریم خصوصی و ارسال برای بازبینی در پنل انجام می‌شود؛ این کار به حساب توسعه‌دهندهٔ صاحب برنامه نیاز دارد و از این مخزن قابل انجام نیست.

**حفاظت کلید:** فایل keystore و گذرواژه را جداگانه و رمزگذاری‌شده پشتیبان بگیرید. اگر این کلید گم شود، آپدیت همان شناسهٔ بسته با کلید دیگری ممکن نیست. فایل کلید و گذرواژه را commit یا در چت/issue منتشر نکنید.
