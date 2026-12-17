# 决策记录

## D-001 AGP 9.0 内置 Kotlin
- 背景：AGP 9.0 注册了 `kotlin` 扩展，再 apply `org.jetbrains.kotlin.android` 会报 `Cannot add extension with name 'kotlin'`。
- 决策：不 apply Kotlin Android 插件；Compose 编译仍 apply `org.jetbrains.kotlin.plugin.compose:2.2.10`。
- 影响：`kotlin { compilerOptions { jvmTarget } }` 仍可用（AGP 内置 Kotlin 提供该扩展）。

## D-002 Compose BOM 2026.05.01（不是最新）
- 背景：最新稳定 BOM `2026.09.00`（Compose 1.12.1）的 AAR metadata 要求 **AGP 9.1.0+**；执行书禁止升级 AGP。
- 决策：按执行书附录 C 第 9 条降一档，使用 BOM `2026.05.01`（Compose UI 1.11.2、material3 1.4.0），编译通过。
- 记录：`2026.09.00` / `2026.06.01` 均不可用（需 AGP 9.1）；`2026.05.01` 为当前可用最高稳定 BOM。

## D-003 core-ktx 1.17.0
- 背景：`androidx.core:core-ktx:1.19.1` 要求 AGP 9.1.0+。
- 决策：降至 `1.17.0`（AGP 9.0 兼容）。

## D-004 项目级 Gradle 代理
- 背景：本机 Windows 系统代理 `127.0.0.1:7897`，Gradle 的 JVM 不读系统代理；直连 Google Maven 大文件被限速到 ~1.6 KB/s。
- 决策：在项目 `gradle.properties` 写入 `systemProp.http(s).proxyHost/Port`（只影响本项目，不改全局 `~/.gradle`）。
- 恢复条件：若代理端口变化或不需要代理，删掉这 5 行即可。

## D-005 Tab 图标使用本地 vector drawable
- 背景：`material-icons-core` 未列入依赖白名单。
- 决策：4 个 Tab 图标放 `res/drawable/ic_tab_*.xml`，零新增依赖。

## D-006 AGP 9 内置 Kotlin 下启用 KSP
- 背景：KSP 通过 `kotlin.sourceSets` 注入生成目录，AGP 9 内置 Kotlin 默认禁止。
- 决策：在项目 `gradle.properties` 设 `android.disallowKotlinSourceSets=false`（AGP 错误信息给出的官方开关），KSP 2.2.10-2.0.2 正常工作。

## D-007 navigation-compose 2.9.8
- 背景：`2.10.2` 的 AAR metadata 要求 compileSdk 37；AGP 9.0 最高 36。
- 决策：使用 `2.9.8`，功能（NavHost/返回栈/saveState）满足需求。

## D-008 ML Kit 中文 bundle
- 依赖：`com.google.mlkit:text-recognition-chinese:16.0.1`（bundle 版，模型随 APK，离线可用）。
- 体积：预计 +20 MB 左右（T-14 实测后更新）；许可：Google ML Kit 条款（非 Apache）。
- 维护：Google 官方长期维护。

## D-009 关闭 Gradle 并行
- 背景：Windows 上 `org.gradle.parallel=true` 时 `:core:data:bundleLibCompileToJarDebug` 偶发 `classes.jar` 被占用。
- 决策：项目级 `org.gradle.parallel=false`；构建稳定优先。

## D-010 Room 以 api 暴露
- 背景：`:app` 引用 `CuotiBenDatabase` 时需看到其父类 `RoomDatabase`。
- 决策：`:core:data` 用 `api(libs.androidx.room.runtime)`。

## D-011 新增 :core:image（纯 Kotlin 算法层）
- 背景：四角检测/透视校正/增强需要可单测的纯算法。
- 决策：`:core:image` 不依赖 Android（GrayImage/Quad/QuadDetector/PerspectiveWarper/Enhancer），Bitmap 转换留在 `:app`。
- 依赖白名单：无新增第三方库。

## D-012 图片存储格式
- 主图 WebP 80、长边 ≤1600；缩略图长边 ≤256；路径相对 `filesDir`，防穿越。
- Android 10+ 用 `WEBP_LOSSY`，以下用旧 `WEBP`。

## D-013 CameraX 1.6.2
- 选择 `1.6.2`（非最新 1.7.0），与 compileSdk 36 / AGP 9.0 组合可用。
- 拍照用 `OnImageCapturedCallback` + `rotationDegrees` 旋正，避免引入 exifinterface 依赖。

## D-014 新增 :core:export（纯 Kotlin 排版）
- 分页/边距/缩放全部在纯算法层，PdfDocument 渲染留在 :app，便于 JVM 单测。

## D-015 AI 配置与密钥
- 配置存 SharedPreferences；API Key 用 Android Keystore AES/GCM 加密后存储。
- 默认关闭；未配置注入 NoopAiAnalyzer，编辑页不显示 AI 按钮。
- 调用前二次确认（显示 host + 内容）；结果必须「采纳」才写入。

## D-016 Robolectric 测试使用空 Application
- 背景：`CuotiBenApplication.onCreate` 会调度 WorkManager，Robolectric 下未初始化导致测试失败。
- 决策：app 模块的 Robolectric 测试用 `@Config(application = android.app.Application::class)`，不启动真实 Application。

## D-017 OCR 引擎可替换（测试用）
- `AppContainer.ocrEngine` 改为 `var`，仅用于 Robolectric L3 端到端测试注入假引擎；生产代码不替换。
- 目的：在没有 ML Kit 运行时的 JVM 环境验证「切题结果 → 编辑 → 入库」链路。

## D-018 底部 Tab 切换不使用 saveState/restoreState
- 背景：模拟器实测发现，从「设置」点「拍照」会落到「错题」。`popUpTo(start){saveState}+restoreState` 与嵌套路由（结果页/校正页）组合时恢复了错误的 Tab 栈。
- 决策：`switchTab` 改为 `navigate(route){ popUpTo(startDestination){inclusive=false}; launchSingleTop=true }`，不再保存/恢复 Tab 状态。
- 代价：切换 Tab 不保留滚动位置/搜索词；换取返回栈可预测。
- 回归：`ResultFlowTest` 增加「保存后点拍照应回到拍照页」断言。

## D-019 单行草稿不允许拆分
- 背景：模拟器走查发现，对只有 1 行的题点「拆分」会按 bbox 折半复制出两条相同文本。
- 决策：`DraftEditor.split` 仅当草稿 ≥2 行且存在行数据时生效；结果页「拆分」按钮同步禁用。
- 回归：`DraftEditorTest.splitRejectsSingleLineDraft`；`ResultFlowTest` 改为拆分 2 行的第 2 张卡片。

## D-12 项目更名为 SnapErrBook，保留包名与数据库名（2026-12-16）

- 决定：工程名改为 `SnapErrBook`（中文名「拍照OCR智能错题本」），文件夹改为 `D:/Project/university/SnapErrBook`；`applicationId`/代码包名仍为 `com.cuotiben.app`，Room 库文件仍为 `cuotiben.db`。
- 原因：改包名会让它变成另一个 App，真机上已装的版本与数据无法自动迁移；库文件改名则 Room 会新建空库。保留二者可零成本升级。
- 影响：用户可见名称（桌面图标、备份目录、导出 ZIP 前缀、主题名、日志 tag、示例包文件名、文档与脚本路径）全部改为 SnapErrBook；代码内部标识（包名、`CuotiBenDatabase`、`cuotiben.db`）保持不变。
