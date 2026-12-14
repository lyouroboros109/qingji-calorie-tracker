# 轻记 (Qingji Calorie Tracker)

[中文说明](#中文说明) | [English](#english)

A lightweight, **privacy-first, offline-capable** native Android food calorie, nutrition, hydration, exercise, body metric, and intermittent fasting tracker built with **Kotlin + Jetpack Compose + Room**, featuring **BYOK (Bring Your Own Key)** multimodal AI meal photo & text recognition — with **zero accounts, zero ads, zero tracking, and zero cloud lock-in**.

---

<a name="english"></a>
## English

### Why Qingji?
Most calorie tracking apps are bloated with mandatory logins, paywalls, social feeds, ads, and cloud-only food databases. **Qingji** keeps everything on your device:
- **100% Local Data**: All meals, water intake, steps/exercises, fasting timers, body measurements, and custom foods stay in a local Room SQLite database with one-tap local JSON backup & restore.
- **BYOK Multimodal AI Meal Logging**: Connect your own OpenAI-compatible (Zhipu GLM-4V, Qwen-VL, OpenRouter, OneAPI/NewAPI relays, etc.) or native Google Gemini API key — with **automatic `/models` discovery**, searchable vision-model picker, photo cropping, nutrition-label scanning, one-sentence text meal parsing, and one-sentence AI revision.
- **Built-in Offline Chinese Food Database**: Ships with **1,707** Chinese ingredients & everyday dishes derived from *China Food Composition Tables (6th Edition)* (`assets/cn_food_db.json`), plus a customizable food dictionary, natural portion units (small/standard/large bowl, half/full plate, palm, fist, cup, spoon), and a visual portion-weight reference guide.
- **Complete Daily Health Essentials**:
  - Daily calorie & macro (carbs / protein / fat) dashboard with 7-day mini progress rings and visual equivalent food stacks (rice bowls, milk tea, burgers, steamed buns)
  - Visual hydration tracker + local WorkManager meal & daytime water reminders
  - 19 MET-based dynamic exercise presets + hardware step counter & step goal progress bar
  - Intermittent fasting timer (14:10 / 16:8 / 18:6 / 20:4 / custom), retroactive start-time editing, and 4-stage metabolic science indicator
  - Body weight, optional body fat %, circumference tracking, BMI classification (WS/T 428-2013), and goal ETA estimation
  - Light & Dark dual theme + built-in GitHub Releases self-updater

### Tech Stack
- **Language & UI**: Kotlin 2.1, Jetpack Compose (Material 3, Canvas custom gauges & hydration vessel)
- **Persistence**: Room 2.6 (with explicit schema migrations), Jetpack DataStore Preferences
- **Camera & Media**: CameraX 1.4, Coil 2.7, EXIF-aware cropping & compression
- **Networking & Background**: OkHttp 4.12, Kotlinx Serialization, WorkManager 2.10
- **Testing**: JUnit 4, Kotlinx Coroutines Test, OkHttp MockWebServer (60+ unit tests)

### Build from Source
Requirements: **JDK 17** and **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Prebuilt APKs are also available on the [GitHub Releases](https://github.com/lyouroboros109/qingji-calorie-tracker/releases) page.

---

<a name="中文说明"></a>
## 中文说明

**「轻记」** 是一款**极简、隐私优先、零广告、零账号**的原生 Android 饮食热量与健康记录应用（Kotlin + Jetpack Compose），支持离线查询中国食物库、自带 API Key 拍照/文字 AI 识餐、轻断食计时与体重围度记录。

### 核心特性
- **离线中国食物库（1,707 种）+ 自定义词典**：内置基于《中国食物成分表（第 6 版）》整理的食材与常见中餐家常菜，支持分类筛选、自然份量单位（小碗/标准碗/大碗/半盘/一盘/一掌心/杯/勺/克）、自定义饭碗克重与「不知道多重？」估重图鉴。
- **自带 Key（BYOK）多模态 AI 识餐**：支持拍照裁剪识别餐盘或包装营养成分表、一句话纯文字记餐、识别后一句话纠偏；兼容智谱 GLM-4V、通义千问 VL、Google Gemini 以及各类 OpenAI/Gemini 第三方中转站，并支持**一键自动拉取模型列表**与视觉模型筛选。
- **日常健康闭环**：
  - 首页热量仪表盘 + 7 天微圆环打卡条 + 三大营养素进度 + 等效食物（米饭/奶茶/汉堡/馒头）可视化堆叠
  - 可视化饮水记录 + 纯本地三餐与喝水定时提醒（WorkManager，无常驻后台）
  - 19 项常见运动 MET 动态消耗计算 + 手机硬件计步器同步与步数目标条
  - 轻断食计时（14:10 / 16:8 / 18:6 / 20:4 / 自定义）、补改开始时间与 4 阶段代谢提示
  - 体重、选填体脂率、身体围度趋势、中国成人 BMI 分级与预计达标日期
- **数据完全归你所有**：所有记录仅存本机 Room 数据库，支持本地 JSON 导出与恢复（备份文件自动排除所有 API Key 与 Token）；支持浅色/暗夜双主题与 GitHub Release 应用内一键更新。

### 下载与编译
- 直接安装：前往 [Releases 页面](https://github.com/lyouroboros109/qingji-calorie-tracker/releases) 下载最新 APK。
- 源码编译（需 JDK 17 + Android SDK 35）：
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```

### License
Licensed under the [MIT License](LICENSE).
