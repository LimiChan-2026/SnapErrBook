# 拍照OCR智能错题本 SnapErrBook

个人自用的 Android 错题本：拍照 → 端侧 OCR → 自动切题 → 人工微调 → 入库 → 间隔复习 → A4 打印。

- 包名：`com.cuotiben.app`　应用名：拍照OCR智能错题本（SnapErrBook）　minSdk 26 / targetSdk 36
- 技术栈：Kotlin 2.2.10 · Jetpack Compose (M3) · Room · CameraX · ML Kit 中文 bundle · WorkManager
- 开发规程：`docs/拍照OCR智能错题本-AI自动开发执行书.md`（最高优先级）

## 快速开始

环境：JDK 21、Android SDK（`D:\Environment\Android\SDK`）、网络可访问 Google Maven。

```bash
# 1) 本地 SDK 路径（已在仓库外，不入 git）
echo 'sdk.dir=D\:/Environment/Android/SDK' > local.properties

# 2) 构建
./gradlew :app:assembleDebug

# 3) 安装（手机开 USB 调试）
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 4) 验收
./scripts/verify.sh                # 编译 + 全部 JVM 测试
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（约 60 MB，ML Kit 中文模型占大头）。

## 当前状态

| 阶段 | 卡片 | 状态 |
|---|---|---|
| D0 | T-00 ~ T-03 | DONE |
| W1 | T-10 ~ T-12 | DONE（切题算法，L2 26 passed） |
| W2 | T-20 ~ T-23 | DONE（Room/主题/导航/垂直切片） |
| W3–W4 | T-30 ~ T-35 | DONE（相机/导入/校正/增强/存储） |
| W5–W6 | T-40 ~ T-44 | DONE（OCR/预处理/结果页/编辑入库） |
| W7 | T-50 ~ T-53 | DONE（列表/搜索/标签/回收站） |
| W8 | T-60 ~ T-62 | DONE（SM-2/复习/提醒） |
| W9 | T-70 ~ T-73 | DONE（PDF/打印/备份/AI） |
| W10 | T-80 | DONE；T-81 待人类使用记录 |

- 测试：**120 passed / 0 failed**（L2 + L3 冒烟/端到端）
- 构建：`assembleDebug`、`assembleRelease` 均绿；`lintDebug` 0 error
- 阶段 tag：`d0` `w1` … `w8`
- 真机项（相机、权限、通知、打印、手感、帧率、OCR 实际效果）见 `MANUAL_TESTS.md`，只能由人类验证

## 手动测试

接上设备后先跑一键辅助脚本（安装 + 冷启动计时 + 截图 + logcat + meminfo）：

```bash
./scripts/manual-test-helper.sh
```

然后按 `MANUAL_TESTS.md` 走 M-01 ~ M-18 共 18 条编号用例。走完回一行即可，例如：

```
1通过 2通过 3失败:列表空 其余未测
```

失败的项会开修复卡优先处理。

## 模块结构

```
:app                  Compose UI、导航、AppContainer（手工 DI）、相机/校正/结果/编辑/复习/设置
:core:segmentation    纯 Kotlin 切题（题号正则、行距聚类、分栏、归组）
:core:image           纯 Kotlin 图像算法（四角检测、透视校正、增强、EXIF）
:core:export          纯 Kotlin A4 排版（分页/边距/缩放）
:core:domain          领域模型、仓库接口、SM-2、提醒时间计算、AiAnalyzer
:core:data            Room v1（6 表）、仓库实现、备份 JSON
:core:ocr             OcrEngine 抽象 + ML Kit 中文 bundle 实现
```

依赖方向：`feature(app) → domain ← data`；算法层不依赖 Android，便于单测。

## 关键决策

见 `DECISIONS.md`（D-001 ~ D-017）。与版本相关的高频问题：

- **AGP 9.0 内置 Kotlin**：不要 apply `org.jetbrains.kotlin.android`；Compose 仅 apply `org.jetbrains.kotlin.plugin.compose`。
- **依赖分层**：Compose BOM `2026.05.01`、navigation `2.9.8`、CameraX `1.6.2`、core-ktx `1.17.0`（更高版本要求 AGP 9.1，执行书禁止升级）。
- **KSP**：AGP 9 需 `android.disallowKotlinSourceSets=false`。
- **网络**：项目 `gradle.properties` 写入本地代理 `127.0.0.1:7897`；代理端口变化要同步改。

## 数据与隐私

- 全部数据在本地：`cuotiben.db`、`files/images/`、`files/thumbs/`；备份写到 `Documents/SnapErrBookBackup/`。
- AI 默认关闭；启用后 API Key 用 Android Keystore 加密，调用前二次确认，不采纳不写入。
- 不提交 `local.properties`、keystore、试卷照片。

## 已知限制

- 包体约 60 MB（ML Kit 中文离线模型）。
- 手写体识别质量取决于 ML Kit；切题 v0 目标约 85%，其余靠结果页修正。
- 无云同步、无账号。
