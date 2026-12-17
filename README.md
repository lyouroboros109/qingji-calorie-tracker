# 轻记 (Qingji Calorie Tracker)

[中文说明](#中文说明) | [English](#english)

Qingji is a native Android diary for food, calories, and daily health, built with **Kotlin, Jetpack Compose, and Room**. No Qingji account or API key is needed for offline food lookup or manual logging. Online AI is optional and requires your own compatible API configuration; Qingji does not bundle a key or a hosted AI service.

---

<a name="english"></a>
## English

### Why Qingji?
Qingji has no ads or mandatory sign-in. The main features are:
- **Local records and backups**: Health records and custom foods are saved on your device. Local JSON backups exclude API keys and update tokens. When you choose online AI, Qingji sends the selected photo or text to the configured provider; that provider handles the request under its own policies.
- **Optional AI meal logging**: Configure a compatible OpenAI-format or Gemini API endpoint, model, and your own key. Photo and label recognition require an image-capable model. Model discovery is available when supported by the endpoint. You can store multiple profiles, choose a default, and retry a failed photo with another configured model.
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

Get the [stable APK](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/latest) or browse [all releases, including betas](https://github.com/lyouroboros109/qingji-calorie-tracker/releases). In-app beta updates are opt-in. Checking updates in this public repository does not require a GitHub token.

---

<a name="中文说明"></a>
## 中文说明

**「轻记」** 是一款无广告、不用注册的原生 Android 饮食热量与健康记录 App。离线查食物、手动记餐、记水、体重和轻断食都不用配置 AI。联网 AI 识餐可按需开启，App 不内置 API Key，也不提供默认的在线模型服务。

### 核心特性
- **离线中国食物库（1,707 种）+ 自定义词典**：内置基于《中国食物成分表（第 6 版）》整理的食材与常见中餐家常菜，支持分类筛选、自然份量单位（小碗/标准碗/大碗/半盘/一盘/一掌心/杯/勺/克）、自定义饭碗克重与「不知道多重？」估重图鉴。
- **可选的联网 AI 识餐**：在「我的 → 设置 → AI 识餐」填写自己的接口地址、模型和 API Key。支持 OpenAI 兼容接口和 Gemini 接口；拍照、营养标签识别和按餐照重估需要支持图片输入的模型。可保存多套配置、指定默认模型，识别失败时可以换已配置的模型重试。接口开放模型列表时可拉取列表。没有配置也可查库或手填。
- **日常健康闭环**：
  - 首页热量仪表盘 + 7 天微圆环打卡条 + 三大营养素进度 + 等效食物（米饭/奶茶/汉堡/馒头）可视化堆叠
  - 可视化饮水记录 + 纯本地三餐与喝水定时提醒（WorkManager，无常驻后台）
  - 19 项常见运动 MET 动态消耗计算 + 手机硬件计步器同步与步数目标条
  - 轻断食计时（14:10 / 16:8 / 18:6 / 20:4 / 自定义）、补改开始时间与 4 阶段代谢提示
  - 体重、选填体脂率、身体围度趋势、中国成人 BMI 分级与预计达标日期
- **本地记录与备份**：健康记录保存在本机，支持本地 JSON 导出与恢复，备份不含 API Key 与更新 Token。主动使用联网识别时，选中的照片或文字会发送到你配置的服务；手动交给外部 App 时由你确认分享。支持浅色和暗色主题。

### 下载与编译
- **正式版**：从[正式版发布页](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/latest)下载 APK。
- **内测版**：应用内「我的 → 设置 → 版本更新」打开「接收内测版」后点「检查更新」，或从[所有版本](https://github.com/lyouroboros109/qingji-calorie-tracker/releases)下载标有 Pre-release 的 APK。公开仓库检查更新不需要 GitHub Token。
- GitHub 自动生成的源码压缩包不保证与已发布 APK 的构建内容一致；安装请使用发布页的 APK。
- 源码编译（需 JDK 17 + Android SDK 35）：
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```

### 版本更新记录
- **[v0.4.5-beta.2](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.5-beta.2)**：已保存菜品按餐照重估兼容更多模型返回格式，分量无法判断时可以指定克数、用同一张照片重试；首页固定整张风景，仅湖面水纹缓慢流动，横卡动效不变。
- **[v0.4.5-beta.1](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.5-beta.1)**：已保存菜品可按餐照重估，识别失败可换模型重试；奶茶计算器新增整杯参考区间和小料明细，选中小料默认 1 份；记录不接受 0 份，实际喝了的 0 千卡饮品仍可记录。
- **[v0.4.4](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.4)**：正式版。加入默认关闭的「接收内测版」开关；每日目标区分最近称重和目标体重，建议需确认保存；新增健康饮食入口，统一底栏按压反馈并补齐首页横卡动效。
- **[v0.4.3](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.3)**：修复短屏、大字号、横屏和键盘弹起时的界面遮挡，包括食物库、餐照导出与奶茶明细；分开新增与编辑 AI 配置；补充霸王茶姬部分规格热量，换上石板蓝一笔画「记」图标。
- **[v0.4.2](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.2)**：首页「记录」可直接从食物库选餐，支持克数与估算份量；相机可续拍追加、修改日期餐次，外卖可选填实付；餐照可放大和导出，支持保存多套 AI 配置。
- **[v0.4.1](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.1)**：同一天可新增多条体重记录；恢复细长睡眠条、水波与扫描反馈动效；修复活动时长校验和最近常吃复记。
- **[v0.4.0](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.4.0)**：奶茶计算器增加 61 条品牌参考资料；当时仅供查看，不改变默认热量，也不自动写入记录。
- **[v0.3.0](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.3.0)**：更新浅色与暗色主题、首页七日进度环和饮水界面；新增兼容接口的模型列表拉取、搜索与视觉模型筛选。
- **[v0.2.0](https://github.com/lyouroboros109/qingji-calorie-tracker/releases/tag/v0.2.0)**：上线 1,707 条离线食物、自定义食物、常用份量单位和估重图鉴；新增文字识餐、照片裁剪、运动消耗估算及本地饮水和三餐提醒。

### License
Licensed under the [MIT License](LICENSE).
