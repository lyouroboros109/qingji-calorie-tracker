# 轻量食物热量记录 APK 设计文档

- **日期**：2026-12-10
- **工作区**：`D:\YYY\JLSW`
- **参考样本**：`D:\YYY\JLSW\base.apk`（仅作为交互与清爽卡片视觉参考，已写入 `.gitignore`，不进入代码库与产物）
- **应用暂定名与包名**：显示名暂定 `轻记`（集中定义于 `res/values/strings.xml`），Application ID 为 `com.jlsw.calorietracker`。名称与定制美术素材后续统一替换，首版聚焦核心功能闭环与清爽原生界面。

---

## 1. 产品目标与范围边界

打造一款**零广告、零登录、零服务器维护、极简低权限**的个人 Android 食物热量与日常健康记录 APK。相较于 82.6 MB 的参考商业包，剔除一切商业变现与强干预冗余模块，聚焦 6 个高频日常能力。

### 1.1 保留的核心功能（In Scope）

1. **今日热量首页**
   - 顶部日期切换（默认今日，可向前翻看历史日期记录，不含周期统计报表页）。
   - 热量主卡片：中央环形进度条展示「剩余可吃 kcal」（超标时柔和转橙红并提示超出值），下方展示「已摄入 / 运动消耗 / 每日目标」。
   - 三大营养素进度条：碳水化合物、蛋白质、脂肪克数与进度。
   - 趣味食物换算条：将今日已摄入（或剩余）热量换算为「碗米饭 / 杯奶茶 / 个汉堡 / 个馒头」，点击切换参照物。
   - 今日饮食列表：按早餐 / 午餐 / 晚餐 / 加餐分组展示菜品缩略图、名称、克重、kcal，支持点击微调克重或删除。
2. **AI 拍照识别食物（核心入口）**
   - 底部居中醒目拍照入口，支持 CameraX 现拍与系统相册选图，可选填写一行补充说明（如“外卖偏油 / 米饭吃了一半”）。
   - 同一拍照入口自动识别「成品餐盘」与「食品包装营养成分表」（自动将 kJ 换算为 kcal）。
   - 识别结果确认页：展示逐道菜拆解（菜名、估算克重、kcal、碳水/蛋白/脂肪、估重参照说明与油盐备注），每条菜品支持克重滑块 / 快捷份量按钮（0.5x / 1x / 1.5x）按比例重算、手动改数值、删除条目、以及「一句话 AI 重新估算」。
   - 断网/快速兜底：拍照页角落提供极简「手动快速记一笔」（填名称 + kcal + 可选三大营养素），不建设食物库搜索界面。
3. **体重与身体围度**
   - 首次启动 1 屏轻引导：输入性别、年龄、身高、当前体重、目标体重、活动强度与目标方向（减脂/维持/增肌），自动按 Mifflin-St Jeor 公式计算每日热量目标、三大营养素克数目标与饮水目标。
   - 体重卡片：最新体重、距目标差值、简洁折线趋势、一键记录新体重。
   - 身体围度卡片：腰围、臀围、胸围、大腿围、手臂围 5 项常用围度记录与较上次变化值。
4. **饮水记录**
   - 首页快捷卡片展示 `今日已饮 / 目标 ml`，提供一键 `+250ml` 快捷按钮。
   - 点击进入饮水弹窗/详情，支持快捷选择常见饮品（白开水 250ml / 矿泉水 500ml / 咖啡 300ml / 茶饮 350ml / 自定义容量）及删除当日单条饮水记录。
5. **运动与计步**
   - 首页快捷卡片展示今日硬件计步步数与换算消耗 kcal，带 `+记运动` 按钮。
   - 自动读取手机低功耗硬件计步传感器 `Sensor.TYPE_STEP_COUNTER`，正确处理跨天重置与手机重启归零。
   - 支持手动添加运动记录（运动名称、时长分钟、消耗 kcal；提供常见运动快捷标签方便点选，不构建庞大运动词典）。
   - 设置页提供开关控制「运动消耗是否计入今日热量预算」（默认开启，即 `剩余 = 目标 - 饮食 + 运动`）。
6. **轻断食计时**
   - 预设方案：`16:8`（默认）、`14:10`、`18:6`、`20:4` 及自定义断食小时数（8~24 小时）。
   - 大环形倒计时清晰展示当前阶段（断食中 / 已达成目标 / 进食窗口）、已持续时长、预计结束时间。
   - 基于本地持久化时间戳实时推算进度，彻底杀后台重启也不丢状态；通过 `WorkManager` 在断食达成时发送本地系统通知提醒。
   - 展示最近断食历史记录。
7. **极简设置与本地备份**
   - AI 视觉模型配置（厂商一键预设 + Base URL + Model + API Key + 「测试连接」按钮）。
   - 个人档案与每日目标编辑、运动抵扣热量开关。
   - 一键导出 / 导入本地 JSON 备份文件（通过 Android SAF 系统文件选择器）。

### 1.2 明确砍掉的功能（Out of Scope）

以下参考 APK 中的模块**全部不实现**：
- 账号登录、会员订阅、微信/支付宝支付、商城、广告 SDK、第三方推送、换肤主题
- AI 搭子聊天、角色人设、语音播报、AI 周报/月报
- 冰箱食材管理、食谱推荐、自建食谱、食物 PK、忌口过敏配置
- 锁外卖 App、跳舞闹钟（ML Kit 姿态识别）
- 好友监督、好友锁、打卡挑战赛、勋章、积分兑奖
- 桌面小组件（Widgets）
- 悬浮窗截屏识外卖热量（`SYSTEM_ALERT_WINDOW` / `MediaProjection`）
- 独立的热量统计图表与营养分析报表页
- 食物库搜索与自定义食物库管理

---

## 2. 技术选型与构建环境

| 维度 | 选型 | 说明 |
|---|---|---|
| 语言与平台 | Kotlin 2.1 + Android 原生 | `minSdk = 26` (Android 8.0+)，`compileSdk = 35`，`targetSdk = 35` |
| UI 框架 | Jetpack Compose + Material 3 | 声明式 UI，内置流畅环形进度条、折线图、滑块与轻量动画 |
| 导航 | Navigation Compose | 底部 3 栏 + 居中拍照 FAB，单 Activity 架构 |
| 本地存储 | Room (SQLite) + Preferences DataStore | 100% 本地离线存储，Room 负责结构化记录，DataStore 负责配置 |
| 相机与图片 | CameraX + 系统 Photo Picker + ExifInterface + Coil | 拍照流畅、自动修正方向、轻缩略图加载 |
| 网络与解析 | OkHttp 4 + `kotlinx.serialization-json` | 零冗余反射，严格/宽容双模式 JSON 解析 |
| 后台提醒 | WorkManager | 省电、合规的轻断食到点本地通知，无常驻服务 |
| 传感器 | Android `Sensor.TYPE_STEP_COUNTER` | 硬件低功耗计步，打开 App 时增量同步 |
| 本地构建 | JDK 17 + Android Command-Line Tools + Gradle Wrapper | 无需安装重型 IDE，命令行一键编译可安装 `.apk` |

---

## 3. 信息架构、视觉风格与页面流转

### 3.1 底部导航结构
主界面采用 **「首页」—「📷 拍照记餐（居中凸起主按钮）」—「轻断食」—「身体」** 结构，右上角放置「设置」图标按钮。

```text
首次启动 -> OnboardingScreen (1屏算目标) -> HomeScreen
                                              ├── [顶部日期切换] 回看历史记录
                                              ├── [饮水卡片] -> WaterSheet (快捷加水/饮品/撤销)
                                              ├── [运动卡片] -> ExerciseSheet (步数详情 + 手记运动)
                                              ├── [餐次条目] -> EditMealItemSheet (改克重/删除)
                                              ├── [底部居中📷] -> CameraCaptureScreen
                                              │                     ├── 拍照/选图 + 可选补充说明 -> RecognitionResultScreen -> 存入今日
                                              │                     └── 快速手记弹窗 (名称 + kcal) -> 存入今日
                                              ├── [底部轻断食] -> FastingScreen (方案切换/环形计时/历史)
                                              ├── [底部身体] -> BodyScreen (体重趋势 + 5项围度)
                                              └── [右上角⚙] -> SettingsScreen (AI配置/个人目标/JSON备份)
```

### 3.2 视觉设计 Token（集中定义于 `ui/theme/`，便于后续美术迭代）
- **背景与表面**：暖白主底色 `#FAF8F5`、纯白卡片 `#FFFFFF`（圆角 `20dp`，柔和浅描边 `#EFECE6`）。
- **语义色**：
  - 主色（热量正常 / 饮食）：清新牛油果绿 `#2DBE7E`
  - 警示/活力色（热量超标 / 运动）：暖橙 `#FF8A3D` / 柔和警示红 `#E85D5D`
  - 饮水色：清透蓝 `#3B9EFF`
  - 轻断食色：柔紫 `#8B6CE8`
  - 三大营养素色：碳水 `#F4A236`、蛋白质 `#2DBE7E`、脂肪 `#EC6B6B`
- **文字层级**：主文本 `#1F2421`、次文本 `#6B736E`、数字采用 `Tabular` 等宽数字样式避免跳动。

---

## 4. AI 拍照识别核心链路与准确率保障

### 4.1 端到端数据流
1. **图片预处理 (`ImagePreprocessor`)**：
   - 读取相机输出或相册 URI，按 EXIF 校正旋转角度。
   - 长边等比缩放至最大 `1024px`，JPEG 质量 `82` 压缩并编码为 Base64（通常 `150~250 KB`）用于发送至视觉大模型。
   - 同步生成 `320px` 本地缩略图存入应用私有目录 `filesDir/meal_thumbs/`，供餐次列表展示（删除餐次时自动清理无引用缩略图）。
2. **双协议模型适配器 (`FoodVisionClient`)**：
   - **OpenAI 兼容协议**（`POST {baseUrl}/chat/completions`，`image_url` data URI 格式）：
     - 预设 1：智谱 GLM-4V-Flash（`https://open.bigmodel.cn/api/paas/v4`，`glm-4v-flash`）
     - 预设 2：智谱 GLM-4V-Plus（`https://open.bigmodel.cn/api/paas/v4`，`glm-4v-plus`）
     - 预设 3：通义千问 Qwen-VL-Plus（`https://dashscope.aliyuncs.com/compatible-mode/v1`，`qwen-vl-plus`）
     - 预设 4：自定义 OpenAI 兼容服务（用户自由填写 Base URL 与 Model Name）
   - **Google Gemini 原生协议**（`POST {baseUrl}/v1beta/models/{model}:generateContent`，`inline_data` 格式）：
     - 预设 5：Gemini 2.5 Flash（`https://generativelanguage.googleapis.com`，`gemini-2.5-flash`）
   - 设置页提供「测试连接」按钮，发送极小文本探测请求验证 Key、地址与模型名是否有效，并返还明确中文结果。

### 4.2 社区验证的 4 重提准机制
1. **自动双场景识别（餐盘 vs 包装营养成分表）**：
   - Prompt 要求模型识别 `sceneType` 为 `"meal"` 或 `"nutrition_label"`。
   - 若为包装营养成分表，明确指示模型读取“每 100g / 每 100ml / 每份”数值，**国内标示千焦 (kJ) 必须除以 `4.184` 换算为 kcal**，再结合包装净含量或用户补充说明估算总摄入。
2. **强制分菜拆解 + 参照物估重**：
   - 要求模型结合餐具（饭碗、餐盘、筷子、外卖餐格）拆解每道菜，并计入中餐合理烹调油盐，固定返回 JSON：
     ```json
     {
       "sceneType": "meal",
       "mealSummary": "番茄炒蛋配米饭与清炒生菜",
       "oilAndSauceNote": "炒菜已按家常做法估算约8g烹调油",
       "items": [
         {
           "name": "白米饭",
           "estimatedGrams": 180,
           "kcal": 209,
           "carbsG": 46.6,
           "proteinG": 4.7,
           "fatG": 0.5,
           "portionHint": "约一标准家用小碗",
           "confidence": 0.85
         }
       ]
     }
     ```
3. **后台静默营养合理性校验器 (`NutritionSanityChecker`)**：
   - **能量守恒校验**：计算 `macroKcal = 4 * carbsG + 4 * proteinG + 9 * fatG`。若 `macroKcal > 0` 且 `|kcal - macroKcal| / macroKcal > 0.25`，采用 `round(macroKcal)` 修正 `kcal` 并标记 `adjustedBySanityCheck = true`。
   - **热量密度上限校验**：若 `estimatedGrams > 0` 且 `kcal / estimatedGrams > 9.0`（超过纯油脂物理极限 9 kcal/g），钳位至 `9.0 * estimatedGrams` 并同步按比例缩放宏量营养素，同时在条目旁显示温和复核提示。
   - **比例联动缩放**：用户在结果页拖动克重滑块或点击 `0.5x / 1x / 1.5x` 时，当 `baseGrams > 0` 按 `newGrams / baseGrams` 同步缩放 `kcal`、`carbsG`、`proteinG`、`fatG`；若该条目无克重（`baseGrams <= 0`），则直接按份量倍率缩放。
4. **一句话二次修正闭环**：
   - 结果页提供「补充修正」输入框（如“鸡腿去皮了，米饭只吃了半碗”），点击「AI 重新估算」时携带同一张压缩图 + 当前拆解 JSON + 用户修正语重新请求，返回更新后的清单。

### 4.3 容错与异常矩阵

| 异常场景 | 处理策略 | 用户可见反馈 |
|---|---|---|
| 尚未配置 API Key | 不阻断拍照页面入口，点击识别时弹出引导弹窗 | 提示去设置页选预设并贴 Key，同时提供「改用手动快速记一笔」 |
| 网络断开 / 30 秒超时 | OkHttp 超时中断，保留已拍照片与输入提示 | 中文提示网络超时，提供「重试」或「保留照片手动填热量」 |
| HTTP 401 / 403 | 明确识别为认证错误 | 提示“API Key 无效或无该模型权限，请到设置页检查并测试连接” |
| HTTP 429 | 明确识别为限流/额度不足 | 提示“模型请求频率超限或免费额度已用完，请稍后重试或切换模型” |
| 返回含 Markdown/思考标签/乱码 | `FoodVisionParser` 先去 `<think>` 与代码围栏再截取最外层 JSON；仍失败则报解析错误 | 提示“模型返回格式异常”，提供「重试」或「保留照片手动填热量」 |
| 拍糊或非食物 (`items` 为空) | 识别为空列表时不写库 | 提示“未识别到明确食物，建议重拍或写一句提示说明” |
| 拒绝相机 / 计步 / 通知权限 | 仅降级对应功能，绝不崩溃或死循环弹窗 | 拒相机可仍用相册选图；拒计步可手动记运动；拒通知仍可正常断食计时 |
| 备份 JSON 损坏或版本不兼容 | 校验 `schemaVersion` 与反序列化成功后才开启 Room 事务写入 | 提示“备份文件格式无效，未改动现有数据” |

---

## 5. 本地数据模型与系统机制

### 5.1 Room 数据库设计 (`AppDatabase`, version = 1)

| 表名 | 核心字段 | 说明 |
|---|---|---|
| `meal_records` | `id`, `date` (`yyyy-MM-dd`), `mealType` (`BREAKFAST/LUNCH/DINNER/SNACK`), `photoPath` (nullable), `note`, `createdAtEpochMs` | 一次用餐主记录 |
| `meal_items` | `id`, `mealRecordId` (FK CASCADE), `name`, `grams`, `kcal`, `carbsG`, `proteinG`, `fatG`, `portionHint`, `confidence` | 餐次内拆解的单道菜品 |
| `water_records` | `id`, `date`, `drinkName`, `amountMl`, `createdAtEpochMs` | 单次饮水记录 |
| `exercise_records` | `id`, `date`, `name`, `durationMinutes`, `burnedKcal`, `createdAtEpochMs` | 手动录入运动消耗 |
| `daily_steps` | `date` (PK), `steps`, `burnedKcal`, `lastSensorTotal`, `updatedAtEpochMs` | 当日计步快照与传感器基线 |
| `fasting_sessions` | `id`, `planName`, `targetHours`, `startEpochMs`, `endEpochMs` (nullable), `status` (`ACTIVE/COMPLETED/CANCELLED`) | 轻断食会话与历史 |
| `body_measurements` | `id`, `date`, `recordedAtEpochMs`, `weightKg` (nullable), `waistCm`, `hipCm`, `chestCm`, `thighCm`, `armCm` | 体重与 5 项围度记录 |

### 5.2 DataStore 偏好设置 (`UserPreferences`)
- 身体档案与目标：`onboardingCompleted`, `gender`, `age`, `heightCm`, `currentWeightKg`, `targetWeightKg`, `activityLevel`, `goalMode` (`LOSE/MAINTAIN/GAIN`), `dailyCalorieTarget`, `carbRatioPct` (默认 50), `proteinRatioPct` (默认 25), `fatRatioPct` (默认 25), `dailyWaterTargetMl`, `includeExerciseInBudget` (默认 `true`)。
- AI 配置：`aiProviderPresetId`, `aiProtocol` (`OPENAI_COMPATIBLE` / `GEMINI_NATIVE`), `aiBaseUrl`, `aiModelName`, `aiApiKey`。
- **备份安全规则**：导出 JSON 备份包含全部 7 张表与个人档案/目标，**默认不导出 `aiApiKey`**，避免用户保存或分享备份文件时意外泄露密钥。

### 5.3 核心计算公式 (`core/calc`)
- **BMR（Mifflin-St Jeor）**：
  - 男：`10 * weightKg + 6.25 * heightCm - 5 * age + 5`
  - 女：`10 * weightKg + 6.25 * heightCm - 5 * age - 161`
- **TDEE**：`BMR * activityFactor`（久坐 `1.2` / 轻度 `1.375` / 中度 `1.55` / 活跃 `1.725`）
- **每日推荐热量**：减脂 `TDEE - 400`（下限保底：女 `>= 1200`、男 `>= 1400`）、维持 `TDEE`、增肌 `TDEE + 300`。
- **每日推荐饮水**：`round(weightKg * 33)` 钳位至 `[1500, 3500] ml`（取整到 50ml）。
- **趣味食物等效换算**：米饭 `230 kcal/碗`、奶茶 `400 kcal/杯`、汉堡 `500 kcal/个`、馒头 `220 kcal/个`。
- **步数热量估算**：`round(steps * currentWeightKg * 0.00055)`。
- **硬件计步增量规则 (`StepCalorieCalculator`)**：
  - 首次初始化或跨新的一天（避免用户多日未打开 App 时把数天总步数错算进今天）：以首次读取时的 `sensorTotal` 作为当日基线，`steps = 0`，并支持用户在运动弹窗内微调今日步数。
  - 同一天内更新：`delta = if (sensorTotal >= lastSensorTotal) sensorTotal - lastSensorTotal else sensorTotal`（兼容手机重启导致硬件计步器累计值归零）；`todaySteps = existingSteps + delta`。

### 5.4 权限与轻断食提醒
- **仅 3 项按需运行时权限**：`CAMERA`、`ACTIVITY_RECOGNITION` (API 29+)、`POST_NOTIFICATIONS` (API 33+)，外加正常网络权限 `INTERNET`。
- **轻断食提醒**：开始断食时，通过 `WorkManager` 入队唯一任务 `fasting_complete_reminder`（延迟为 `targetEndEpochMs - now`），到期发送通知“轻断食目标已达成，可以进入进食窗口啦”；若用户提前结束断食则立即取消该任务。

---

## 6. 工程目录与模块隔离

在 `D:\YYY\JLSW` 建立标准单模块 Android Gradle 工程，通过清晰包边界实现高内聚低耦合：

```text
D:\YYY\JLSW\
├── app/src/main/java/com/jlsw/calorietracker/
│   ├── core/calc/          # 纯 Kotlin 计算引擎（零 Android 依赖，可直接跑 JVM 单测）
│   │   ├── MetabolicCalculator.kt
│   │   ├── FoodEquivalents.kt
│   │   ├── NutritionSanityChecker.kt
│   │   ├── StepCalorieCalculator.kt
│   │   └── FastingStateMachine.kt
│   ├── data/local/         # Room 实体/DAO/数据库、DataStore 偏好、JSON 备份导入导出
│   ├── data/ai/            # 图片压缩、厂商预设、Prompt、宽容 JSON 解析器、双协议网络客户端
│   ├── data/sensor/        # 硬件计步封装、WorkManager 断食提醒调度器
│   ├── ui/theme/           # 暖白圆角卡片配色、排版与公共组件（方便后续统一换肤/美术升级）
│   ├── ui/onboarding/      # 首次引导计算目标页
│   ├── ui/home/            # 首页热量圆环、营养素、趣味换算、饮水/运动快捷卡、餐次列表
│   ├── ui/camera/          # CameraX 拍照/选图与识别结果微调页
│   ├── ui/fasting/         # 轻断食环形计时与历史页
│   ├── ui/body/            # 体重趋势与 5 项围度记录页
│   └── ui/settings/        # AI 模型预设/Key 测试、个人目标编辑、JSON 备份
└── app/src/test/java/com/jlsw/calorietracker/
    └── ...                 # 核心计算、解析、校验、MockWebServer 协议、备份轮转全套单测
```

---

## 7. 测试与验收标准

1. **JVM 单元测试 (`./gradlew testDebugUnitTest`)**：
   - `MetabolicCalculatorTest`：覆盖男女 BMR/TDEE、减脂保底热量下限、饮水钳位。
   - `NutritionSanityCheckerTest`：覆盖宏量能量守恒修正、超高热量密度钳位、克重比例联动缩放。
   - `FoodVisionParserTest`：覆盖标准 JSON、含 `<think>` / Markdown 围栏脏响应、营养成分表 kJ 换算结果、空菜品、非法 JSON 报错。
   - `OkHttpFoodVisionClientTest`（MockWebServer）：验证 OpenAI 兼容与 Gemini 原生两种请求体构造、响应解析、401/429/超时错误映射与 `testConnection`。
   - `StepCalorieCalculatorTest`：覆盖正常增量、手机重启归零、跨天重置。
   - `FastingStateMachineTest`：覆盖断食中、刚好达成、超出目标、已结束状态。
   - `BackupCodecTest`：验证全量 JSON 序列化/反序列化一致，且确认 `aiApiKey` 不会被导出。
2. **本机打包验收 (`./gradlew assembleDebug`)**：
   - 配置本机 Android Command-Line Tools（Platform 35 + Build-Tools）后，零错误编出 `app/build/outputs/apk/debug/app-debug.apk`。
   - 检查输出 APK 体积、权限清单（确认仅含设计声明的最小权限集），交付用户拷贝至安卓真机实测。
