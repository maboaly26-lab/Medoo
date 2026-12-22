# تطبيق Medoo (Android Kotlin + Jetpack Compose)

تطبيق أندرويد مبني بـ **Kotlin** و**Jetpack Compose** و**Material 3** بواجهة عربية كاملة (`RTL`) لإدارة الراوتر والشبكة المنزلية محليًا، مع ميزة **التحديث عن بُعد (Remote OTA Updates)**.

## رابط المستودع والتحديثات المباشر
- المستودع: `https://github.com/maboaly26-lab/Medoo`
- أحدث إصدار (GitHub Releases): `https://github.com/maboaly26-lab/Medoo/releases/latest`
- رابط ملف `update.json` المباشر: `https://raw.githubusercontent.com/maboaly26-lab/Medoo/main/update.json`

## بناء ملف APK
1. باستخدام الطرفية:
   ```bash
   ./gradlew assembleRelease -PMEDOO_UPDATE_URL=https://github.com/maboaly26-lab/Medoo
   ```
   سيظهر ملف الـ APK الموقّع في:
   `app/build/outputs/apk/release/app-release.apk`
2. أو عبر **Android Studio**: افتح المجلد `Medoo` واختر **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## ميزة التحديث عن بُعد (Remote Updates)
التطبيق مضبوط افتراضيًا على رابط المستودع `https://github.com/maboaly26-lab/Medoo` ويفحص التحديثات تلقائيًا عند فتح التطبيق عبر **HTTPS فقط**.

### طريقة نشر تحديث جديد (مثل `v1.1.0`)
1. عدّل `versionCode` (مثلًا إلى `2`) و`versionName` (مثلًا إلى `"1.1.0"`) في `app/build.gradle.kts`.
2. ابنِ ملف APK الجديد **بنفس مفتاح التوقيع (`signing/medoo-release.jks`)**.
3. أنشئ **GitHub Release** جديد على `maboaly26-lab/Medoo` بوسم مثل `v1.1.0` وأرفق ملف الـ APK الجديد (`Medoo-v1.1.0.apk`).
   - اختياريًا أضف `<!-- versionCode: 2 -->` في وصف الإصدار لمقارنة رقم الإصدار بدقة، و`[mandatory]` إذا كان التحديث إجباريًا.
4. (اختياري) حدّث ملف `update.json` في المستودع بنفس القيم الجديدة وبصمة `sha256` للـ APK.

> **ملاحظة مهمة حول التوقيع (Keystore):**
> لتثبيت أي تحديث فوق الإصدار الحالي بدون حذف التطبيق، يجب توقيع كل الإصدارات القادمة بنفس ملف `signing/medoo-release.jks` وبياناته الموجودة في `keystore.properties`. احتفظ بنسخة احتياطية آمنة منهما ولا ترفعهما إلى GitHub.

## هيكل المشروع
- `updater/` — محرك التحديثات عن بُعد (`UpdateManager`, `UpdateModels`, `UpdatePreferences`).
- `ui/screens/UpdateDialog.kt` — نافذة التحديث وشريط التحميل وطلب إذن التثبيت.
- `drivers/` — محولات الراوترات (`MockRouterDriver`, `HuaweiDN8245VDriver`, `ZteH188ADriver`).
- `network/` — اكتشاف الـ Gateway وعميل HTTP المحلي (`LocalHttpClient`) وقاعدة بيانات OUI.
- `security/CredentialStore.kt` — تشفير بيانات الدخول عبر `Android Keystore`.
