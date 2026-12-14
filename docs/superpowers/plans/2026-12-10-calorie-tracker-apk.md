# 轻量食物热量记录 APK Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `D:\YYY\JLSW` 从零构建并编译出一款清爽、零广告、零服务器的原生 Android 食物热量与健康记录 APK（暂定名 `轻记`），实现今日热量首页、AI 拍照识别与提准微调、体重与围度、饮水、运动与计步、轻断食计时 6 大核心模块。

**Architecture:** 采用单模块原生 Kotlin + Jetpack Compose + Material 3 架构，通过严格包边界实现清晰隔离：`core/calc`（零 Android 依赖纯计算内核，全量 JVM 单测）、`data/local`（Room 7 表 + DataStore + JSON 安全备份）、`data/ai`（图片压缩 + 双协议视觉大模型客户端 + 宽容 JSON 解析 + 营养校验）、`data/sensor`（硬件计步 + WorkManager 断食提醒）、`ui/*`（MVVM + StateFlow 声明式界面）。所有依赖经手动轻量 `AppContainer` 注入，避免重型注解框架拖慢构建与增大包体。

**Tech Stack:** Kotlin 2.1.0, AGP 8.7.3, Gradle 8.11.1, JDK 17, Android SDK 35 (`minSdk = 26`, `targetSdk = 35`), Compose BOM 2024.12.01, Navigation Compose 2.8.5, Room 2.6.1 (KSP 2.1.0-1.0.29), DataStore 1.1.2, CameraX 1.4.1, ExifInterface 1.3.7, Coil Compose 2.7.0, OkHttp 4.12.0, Kotlinx Serialization 1.7.3, WorkManager 2.10.0, JUnit 4, Coroutines Test 1.9.0, MockWebServer 4.12.0.

**Spec:** `D:\YYY\JLSW\docs\superpowers\specs\2026-12-10-calorie-tracker-apk-design.md`

## Global Constraints

- 保持工作区干净，`*.apk` 与 `local.properties` 保留在 `.gitignore` 中，绝不提交到 git 或打入构建产物。
- 暂定应用名：`轻记`（仅在 `app/src/main/res/values/strings.xml` 定义）；包名 `com.jlsw.calorietracker`。
- 最低系统版本 `minSdk = 26`，编译/目标版本 `compileSdk = 35`、`targetSdk = 35`，使用本机 JDK 17 编译。
- 权限严格限制为 4 项：`INTERNET`、`CAMERA`、`ACTIVITY_RECOGNITION`、`POST_NOTIFICATIONS`；禁止加入悬浮窗、录屏、定位、常驻前台服务、广告、推送或第三方登录 SDK。
- 严格遵守范围边界：不实现账号登录、支付/VIP、AI 陪聊、冰箱、食谱/PK、锁外卖、跳舞闹钟、社交监督、桌面小组件、悬浮窗截屏、独立统计报表页、食物库搜索/自定义食物库。
- JSON 备份导出禁止包含 `aiApiKey`。
- 所有纯计算、解析、校验与网络协议逻辑均先写失败测试（TDD RED -> GREEN），每任务结束必须运行对应测试与编译命令并提交 git。

---

## File Map

- **Build & Scaffolding:** `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew.bat`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- **Pure Calc Core (`core/calc/`):** `MetabolicCalculator.kt`, `FoodEquivalents.kt`, `NutritionSanityChecker.kt`, `StepCalorieCalculator.kt`, `FastingStateMachine.kt`
- **Local Data (`data/local/`):** `entity/Entities.kt`, `dao/Daos.kt`, `AppDatabase.kt`, `UserPreferencesRepository.kt`, `BackupCodec.kt`, `HealthRepository.kt`
- **AI Vision (`data/ai/`):** `AiProviderPresets.kt`, `FoodVisionModels.kt`, `FoodVisionPrompts.kt`, `FoodVisionParser.kt`, `FoodVisionClient.kt`, `OkHttpFoodVisionClient.kt`, `ImagePreprocessor.kt`
- **Sensors & DI (`data/sensor/` & root):** `StepCounterManager.kt`, `FastingReminderWorker.kt`, `FastingNotificationScheduler.kt`, `AppContainer.kt`, `CalorieTrackerApp.kt`, `MainActivity.kt`
- **UI (`ui/`):** `theme/Theme.kt`, `components/CommonComponents.kt`, `navigation/AppNavHost.kt`, `onboarding/OnboardingViewModel.kt`, `onboarding/OnboardingScreen.kt`, `home/HomeViewModel.kt`, `home/HomeScreen.kt`, `home/WaterSheet.kt`, `home/ExerciseSheet.kt`, `home/EditMealItemSheet.kt`, `camera/CameraViewModel.kt`, `camera/CameraCaptureScreen.kt`, `camera/RecognitionResultScreen.kt`, `fasting/FastingViewModel.kt`, `fasting/FastingScreen.kt`, `body/BodyViewModel.kt`, `body/BodyScreen.kt`, `settings/SettingsViewModel.kt`, `settings/SettingsScreen.kt`
- **Unit Tests (`app/src/test/java/com/jlsw/calorietracker/`):** `core/calc/*Test.kt` (5 files), `data/local/BackupCodecTest.kt`, `data/ai/FoodVisionParserTest.kt`, `data/ai/OkHttpFoodVisionClientTest.kt`, `ui/home/HomeViewModelTest.kt`, `ui/camera/CameraViewModelTest.kt`

---

### Task 1: Local Android SDK Setup & Gradle Project Scaffolding

**Files:**
- Create (outside repo): `D:\Android\Sdk\` (Android Command-Line Tools + `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)
- Create (gitignored): `D:\YYY\JLSW\local.properties`
- Create: `D:\YYY\JLSW\settings.gradle.kts`
- Create: `D:\YYY\JLSW\build.gradle.kts`
- Create: `D:\YYY\JLSW\gradle.properties`
- Create: `D:\YYY\JLSW\gradle\wrapper\gradle-wrapper.properties`
- Create: `D:\YYY\JLSW\gradlew.bat`, `D:\YYY\JLSW\gradlew`, `D:\YYY\JLSW\gradle\wrapper\gradle-wrapper.jar`
- Create: `D:\YYY\JLSW\app\build.gradle.kts`
- Create: `D:\YYY\JLSW\app\proguard-rules.pro`
- Create: `D:\YYY\JLSW\app\src\main\AndroidManifest.xml`
- Create: `D:\YYY\JLSW\app\src\main\res\values\strings.xml`
- Create: `D:\YYY\JLSW\app\src\main\res\values\themes.xml`
- Create: `D:\YYY\JLSW\app\src\main\res\drawable\ic_launcher_foreground.xml`
- Create: `D:\YYY\JLSW\app\src\main\res\drawable\ic_launcher_background.xml`
- Create: `D:\YYY\JLSW\app\src\main\res\mipmap-anydpi-v26\ic_launcher.xml`
- Create: `D:\YYY\JLSW\app\src\main\java\com\jlsw\calorietracker\CalorieTrackerApp.kt`
- Create: `D:\YYY\JLSW\app\src\main\java\com\jlsw\calorietracker\MainActivity.kt`

**Interfaces:**
- Consumes: JDK 17 (`C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot`)
- Produces: Compiling Android Gradle project (`com.jlsw.calorietracker`) with Compose, Room/KSP, DataStore, CameraX, OkHttp, Serialization, WorkManager, Coil, and JUnit/MockWebServer test dependencies configured; working `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`.

- [ ] **Step 1: Install Android Command-Line Tools & SDK 35 to `D:\Android\Sdk`**

Download Google's official `commandlinetools-win-11076708_latest.zip` into `D:\Android\Sdk\cmdline-tools\latest`, accept licenses, and install `platform-tools`, `platforms;android-35`, and `build-tools;35.0.0`.

Run:
```powershell
$sdkRoot = 'D:\Android\Sdk'
New-Item -ItemType Directory -Force -Path "$sdkRoot\cmdline-tools" | Out-Null
$zipPath = "$sdkRoot\cmdline-tools.zip"
Invoke-WebRequest -Uri 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' -OutFile $zipPath
Expand-Archive -Path $zipPath -DestinationPath "$sdkRoot\cmdline-tools" -Force
if (Test-Path "$sdkRoot\cmdline-tools\latest") { Remove-Item -Recurse -Force "$sdkRoot\cmdline-tools\latest" }
Rename-Item "$sdkRoot\cmdline-tools\cmdline-tools" 'latest'
Remove-Item $zipPath -Force
$sdkmanager = "$sdkRoot\cmdline-tools\latest\bin\sdkmanager.bat"
('y' * 20 -split '' | Where-Object { $_ }) | & $sdkmanager --sdk_root=$sdkRoot --licenses
& $sdkmanager --sdk_root=$sdkRoot "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```
Expected: `D:\Android\Sdk\platforms\android-35\android.jar` and `D:\Android\Sdk\build-tools\35.0.0\aapt2.exe` exist.

- [ ] **Step 2: Install Gradle 8.11.1 wrapper files into `D:\YYY\JLSW`**

Download `gradle-8.11.1-bin.zip` to a temp directory outside the repo (`D:\Android\gradle-tmp`), run `gradle wrapper --gradle-version 8.11.1` inside `D:\YYY\JLSW` (after creating minimal `settings.gradle.kts`), and clean up the temp folder.

Create `D:\YYY\JLSW\local.properties`:
```properties
sdk.dir=D\:\\Android\\Sdk
```

Create `D:\YYY\JLSW\settings.gradle.kts`:
```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "CalorieTracker"
include(":app")
```

- [ ] **Step 3: Create root `build.gradle.kts`, `gradle.properties`, and `app/build.gradle.kts`**

`D:\YYY\JLSW\gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

`D:\YYY\JLSW\build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.0" apply false
    id("com.google.devtools.ksp") version "2.1.0-1.0.29" apply false
}
```

`D:\YYY\JLSW\app\build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.jlsw.calorietracker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jlsw.calorietracker"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.2")

    // CameraX & Images
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Networking & Serialization
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Unit Tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

- [ ] **Step 4: Create `AndroidManifest.xml`, minimal resources, `CalorieTrackerApp.kt`, and `MainActivity.kt`**

`app/src/main/AndroidManifest.xml` (ONLY the 4 minimal permissions from spec):
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-feature android:name="android.hardware.camera" android:required="false" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:name=".CalorieTrackerApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher"
        android:supportsRtl="true"
        android:theme="@style/Theme.CalorieTracker">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

`app/src/main/res/values/strings.xml`:
```xml
<resources>
    <string name="app_name">轻记</string>
</resources>
```

`app/src/main/res/values/themes.xml`:
```xml
<resources>
    <style name="Theme.CalorieTracker" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:statusBarColor">#FAF8F5</item>
        <item name="android:navigationBarColor">#FFFFFF</item>
        <item name="android:windowLightStatusBar">true</item>
    </style>
</resources>
```

Create clean vector adaptive launcher icons (`#2DBE7E` green rounded canvas with clean white bowl/leaf motif) in `res/drawable/ic_launcher_background.xml`, `res/drawable/ic_launcher_foreground.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`, and placeholder `CalorieTrackerApp.kt` + `MainActivity.kt` showing a Compose `Text("轻记")`.

- [ ] **Step 5: Verify clean scaffold compiles and produces initial debug APK**

Run: `.\gradlew.bat assembleDebug testDebugUnitTest` inside `D:\YYY\JLSW`
Expected: `BUILD SUCCESSFUL` and `app\build\outputs\apk\debug\app-debug.apk` created.

- [ ] **Step 6: Commit scaffold**

```powershell
git add settings.gradle.kts build.gradle.kts gradle.properties gradle/ gradlew gradlew.bat app/
git commit -m "chore: scaffold native Android Compose project with minimal permissions"
```

---

### Task 2: Pure Calculation Core (`core/calc`) — TDD

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/core/calc/MetabolicCalculator.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/core/calc/FoodEquivalents.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/core/calc/NutritionSanityChecker.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/core/calc/StepCalorieCalculator.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/core/calc/FastingStateMachine.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/core/calc/MetabolicCalculatorTest.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/core/calc/FoodEquivalentsTest.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/core/calc/NutritionSanityCheckerTest.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/core/calc/StepCalorieCalculatorTest.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/core/calc/FastingStateMachineTest.kt`

**Interfaces:**
- Consumes: Kotlin stdlib only (zero Android dependencies).
- Produces:
  - `enum class Gender { MALE, FEMALE }`
  - `enum class ActivityLevel(val factor: Double, val label: String) { SEDENTARY(1.2, "久坐"), LIGHT(1.375, "轻度活动"), MODERATE(1.55, "中度活动"), ACTIVE(1.725, "高度活跃") }`
  - `enum class GoalMode(val deltaKcal: Int, val label: String) { LOSE(-400, "减脂"), MAINTAIN(0, "维持"), GAIN(300, "增肌") }`
  - `data class DailyTargets(val bmr: Int, val tdee: Int, val calorieTarget: Int, val carbTargetG: Int, val proteinTargetG: Int, val fatTargetG: Int, val waterTargetMl: Int)`
  - `object MetabolicCalculator { fun calculateTargets(gender: Gender, age: Int, heightCm: Double, weightKg: Double, activity: ActivityLevel, goal: GoalMode, carbRatioPct: Int = 50, proteinRatioPct: Int = 25, fatRatioPct: Int = 25): DailyTargets; fun calculateMacroTargets(calorieTarget: Int, carbRatioPct: Int, proteinRatioPct: Int, fatRatioPct: Int): Triple<Int, Int, Int> }`
  - `enum class EquivalentFood(val label: String, val unit: String, val kcalPerUnit: Double)` + `object FoodEquivalents { fun convert(kcal: Int, food: EquivalentFood): Double; fun format(kcal: Int, food: EquivalentFood): String }`
  - `data class NutritionSnapshot(val grams: Double, val kcal: Int, val carbsG: Double, val proteinG: Double, val fatG: Double, val adjustedBySanityCheck: Boolean = false, val sanityNote: String? = null)`
  - `object NutritionSanityChecker { fun sanitize(grams: Double, kcal: Int, carbsG: Double, proteinG: Double, fatG: Double): NutritionSnapshot; fun scaleByGrams(base: NutritionSnapshot, newGrams: Double): NutritionSnapshot; fun scaleByMultiplier(base: NutritionSnapshot, multiplier: Double): NutritionSnapshot }`
  - `data class StepDeltaResult(val steps: Int, val burnedKcal: Int, val lastSensorTotal: Long)`
  - `object StepCalorieCalculator { fun computeStepKcal(steps: Int, weightKg: Double): Int; fun applyReading(existingDate: String?, todayDate: String, existingSteps: Int, lastSensorTotal: Long?, currentSensorTotal: Long, weightKg: Double): StepDeltaResult }`
  - `enum class FastingPhase { IDLE, FASTING, TARGET_REACHED, COMPLETED }`
  - `data class FastingProgress(val phase: FastingPhase, val elapsedMs: Long, val remainingMs: Long, val targetMs: Long, val progressFraction: Float, val estimatedEndEpochMs: Long)`
  - `object FastingStateMachine { fun evaluate(startEpochMs: Long?, targetHours: Int, endEpochMs: Long?, nowEpochMs: Long): FastingProgress }`

- [ ] **Step 1: Write all 5 failing unit test files**

Write concrete JUnit 4 assertions covering:
- `MetabolicCalculatorTest`: Male 30y/175cm/70kg moderate maintain -> BMR `1649`, TDEE `2556`; Female small weight lose clamped to `>= 1200`; Male lose clamped to `>= 1400`; water target `70 * 33 = 2310 -> 2300` (rounded to 50ml), `40kg -> 1500` floor, `120kg -> 3500` ceiling.
- `FoodEquivalentsTest`: `460 kcal` -> `2.0 碗米饭`, `400 kcal` -> `1.0 杯奶茶`, `0 kcal` -> `0.0`, negative kcal clamped to `0.0`.
- `NutritionSanityCheckerTest`: Normal rice (180g, 209 kcal, 46.6C/4.7P/0.5F -> unchanged); absurd macro mismatch (150g, 900 kcal reported vs 4*10+4*15+9*8=172 -> reconciled to 172 kcal + `adjustedBySanityCheck = true`); exceeds 9 kcal/g physical fat limit (100g, 1200 kcal -> clamped to 900 kcal); zero-calorie drink (500g, 0 kcal, 0/0/0 -> untouched); `scaleByGrams(base 180g, 90g)` halves all values; `scaleByMultiplier` works even when `base.grams == 0.0`.
- `StepCalorieCalculatorTest`: First ever reading sets `steps=0`, `lastSensorTotal=current`; same day `+1200` increments `steps`; same day reboot (`current < lastSensorTotal`) adds `current`; new day resets `steps=0` with new baseline; `computeStepKcal(10000, 65.0) == 358`.
- `FastingStateMachineTest`: `startEpochMs == null` -> `IDLE`; halfway through 16h -> `FASTING`, progress `0.5f`, remaining `8h`; past 16h without ending -> `TARGET_REACHED`, remaining `0`, progress `1f`; ended session -> `COMPLETED`.

- [ ] **Step 2: Run tests to verify RED (compilation failure)**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.core.calc.*"`
Expected: FAIL because production classes do not exist yet.

- [ ] **Step 3: Implement all 5 pure calculation classes in `core/calc/`**

Implement clean, documented, zero-Android-dependency Kotlin objects matching the exact `Interfaces` above and every formula in Spec Section 4.2 & 5.3.

- [ ] **Step 4: Run tests to verify GREEN**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.core.calc.*"`
Expected: All 5 test suites PASS (0 failures).

- [ ] **Step 5: Commit `core/calc`**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/core/calc/ app/src/test/java/com/jlsw/calorietracker/core/calc/
git commit -m "feat(calc): add pure metabolic, sanity checker, equivalents, step, and fasting calculators"
```

---

### Task 3: Local Persistence Layer (`data/local`) — Room DB, DataStore & Backup Codec (TDD)

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/data/local/entity/Entities.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/local/dao/Daos.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/local/AppDatabase.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/local/UserPreferencesRepository.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/local/BackupCodec.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/local/HealthRepository.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/data/local/BackupCodecTest.kt`

**Interfaces:**
- Consumes: `Gender`, `ActivityLevel`, `GoalMode`, `MetabolicCalculator` from `core/calc/`.
- Produces:
  - Room Entities: `MealRecordEntity`, `MealItemEntity` (FK CASCADE), `MealWithItems`, `WaterRecordEntity`, `ExerciseRecordEntity`, `DailyStepEntity`, `FastingSessionEntity`, `BodyMeasurementEntity`, enums `MealType`, `FastingStatus`, `AiProtocol`.
  - `data class UserProfilePrefs(...)` & `data class AiConfigPrefs(val presetId: String, val protocol: AiProtocol, val baseUrl: String, val modelName: String, val apiKey: String)`.
  - `object BackupCodec { const val CURRENT_SCHEMA_VERSION = 1; fun encode(payload: BackupPayload): String; fun decode(rawJson: String): Result<BackupPayload> }` (payload intentionally has NO `aiApiKey` field!).
  - `class HealthRepository(private val db: AppDatabase, private val prefs: UserPreferencesRepository)` exposing `Flow` streams for meals by date, water by date, exercise by date, steps by date, active & recent fasting sessions, body measurements, profile & AI prefs, plus suspend CRUD + `exportBackupJson()` / `importBackupJson(rawJson)` (runs inside `db.withTransaction`).

- [ ] **Step 1: Write failing `BackupCodecTest.kt`**

Test full serialization/deserialization round-trip across all 7 tables + profile preferences, assert serialized JSON string does NOT contain `"apiKey"` / `"aiApiKey"`, assert corrupt JSON fails cleanly (`Result.isFailure`), and assert unsupported `schemaVersion = 99` fails cleanly.

- [ ] **Step 2: Run test to verify RED**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.data.local.BackupCodecTest"`
Expected: FAIL (missing classes).

- [ ] **Step 3: Implement Entities, DAOs, `AppDatabase`, `UserPreferencesRepository`, `BackupCodec`, and `HealthRepository`**

Ensure every `@Entity` and `@Serializable` model matches Spec Section 5.1 & 5.2 exactly. Add `DateUtils.todayString()` (`LocalDate.now().toString()` -> `yyyy-MM-dd`). Ensure `HealthRepository.deleteMealRecord` also deletes its thumbnail file if present.

- [ ] **Step 4: Run tests & compile KSP Room generated code**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.data.local.BackupCodecTest"`
Expected: PASS and Room KSP generates `AppDatabase_Impl` with zero warnings/errors.

- [ ] **Step 5: Commit `data/local`**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/data/local/ app/src/test/java/com/jlsw/calorietracker/data/local/
git commit -m "feat(data): add Room 7-table database, DataStore prefs, and safe JSON backup codec"
```

---

### Task 4: AI Vision Layer (`data/ai`) — Presets, Prompts, Parser, Dual-Protocol Client & Image Preprocessor (TDD)

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/AiProviderPresets.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/FoodVisionModels.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/FoodVisionPrompts.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/FoodVisionParser.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/FoodVisionClient.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/OkHttpFoodVisionClient.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/ai/ImagePreprocessor.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/data/ai/FoodVisionParserTest.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/data/ai/OkHttpFoodVisionClientTest.kt`

**Interfaces:**
- Consumes: `NutritionSanityChecker` from `core/calc/`, `AiConfigPrefs` & `AiProtocol` from `data/local/`.
- Produces:
  - `data class AiProviderPreset(val id: String, val displayName: String, val protocol: AiProtocol, val baseUrl: String, val defaultModel: String, val hint: String)` + `AiProviderPresets.ALL` (5 presets from Spec Section 4.1).
  - `enum class SceneType { MEAL, NUTRITION_LABEL }`
  - `data class RecognizedFoodItem(val name: String, val grams: Double, val kcal: Int, val carbsG: Double, val proteinG: Double, val fatG: Double, val portionHint: String, val confidence: Float, val adjustedBySanityCheck: Boolean, val sanityNote: String?)`
  - `data class FoodVisionResult(val sceneType: SceneType, val mealSummary: String, val oilAndSauceNote: String, val items: List<RecognizedFoodItem>)`
  - `sealed class VisionException(val userMessage: String)` (`MissingApiKey`, `AuthFailed`, `RateLimited`, `NetworkTimeout`, `ParseFailed`, `NoFoodDetected`, `ServerError`).
  - `interface FoodVisionClient { suspend fun analyzeFood(config: AiConfigPrefs, imageBase64: String, userHint: String?): Result<FoodVisionResult>; suspend fun reviseFood(config: AiConfigPrefs, imageBase64: String, previousResult: FoodVisionResult, correctionText: String): Result<FoodVisionResult>; suspend fun testConnection(config: AiConfigPrefs): Result<String> }`
  - `data class PreparedMealImage(val apiBase64Jpeg: String, val thumbnailPath: String)`
  - `class ImagePreprocessor(private val context: Context) { suspend fun prepare(uri: Uri): Result<PreparedMealImage>; fun deleteThumbnail(path: String?) }`

- [ ] **Step 1: Write failing `FoodVisionParserTest.kt` and `OkHttpFoodVisionClientTest.kt`**

`FoodVisionParserTest`:
- Clean meal JSON -> parses 2 items accurately.
- Dirty model response with `<think>reasoning...</think>` + ````json ... ```` fence + trailing Chinese text -> extracts & parses cleanly.
- `nutrition_label` sceneType parsed accurately.
- Item with absurd `kcal = 2000` for `100g` gets sanitized by `NutritionSanityChecker` (`adjustedBySanityCheck == true`).
- Empty `items: []` returns `Result.failure(VisionException.NoFoodDetected)`.
- Non-JSON garbage returns `Result.failure(VisionException.ParseFailed)`.

`OkHttpFoodVisionClientTest` (using `MockWebServer`):
- OpenAI-compatible request sends `Authorization: Bearer <key>`, posts to `/chat/completions`, includes `image_url` data URI, parses `choices[0].message.content`.
- Gemini native request posts to `/v1beta/models/<model>:generateContent?key=<key>`, includes `inline_data` (`image/jpeg`), parses `candidates[0].content.parts[0].text`.
- Blank API key immediately returns `VisionException.MissingApiKey` without touching network.
- HTTP 401 maps to `VisionException.AuthFailed`; HTTP 429 maps to `VisionException.RateLimited`.
- `testConnection` succeeds on 200 for both protocols and fails with `AuthFailed` on 401.

- [ ] **Step 2: Run tests to verify RED**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.data.ai.*"`
Expected: FAIL (missing classes).

- [ ] **Step 3: Implement `AiProviderPresets`, `FoodVisionModels`, `FoodVisionPrompts`, `FoodVisionParser`, `FoodVisionClient`, `OkHttpFoodVisionClient`, and `ImagePreprocessor`**

Double check `FoodVisionPrompts`:
- Clearly instructs both `"meal"` and `"nutrition_label"` detection, mandatory kJ ÷ 4.184 → kcal conversion on Chinese labels, cooking oil estimation for Chinese stir-fries, reference-object portion hints, and strict JSON-only output.
- Double check `OkHttpFoodVisionClient`: 30-second connect/read/write timeout, strips trailing slash from `baseUrl` cleanly before appending path.
- Double check `ImagePreprocessor`: EXIF rotation via `ExifInterface`, downscale longest edge to `1024px` (JPEG 82%) for Base64, downscale to `320px` thumbnail stored in `filesDir/meal_thumbs/thumb_<uuid>.jpg`, always recycles intermediate bitmaps cleanly.

- [ ] **Step 4: Run tests to verify GREEN**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.data.ai.*"`
Expected: All parser and MockWebServer client tests PASS.

- [ ] **Step 5: Commit `data/ai`**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/data/ai/ app/src/test/java/com/jlsw/calorietracker/data/ai/
git commit -m "feat(ai): add dual-protocol food vision client, lenient parser, presets, and image preprocessor"
```

---

### Task 5: System Sensors, Fasting Reminder & App DI Container

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/data/sensor/StepCounterManager.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/sensor/FastingReminderWorker.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/data/sensor/FastingNotificationScheduler.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/AppContainer.kt`
- Modify: `app/src/main/java/com/jlsw/calorietracker/CalorieTrackerApp.kt`

**Interfaces:**
- Consumes: `StepCalorieCalculator`, `HealthRepository`, `OkHttpFoodVisionClient`, `ImagePreprocessor`.
- Produces:
  - `class StepCounterManager(private val context: Context, private val repo: HealthRepository)`: `fun isHardwareSensorAvailable(): Boolean`, `fun hasPermission(): Boolean`, `suspend fun syncTodayStepsOnce(): Boolean` (registers a short-lived one-shot listener with 1.5s timeout on `Sensor.TYPE_STEP_COUNTER` so it never holds a persistent wake lock or drains battery).
  - `class FastingNotificationScheduler(private val context: Context)`: `fun scheduleCompletion(delayMs: Long, planName: String)`, `fun cancel()`.
  - `class AppContainer(context: Context)` exposing `healthRepository`, `foodVisionClient`, `imagePreprocessor`, `stepCounterManager`, `fastingNotificationScheduler`.
  - `CalorieTrackerApp.container: AppContainer`.

- [ ] **Step 1: Implement `StepCounterManager`, `FastingReminderWorker`, `FastingNotificationScheduler`, and `AppContainer`**

Ensure `FastingReminderWorker` checks notification permission on Android 13+ before posting, creates channel `fasting_reminders` ("轻断食提醒"), and posts clean non-spammy notification `"轻断食目标已达成，可以开始进食啦"`.

- [ ] **Step 2: Wire `CalorieTrackerApp.kt`**

Initialize `AppContainer` lazily in `CalorieTrackerApp`.

- [ ] **Step 3: Compile & run existing test suite**

Run: `.\gradlew.bat compileDebugKotlin testDebugUnitTest`
Expected: PASS.

- [ ] **Step 4: Commit sensors & DI**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/data/sensor/ app/src/main/java/com/jlsw/calorietracker/AppContainer.kt app/src/main/java/com/jlsw/calorietracker/CalorieTrackerApp.kt
git commit -m "feat(sensor): add hardware step counter sync, WorkManager fasting reminder, and AppContainer"
```

---

### Task 6: Warm Card Theme (`ui/theme`), Shared Components, Onboarding & Navigation Shell

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/components/CommonComponents.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/onboarding/OnboardingViewModel.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/onboarding/OnboardingScreen.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt`
- Modify: `app/src/main/java/com/jlsw/calorietracker/MainActivity.kt`

**Interfaces:**
- Consumes: `MetabolicCalculator`, `HealthRepository`, `AppContainer`.
- Produces:
  - `CalorieTrackerColors` object (`Background = #FAF8F5`, `Card = #FFFFFF`, `CardBorder = #EFECE6`, `PrimaryGreen = #2DBE7E`, `AccentOrange = #FF8A3D`, `OverBudgetRed = #E85D5D`, `WaterBlue = #3B9EFF`, `FastingPurple = #8B6CE8`, `CarbAmber = #F4A236`, `FatCoral = #EC6B6B`, `TextPrimary = #1F2421`, `TextSecondary = #6B736E`).
  - `CalorieTrackerTheme(content)`
  - Reusable Composables: `WarmCard`, `CircularProgressRing` (smooth Compose Canvas arc with rounded caps), `MacroProgressBar`, `SectionTitle`.
  - Routes object `AppRoutes` (`ONBOARDING`, `HOME`, `CAMERA`, `RESULT`, `FASTING`, `BODY`, `SETTINGS`).
  - `OnboardingScreen` (1-screen form with gender chips, age/height/weight/targetWeight inputs, activity chips, goal chips, live calculated daily calorie & water preview, "开始使用" CTA saving profile + initial weight).
  - `AppNavHost` with clean bottom bar (首页 / 居中大拍照按钮 / 轻断食 / 身体) visible on top-level tabs and hidden on onboarding/camera/result/settings.

- [ ] **Step 1: Implement `Theme.kt` and `CommonComponents.kt`**

Use crisp `20.dp` rounded white cards on `#FAF8F5`, `tnum` fontFeatureSettings on numbers, and clean Canvas `CircularProgressRing`.

- [ ] **Step 2: Implement `OnboardingViewModel.kt` and `OnboardingScreen.kt`**

Validate sane ranges (age 10..100, height 100..250 cm, weight 25..250 kg), show real-time Mifflin-St Jeor target preview before saving, save both `UserProfilePrefs` (`onboardingCompleted = true`) and an initial `BodyMeasurementEntity` weight record.

- [ ] **Step 3: Implement `AppNavHost.kt` (with clean placeholder stubs for tabs being implemented in Tasks 7–9) and wire `MainActivity.kt`**

`MainActivity` enables edge-to-edge clean status bars and hosts `CalorieTrackerTheme { AppNavHost(container) }`.

- [ ] **Step 4: Compile and verify**

Run: `.\gradlew.bat compileDebugKotlin`
Expected: PASS.

- [ ] **Step 5: Commit theme, onboarding & navigation shell**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/ui/ app/src/main/java/com/jlsw/calorietracker/MainActivity.kt
git commit -m "feat(ui): add warm card theme, shared ring components, onboarding, and navigation shell"
```

---

### Task 7: Home Dashboard (`ui/home`) — Calorie Ring, Macros, Food Equivalents, Water, Exercise/Steps & Meal Log (TDD)

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/home/HomeViewModel.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/home/HomeScreen.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/home/WaterSheet.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/home/ExerciseSheet.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/home/EditMealItemSheet.kt`
- Modify: `app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/ui/home/HomeViewModelTest.kt`

**Interfaces:**
- Consumes: `HealthRepository`, `StepCounterManager`, `FoodEquivalents`, `NutritionSanityChecker`.
- Produces:
  - `HomeDashboardCalculator` (pure helper calculating `HomeSummary`: `targetKcal`, `eatenKcal`, `burnedKcal`, `remainingKcal`, `isOverBudget`, `progressFraction`, `carbsG`, `proteinG`, `fatG`, `equivalentText`) — JVM-tested directly!
  - `HomeViewModel` managing selected date, reactive `HomeUiState`, quick `+250ml` water, drink modal add/delete, exercise add/delete, step sync & manual step edit, meal item edit/delete.
  - `HomeScreen` matching Spec Section 3.1: date switcher -> Main Calorie Ring Card (ring + eaten/burned/target + 3 macro bars + tappable food equivalent bar) -> side-by-side Water & Exercise/Step quick cards -> Meal-grouped food list (早/中/晚/加餐 with thumbnails) -> bottom sheets for Water, Exercise, and EditMealItem.

- [ ] **Step 1: Write failing `HomeViewModelTest.kt`**

Test `HomeDashboardCalculator.compute`:
- `includeExerciseInBudget = true`: target 1800, eaten 1200, burned 300 -> `remainingKcal = 900`, `isOverBudget = false`.
- `includeExerciseInBudget = false`: target 1800, eaten 1200, burned 300 -> `remainingKcal = 600`.
- Over-budget case: target 1800, eaten 2100, burned 0 -> `remainingKcal = -300`, `isOverBudget = true`, `progressFraction = 1f`.
- Food equivalent formatting for rice bowl, milk tea, burger, steamed bun.

- [ ] **Step 2: Run test to verify RED**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.ui.home.HomeViewModelTest"`
Expected: FAIL.

- [ ] **Step 3: Implement `HomeViewModel.kt`, `HomeScreen.kt`, `WaterSheet.kt`, `ExerciseSheet.kt`, `EditMealItemSheet.kt` and connect in `AppNavHost.kt`**

- Include runtime `ACTIVITY_RECOGNITION` permission request neatly inside `ExerciseSheet` (and trigger `stepCounterManager.syncTodayStepsOnce()` on Home launch when permission is already granted).
- Ensure tapping any food item opens `EditMealItemSheet` with proportional gram slider, `0.5x / 1x / 1.5x` quick chips, direct kcal override, and Delete button.

- [ ] **Step 4: Run tests & compile**

Run: `.\gradlew.bat testDebugUnitTest compileDebugKotlin`
Expected: PASS.

- [ ] **Step 5: Commit Home dashboard**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/ui/home/ app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt app/src/test/java/com/jlsw/calorietracker/ui/home/
git commit -m "feat(home): implement calorie dashboard, food equivalents, water, exercise/steps, and meal editor"
```

---

### Task 8: Camera Capture, AI Recognition Flow & Result Editor (`ui/camera`) (TDD)

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/camera/CameraViewModel.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/camera/CameraCaptureScreen.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/camera/RecognitionResultScreen.kt`
- Modify: `app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt`
- Test: `app/src/test/java/com/jlsw/calorietracker/ui/camera/CameraViewModelTest.kt`

**Interfaces:**
- Consumes: `FoodVisionClient`, `ImagePreprocessor`, `HealthRepository`, `NutritionSanityChecker`.
- Produces:
  - `data class EditableFoodItem(...)` with `withUpdatedGrams(newGrams)` and `withMultiplier(mult)`.
  - `CameraViewModel` (shared across `camera` and `result` routes in the nav graph) handling:
    - `selectPhotoUri(uri)` -> preprocesses image (`1024px` Base64 + `320px` thumb) -> calls `analyzeFood`
    - `updateHint(text)`
    - `updateItemGrams(index, grams)`, `applyItemMultiplier(index, mult)`, `updateItemManual(index, name, kcal, carbs, protein, fat)`, `removeItem(index)`, `addManualItem(name, kcal)`
    - `reviseWithAi(correctionText)` -> calls `reviseFood` using the same compressed photo + current items
    - `saveMealToDate(date, mealType)` -> persists `MealRecordEntity` + `List<MealItemEntity>`
    - `saveQuickManualMeal(date, mealType, name, kcal, carbs, protein, fat)` -> offline/quick fallback without photo.
  - `CameraCaptureScreen` (CameraX preview, flash toggle, shutter capture, PickVisualMedia photo picker, optional text hint bar, "快速手记" dialog, friendly permission-denied fallback).
  - `RecognitionResultScreen` (photo preview, scene badge `"成品餐盘估算"` / `"包装营养成分表"`, oil/sauce note, per-item cards with gram slider + `0.5x/1x/1.5x` chips + sanity badge + delete, one-sentence AI revision bar, meal-type chips auto-defaulted by time of day [早<10, 午<15, 晚<21, 其余加餐], save button, and full error panel with Retry / "保留照片手动填热量" / "去配置 Key").

- [ ] **Step 1: Write failing `CameraViewModelTest.kt`**

Use a lightweight fake `FoodVisionClient` in unit test:
- Verify `EditableFoodItem.withUpdatedGrams(90.0)` from 180g/200kcal yields 100kcal and halves macros.
- Verify `analyzePreparedImage` success populates items, mealSummary, sceneType, oilAndSauceNote.
- Verify `VisionException.MissingApiKey` sets `missingKeyPrompt = true` and preserves photo thumbnail.
- Verify `reviseWithAi("米饭吃了一半")` replaces items with updated response.

- [ ] **Step 2: Run test to verify RED**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.jlsw.calorietracker.ui.camera.CameraViewModelTest"`
Expected: FAIL.

- [ ] **Step 3: Implement `CameraViewModel.kt`, `CameraCaptureScreen.kt`, `RecognitionResultScreen.kt`, and wire in `AppNavHost.kt`**

Make sure CameraX captures to a temp file in `cacheDir/captures/` via `ImageCapture.takePicture`, passes the resulting URI into `ImagePreprocessor`, and deletes the temp capture file after preprocessing so cache never bloats.

- [ ] **Step 4: Run tests & compile**

Run: `.\gradlew.bat testDebugUnitTest compileDebugKotlin`
Expected: PASS.

- [ ] **Step 5: Commit camera & AI recognition UI**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/ui/camera/ app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt app/src/test/java/com/jlsw/calorietracker/ui/camera/
git commit -m "feat(camera): add CameraX capture, AI food recognition, gram slider editor, and one-sentence revision"
```

---

### Task 9: Fasting Timer (`ui/fasting`), Body Measurements (`ui/body`) & Settings (`ui/settings`)

**Files:**
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/fasting/FastingViewModel.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/fasting/FastingScreen.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/body/BodyViewModel.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/body/BodyScreen.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/settings/SettingsViewModel.kt`
- Create: `app/src/main/java/com/jlsw/calorietracker/ui/settings/SettingsScreen.kt`
- Modify: `app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt`

**Interfaces:**
- Consumes: `HealthRepository`, `FastingStateMachine`, `FastingNotificationScheduler`, `FoodVisionClient`, `AiProviderPresets`, `MetabolicCalculator`.
- Produces:
  - `FastingScreen`: Plan chips (`16:8`, `14:10`, `18:6`, `20:4`, `自定义`), 1-second live timer using `FastingStateMachine.evaluate`, big purple ring gauge, start/end actions with `FastingNotificationScheduler`, Android 13+ notification permission prompt when starting, recent fasting history list.
  - `BodyScreen`: Weight card (latest kg, delta to target, clean Compose Canvas trend line chart for recent 14 records, "记体重" dialog) + Body measurements card (腰围/臀围/胸围/大腿围/手臂围 with latest cm + change vs previous entry + "记围度" dialog).
  - `SettingsScreen`:
    - Section 1: AI 视觉模型配置 — Preset selector chips (智谱 GLM-4V-Flash / 智谱 GLM-4V-Plus / 通义千问 Qwen-VL / Gemini 2.5 Flash / 自定义 OpenAI), editable Base URL & Model Name, password-masked API Key input, "测试连接" button with inline status result, brief collapsible tip on obtaining a free/low-cost Key.
    - Section 2: 每日目标与偏好 — Editable daily kcal / carb-protein-fat ratios / water target / body profile (with button to recalculate via Mifflin-St Jeor), Switch for `运动消耗抵扣今日热量预算`.
    - Section 3: 本地数据备份 — SAF `CreateDocument("application/json")` export + `OpenDocument` import with clear success/error snackbar.

- [ ] **Step 1: Implement `FastingViewModel.kt` & `FastingScreen.kt`**
- [ ] **Step 2: Implement `BodyViewModel.kt` & `BodyScreen.kt`**
- [ ] **Step 3: Implement `SettingsViewModel.kt` & `SettingsScreen.kt`**
- [ ] **Step 4: Wire all 3 screens cleanly in `AppNavHost.kt` (removing any placeholders)**
- [ ] **Step 5: Run full unit test suite & compile**

Run: `.\gradlew.bat testDebugUnitTest compileDebugKotlin`
Expected: PASS with zero errors.

- [ ] **Step 6: Commit fasting, body & settings**

```powershell
git add app/src/main/java/com/jlsw/calorietracker/ui/fasting/ app/src/main/java/com/jlsw/calorietracker/ui/body/ app/src/main/java/com/jlsw/calorietracker/ui/settings/ app/src/main/java/com/jlsw/calorietracker/ui/navigation/AppNavHost.kt
git commit -m "feat(ui): implement fasting timer, body weight & measurements, and settings with JSON backup"
```

---

### Task 10: End-to-End Verification, APK Build, Manifest & Size Audit

**Files:**
- Verify only (fix any issues found in code/resources if verification reveals any).

**Interfaces:**
- Produces: Verified, installable APK at `D:\YYY\JLSW\app\build\outputs\apk\debug\app-debug.apk`.

- [ ] **Step 1: Run complete JVM unit test suite**

Run: `.\gradlew.bat testDebugUnitTest --rerun-tasks`
Expected: 100% PASS across all 10 test classes.

- [ ] **Step 2: Build clean debug APK**

Run: `.\gradlew.bat clean assembleDebug`
Expected: `BUILD SUCCESSFUL` and `app\build\outputs\apk\debug\app-debug.apk` exists.

- [ ] **Step 3: Audit APK size, permissions, and absence of bloat**

Run `aapt2 dump badging` / `aapt2 dump permissions` on `app\build\outputs\apk\debug\app-debug.apk`:
```powershell
& 'D:\Android\Sdk\build-tools\35.0.0\aapt2.exe' dump permissions 'D:\YYY\JLSW\app\build\outputs\apk\debug\app-debug.apk'
Get-Item 'D:\YYY\JLSW\app\build\outputs\apk\debug\app-debug.apk' | Select-Object FullName, @{N='SizeMB';E={[math]::Round($_.Length/1MB,2)}}
```
Expected:
- Permissions ONLY contain `INTERNET`, `CAMERA`, `ACTIVITY_RECOGNITION`, `POST_NOTIFICATIONS` (plus standard AndroidX WorkManager `WAKE_LOCK` / `ACCESS_NETWORK_STATE` / `RECEIVE_BOOT_COMPLETED` / `FOREGROUND_SERVICE` merged permissions if any — inspect and verify ZERO spyware/overlay/location/storage/package-query permissions!).
- APK size is compact (target ~10–25 MB debug APK with zero commercial SDK bloat).

- [ ] **Step 4: Verify clean git status (`*.apk` and `local.properties` untracked/ignored)**

Run: `git status --short`
Expected: Clean working tree.
