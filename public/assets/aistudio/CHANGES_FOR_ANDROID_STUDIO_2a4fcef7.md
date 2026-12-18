# Clash of DZ: ملخص كل التعديلات (Handoff)

مشروع Android (Kotlin + Jetpack Compose + Firebase/Firestore): لعبة دفاع عن القلعة بتراث جزائري.
المستودع: https://github.com/TgHicham16/Clash-Of-Dz
القاعدة: آخر commit عند التعديل = `1ab5432` (anti-cheat + admin panel). كل التعديلات التالية موجودة في الباتش `clash-of-dz-balance-and-fixes.patch` (22 ملفًا).

> **مهم:** التعديلات على المحرك (`game/*`) اتختبرت بمحاكاة حقيقية بدون واجهة. أما كود Android/Compose/Firebase **ما تبنيش ولا اتجرّب** (ما فيش Android SDK وقت الكتابة). المطلوب أولًا: Build، وإصلاح أي خطأ compile، ثم تجربة على جهاز.

---

## 1) التوازن (Balance)

**المشكلة:** اللعبة كانت سهلة جدًا. بوت بـ 3 أبراج بلا ترقية كان يربح 3 نجوم في كل الخرائط، وبرجين كانوا يكفوا لربح بعض الخرائط.

**الملفات:** `game/engine/GameEngine.kt` و `game/maps/AlgerianMaps.kt`

| الإعداد | قبل | بعد |
|---|---|---|
| توليد الطاقة العادي | واحد كل 1.65 ثانية | واحد كل 2.0 ثانية |
| توليد الطاقة (آخر 30 ثانية) | واحد كل 0.85 ثانية | واحد كل 0.95 ثانية |
| فاصل ظهور الأعداء (بالمراحل) | 2.85 / 2.45 / 1.95 / 1.45 ثانية | 2.20 / 1.80 / 1.40 / 1.05 ثانية |

`enemyHpMultiplier` لكل خريطة:

| الخريطة | قبل | بعد |
|---|---|---|
| casbah | 1.0 | 1.6 |
| constantine | 1.08 | 1.5 |
| timgad | 1.14 | 2.2 |
| tassili | 1.12 | 2.7 |
| djurdjura | 1.22 | 3.0 |

**نتائج المحاكاة بعد التعديل** (محرك حقيقي + بوتات بمستويات مختلفة):
- لاعب كسول (3 أبراج بلا ترقية): يربح casbah بنجمتين، ويخسر الباقي.
- لاعب عادي/ماهر بكروت مستوى 1: يربح الكل، لكن بـ 2 نجوم في الخرائط المتأخرة (لاعب عادي على djurdjura: نجمة واحدة).
- لاعب بكروت مستوى 3 فما فوق: 3 نجوم في كل الخرائط. يعني تطوير الكروت صار له أثر.

الأرقام من بوتات بسيطة وليس من لاعبين حقيقيين، فتحتاج ضبط بعد التجربة.

## 2) إصلاح الأخطاء

| الملف | التعديل |
|---|---|
| `ui/battle/BattleScreen.kt` | إيقاف تلقائي للمعركة عند `ON_PAUSE` عبر `LifecycleEventObserver` و `LocalLifecycleOwner`. قبل كان اللعب يكمل والتطبيق في الخلفية. |
| `viewmodel/BattleViewModel.kt` | حلقة 60Hz لا تعمل نسخ للحالة (`continue`) لما المعركة غير `RUNNING`. توفير CPU/بطارية. |
| `game/model/GameModels.kt` + `GameEngine.kt` | حقل جديد `EnemyEntity.slowFactor` (افتراضي 0.55). التبطيء كان ثابتًا 0.55 وتجاهل `DefenseType.slowFactor`. الآن يُستعمل، والسلوك الحالي لم يتغير. |

## 3) وضع الصيانة (Maintenance Mode)

**ملفات جديدة** في `feature/maintenance/`:
- `MaintenanceConfig.kt`: نموذج الحالة (`enabled` + رسائل مخصصة لكل لغة).
- `MaintenanceRepository.kt`:
  - `observe()`: يراقب الوثيقة `appConfig/status`. **Fail-open**: عند فشل القراءة لا يُقفل اللاعبون ويعاد المحاولة كل 30 ثانية.
  - `setEnabled(enabled)`: كتابة بـ `SetOptions.merge()` (للمالك فقط).
- `MaintenanceScreen.kt`:
  - `MaintenanceGate(language, content)`: يغلف التطبيق. إذا الصيانة مفعّلة يعرض `MaintenanceScreen`، **إلا للمالك** (`hichambarkat04@gmail.com` بإيميل موثّق) حتى لا ينقفل خارج التطبيق.
  - `MaintenanceScreen`: شاشة اعتذار بأربع لغات (AR/EN/FR/ES) مع إمكانية نص مخصص من Firestore.
- `MaintenanceAdminCard.kt`: بطاقة بمفتاح (Switch) + نافذة تأكيد، للمالك فقط.

**ملفات معدّلة:**
- `MainActivity.kt`: `ClashOfDzRoot(...)` صار داخل `MaintenanceGate(language = appLanguage) { ... }`.
- `ui/admin/AdminControlPanelScreen.kt`: في تبويب `AdminSubTab.BOT` أُضيف `if (adminViewModel.isOwner) { item { MaintenanceAdminCard() } }`.
- `firestore.rules`: دالة `isValidMaintenanceStatus` و `match /appConfig/{docId}`:
  - القراءة (`get`) للجميع حتى بدون تسجيل دخول، لكن للوثيقة `status` فقط.
  - الكتابة `isOwnerAccount()` فقط مع تحقق من الشكل: حقول `enabled`/`updatedAt`/`updatedByEmail` مطلوبة، رسائل أقل من 300 حرف، ولا حقول زائدة.
  - لا `list` ولا `delete`.
- `firestore.test.js`: اختبار جديد (قراءة عامة، كتابة للمالك فقط، رفض انتحال الإيميل والحقول الزائدة والرسالة الطويلة). **ما اتشغّلش** (يحتاج emulator).

وثيقة Firestore المطلوبة: `appConfig/status` = `{ enabled: bool, updatedAt: timestamp, updatedByEmail: string, message_ar?, message_en?, message_fr?, message_es? }`.

## 4) الدردشة (أساس فقط، غير مفعّلة)

في `feature/chat/` و `core/config/`:
- `ChatModels.kt`: `ChatMessage`، `ChatRooms.GLOBAL`، `RejectReason`، `ModerationResult`.
- `ChatModeration.kt`: Kotlin صافي. يفحص الفراغ والطول (200) والسرعة (1.5 ثانية) والروابط والكلمات الممنوعة. **اتختبر** (9 اختبارات نجحت).
- `ChatRepository.kt`: واجهة (`observeMessages` و `send`). ما فيه تنفيذ بعد.
- `core/config/FeatureFlags.kt`: `CHAT_ENABLED = false`.
- مسودة قواعد Firestore للدردشة موجودة في `docs/ARCHITECTURE.md` (**غير منشورة**).

## 5) الأمان

- `.gitignore`: منع `.env.*` (مع استثناء `.env.example`) و `google-services.json` و `*.jks` و `*.keystore` و `keystore.properties` و `service-account*.json` و `*-adminsdk-*.json` و `secrets.properties`.
- `res/xml/backup_rules.xml` و `data_extraction_rules.xml`: استثناء كل البيانات المحلية (sharedpref/file/database) من النسخ الاحتياطي ونقل الجهاز. مفاتيح Keystore ما تنتقلش أصلًا.
- `AndroidManifest.xml`: `android:usesCleartextTraffic="false"`.
- فحص المستودع: ما لقيتش مفاتيح أو أسرار مكشوفة.
- التشفير الموجود أصلًا (`security/SecureVault.kt`): AES-256-GCM عبر Android Keystore، ولم أغيّره.

## 6) الوثائق

- `docs/ARCHITECTURE.md`: خريطة المجلدات، طريقة تشغيل الصيانة، خطوات تفعيل الدردشة لاحقًا، قائمة الأمان والحدود المعروفة.

---

## ما يجب التحقق منه عند الـ Build

1. `BattleScreen.kt`: استيراد `androidx.lifecycle.compose.LocalLifecycleOwner` (متوفر في lifecycle-runtime-compose 2.8.7 الموجود في المشروع).
2. `MaintenanceRepository.kt`: `retryWhen` و `snapshots()` و `SetOptions` و `await`.
3. `MaintenanceScreen.kt`: `AdminRepository.OWNER_EMAIL` و `FirebaseUser?.isVerifiedOwner()` و `AuthStateListener`.
4. `MaintenanceAdminCard.kt`: الدالة المحلية `setMaintenance` داخل الـ Composable.
5. تجربة فعلية: تفعيل الصيانة من حساب المالك، وتأكد أن لاعبًا آخر يرى شاشة الاعتذار وأن المالك يبقى يدخل.
6. بعد تعديل `firestore.rules`: نشرها من Firebase Console (Rules، ثم Publish) أو `firebase deploy --only firestore:rules`.

## مشاكل معروفة (لم تُعالج)

- **الهزيمة لا تُسجَّل:** `onBattleFinished` يُستدعى عند الفوز فقط. كود المكافأة الصغيرة للهزيمة في `calculateRewards()` و `recordBattleResult()` لا يُنفَّذ، والقتلى في الهزائم لا يدخلون المهام اليومية. القرار: هل يتسجل؟
- **المكافآت تُحسب في التطبيق:** القواعد تحدّ كل كتابة (+500 ذهب، +60 جوهرة) لكن لا تحدّ عدد الكتابات. الحل الجذري: Cloud Function تتحقق من المعركة.
- **`isMinifyEnabled = false`:** تفعيله يحتاج ProGuard rules لنماذج Firestore (`PlayerProfile` إلخ) وتجربة كاملة.
- **ViewModels المعارك:** `BattleViewModel` يبقى حيًا مرتبطًا بالـ Activity بعد الخروج من المعركة (مفتاح لكل جلسة). الحلقة صارت خفيفة، لكن الأفضل تنظيفه.

## أفكار قادمة (اقتراح)

لوحة ترتيب بالولايات، إعادة معركة قابلة للمشاركة (المحرك يعتمد أوامر `GameCommand` فالتسجيل سهل)، أحداث موسمية، اختيار ترقية من 3 بين الموجات، عشائر مع دردشة.
