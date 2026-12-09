# مترجم لايف — Live Translator AR ⇄ EN ⇄ PT

ترجمة صوت-لصوت لحظية بين **العربي والإنجليزي والبرتغالي**، بموديل
**Gemini 4 Live Translate** (`gemini-4-live-translate`) من Google AI Studio.

Live speech-to-speech translation between Arabic, English and Portuguese,
powered by Gemini 4 Live Translate via the Gemini Live API.

---

## 🇪🇬 بالعربي

### بيعمل إيه؟
- **اختار الزوج مرة واحدة** من الشاشة الرئيسية: عربي ⇄ برتغالي،
  عربي ⇄ إنجليزي، أو إنجليزي ⇄ برتغالي.
- بعد كده **مفيش زرار اتجاه قبل كل جملة**: التطبيق بيكتشف لوحده
  مين بيتكلم بأنهي لغة من الاتنين وبيترجم للغة التانية.
  (التنفيذ: جلستين Live شغالين مع بعض على نفس الميك، واحدة لكل لغة هدف —
  الجلسة اللي لغتها مطابقة للكلام بتسكت، والتانية هي اللي بتترجم.)
- الترجمة بتطلع **صوت عالي من سماعة الموبايل (speakerphone)** عشان اللي
  قدامك يسمعها من بعيد، وكمان بتظهر كتابة: النص الأصلي + الترجمة.
- سجل محادثة على جهازك بس، ومؤشر مستوى الميك، وعدّاد وقت الجلسة،
  وإعادة اتصال تلقائية قبل ما الجلسة تكمل 10 دقايق (حد جلسات الـ Live).
- لغة التطبيق نفسه بتتغير من الإعدادات: عربي / English / Português
  (الافتراضي عربي). البرتغالي برازيلية `pt-BR` (الافتراضي) أو أوروبية `pt-PT`.

### تنزيل التطبيق (من غير Android Studio)
1. افتح الريبو: https://github.com/iammagdy/live-translator ← تبويب **Actions**.
2. اختار آخر تشغيل **Build debug APK** ناجح (علامة ✅ خضرا).
3. انزل لتحت لقسم **Artifacts** ← حمّل **live-translator-debug-apk**.
4. فك الضغط، ثبّت ملف الـ APK على موبايلك
   (ممكن الموبايل يسألك: اسمح بالتثبيت من المتصفح/مدير الملفات — وافق).
5. افتح التطبيق ← **الإعدادات (⚙️)** ← حط مفتاح API ← **حفظ**.

### المفتاح — مهم جداً
- هاته من: [aistudio.google.com](https://aistudio.google.com) ← **Get API key**.
- المفتاح **بيتخزن مشفّر على موبايلك بس** (EncryptedSharedPreferences).
- **المفتاح مش موجود في الكود خالص**، ومينفعش يتبعت في شات أو يتحط في git.
- لو هتنشر التطبيق لناس تانية بعدين، لازم وسيط سيرفر يطلع تصريح مؤقت —
  النسخة دي للاستخدام الشخصي.

### الاستخدام في محادثة
1. حط الموبايل بينك وبين اللي قدامك وعلّي الصوت.
2. اختار الزوج مرة واحدة (مثلاً عربي ⇄ برتغالي).
3. دوس الميك 🎙️ واتكلم عادي بأي لغة من الاتنين — الترجمة بتطلع صوت وكتابة،
   ولما التاني يرد بلغته، الترجمة بترجع للاتجاه التاني لوحدها.

### الحدود (بصراحة)
- محتاج **إنترنت** — مفيش ترجمة أوفلاين.
- العربي اللي بيطلع **عربي فصيح واضح**، مش مصري بالظبط.
- الجلسة بتتجدد لوحدها قبل 10 دقايق؛ ممكن تحس بوقفة ثانية.
- لو اتنين بيتكلموا فوق بعض، الترجمة ممكن تتلخبط، وممكن الجلستين
  يتكلموا فوق بعض ثانية.
- الباقة المجانية للتجربة؛ بعدها التكلفة التقريبية حوالي **1.10 دولار/ساعة**
  للاتجاه الواحد (مش سعر رسمي مؤكد — راجع صفحة أسعار Google).
  ملحوظة: الزوج بيفتح جلستين، فالتكلفة بتتحسب على الاتنين.
- التطبيق بيقف لما يخرج من الشاشة (مفيش ترجمة في الخلفية في v1).

### جرّب قبل الـ APK — نسخة الويب
`web-prototype/index.html` — صفحة واحدة للموبايل بنفس الموديل ونفس تصميم
الجلستين والكشف التلقائي. افتحها من متصفح الموبايل
(أو شغّل `python3 -m http.server` في مجلدها)، حط المفتاح في الصفحة
(بيتخزن في متصفحك بس — localStorage)، واختار الزوج ودوس الميك.

### البناء محلياً
```bash
# محتاج JDK 17 + Android SDK (API 35)
./gradlew assembleDebug
# الـ APK هيطلع في: app/build/outputs/apk/debug/app-debug.apk
```

### بنية المشروع
```
app/src/main/java/app/wisecloud/livetranslate/
  MainActivity.kt            # الشاشتين: الرئيسية + الإعدادات
  LiveTranslateViewModel.kt  # جلستين متوازيتين، كشف تلقائي، سبيكرفون، تايمر
  GeminiLiveClient.kt        # WebSocket للـ Live API + TranslationConfig
  AudioEngine.kt             # ميك 16kHz PCM + تشغيل 24kHz PCM بصوت كامل
  SettingsStore.kt           # المفتاح مشفّر + لغة التطبيق + نوع البرتغالي
  HistoryStore.kt            # سجل المحادثة على الجهاز
  Models.kt                  # اللغات + الأزواج + رسائل المحادثة
  ui/Strings.kt ui/Theme.kt ui/MainScreen.kt ui/SettingsScreen.kt
.github/workflows/build-apk.yml   # بيبني الـ APK على كل push
web-prototype/index.html          # نسخة ويب للتجربة السريعة
```

---

## 🇬🇧 English

Live Arabic ↔ English ↔ Portuguese speech-to-speech translation with
Gemini 4 Live Translate (`gemini-4-live-translate`).

**How it works:** pick the pair once (AR↔PT, AR↔EN or EN↔PT). No direction
button per sentence — the app runs two parallel Live sessions on the same
mic stream, one per target language; the session whose target matches the
spoken language stays silent (echo off), so only the other one speaks.
Translation plays **out loud on speakerphone** at full volume, and both
transcripts show as text. App UI switches between Arabic / English /
Portuguese in Settings (default Arabic); Portuguese is Brazilian `pt-BR`
by default, European `pt-PT` as an option.

**Get the APK:** https://github.com/iammagdy/live-translator → **Actions**
tab → latest green **Build debug APK** run → **Artifacts** →
`live-translator-debug-apk` → unzip, install, open **Settings (⚙️)** and
paste your Google AI Studio key (from aistudio.google.com → Get API key).

**Key rule:** the key is typed once, on your own phone, and stored encrypted
on-device (EncryptedSharedPreferences). It is never in the code, never in git,
never in chat. This v1 is for personal use; a public release needs a server
proxy issuing short-lived tokens.

**Limits:** needs internet; Arabic output is clear Modern Standard Arabic
(not Egyptian dialect); sessions silently reconnect before ~10 min; talking
over each other degrades translation; after the free tier, roughly
$1.10/hour per direction (approx., check Google's pricing page) — a pair
runs two sessions, so it counts for both; v1 stops when the app leaves the
foreground.

**Web prototype:** `web-prototype/index.html` — same model and same
dual-session auto-detect design in the mobile browser. Key stays in your
browser (localStorage) only.

**Build locally:** JDK 17 + Android SDK (API 35), then
`./gradlew assembleDebug`.

---

## Push commands (repo already exists, empty)

Repo: https://github.com/iammagdy/live-translator — public, empty.
From this folder (one commit, then push):

```bash
cd ~/workspace/live-translator-android
git init -b main
git add -A
git commit -m "Live Translator v1: Android app (AR/EN/PT auto-detect, Gemini 4 Live Translate) + Actions APK build + web prototype"
git remote add origin https://github.com/iammagdy/live-translator.git
git push -u origin main
```

After the push, the Actions workflow builds the APK automatically —
check the **Actions** tab, then download the artifact as above.
