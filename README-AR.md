# VEXORA — مشروع أندرويد ستوديو كامل

## إيه اللي في الفولدر
- `app/` كود التطبيق كامل (Kotlin + Compose) وملفات الموارد والمانيفست.
- `gradle/` و`gradlew` و`gradlew.bat` — Gradle wrapper، مش محتاج تنزّل Gradle بنفسك.
- `build.gradle.kts` و`settings.gradle.kts` و`gradle.properties` — إعدادات البناء.
- `app/proguard-rules.pro` — قواعد R8 المستخدمة في نسخة الإصدار.

مش موجود في الزيب: مخرجات البناء (`build/`) وكاشات `.gradle` و`.idea`.
موجود في الزيب: `keystore.jks` (مفتاح التوقيع) و`keystore.properties` (فيه الباسورد) — الاتنين مستثنيين في `.gitignore`.

## فتحه في أندرويد ستوديو
1. فك الزيب في فولدر.
2. أندرويد ستوديو ← File ← Open، واختار الفولدر اللي فيه `settings.gradle.kts`.
3. سيب Gradle ينزّل احتياجاته أول مرة (محتاج نت).
4. JDK المطلوب: 17 (Android Studio بيجي بيه).

## البناء
- نسخة تجريبية: زرار Run، أو من الترمنال `./gradlew assembleDebug`.
- نسخة الإصدار: `./gradlew assembleRelease` — بيطلع موقّعة جاهزة، شوف قسم التوقيع تحت.

## التوقيع
التوقيع متظبط جوه المشروع وجاهز: `keystore.properties` في جذر المشروع فيه الباسورد (`storePassword` و`keyPassword`) والاسم المستعار (`keyAlias=zohary`)، و`keystore.jks` جنبه.
يعني `./gradlew assembleRelease` بيطلع APK موقّع على طول من غير أي خطوة زيادة.

`app/build.gradle.kts` بيقرأ بالترتيب: متغيرات البيئة (`ZOHARY_KEYSTORE`، `ZOHARY_STORE_PASSWORD`، `ZOHARY_KEY_PASSWORD`، `ZOHARY_KEY_ALIAS`) ولو مش موجودة يقرأ من `keystore.properties`.
لو الملف ناقص أو الباسورد فاضي، نسخة الإصدار بتطلع غير موقّعة والبناء بينجح عادي.

**تحذير:** `keystore.properties` و`keystore.jks` ممنوع يترفعوا على جيت هب أو أي مستودع عام. الاتنين متسجلين في `.gitignore` خلاص، فمتشيلهمش من هناك.

**مهم:** أي نسخة تنشرها للناس لازم تتوقّع بنفس المفتاح الأصلي، وإلا التطبيق بيرفض يشتغل (حماية إعادة التغليف) والتحديثات بتتكسر.

## إعدادات Supabase
مدمجة في الكود ومش محتاجة خطوة:
- `core/Updates.kt` — عنوان المشروع والمفتاح العام (anon) لجدول التحديثات.
- `core/Ads.kt` — نفس المشروع لجدول الإعلانات المنزلية.
- `core/Sports.kt` — مفتاح API-Football بيتقرأ من صف الإعدادات في نفس المشروع.

المفتاح العام (anon) مخصص للقراءة فقط، وده اللي المفروض يكون في التطبيق. مفتاح الخدمة (service_role) ما ينفعش يتحط في التطبيق أبداً.

## الباكدج
`applicationId = com.mohamed.salih.vexora` — الاسم الظاهر VEXORA.
