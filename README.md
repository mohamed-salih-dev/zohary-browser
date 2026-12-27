# Zohary Browser

متصفح إنترنت لأندرويد — واجهة عربية، تبويبات، تنزيلات داخل التطبيق، مانع إعلانات، وضع فاتح وداكن.

- الحزمة: `com.mohamed.salih.zohary`
- البناء: `gradle assembleRelease` (JDK 17، Android SDK 36)

## ملفات تتعدل من غير إعادة بناء

- `about.json` — نص صفحة «من نحن» وروابط المطور.
- `ads.json` — الإعلانات التي تظهر في الرئيسية فقط (`id, title, body, image, url, cta, active`).
