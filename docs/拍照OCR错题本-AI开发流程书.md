# 拍照 OCR 智能错题本 · AI 开发流程书

> 版本 v1.0 ｜ 2026-11-18
> 适用：**ZCode 写代码 / 跑命令** + **Android Studio 调试 / 真机验证**
> 配套：[拍照OCR智能错题本-开发计划书.md](./拍照OCR智能错题本-开发计划书.md)
> 想让 AI 一次接手连续开发：用 [拍照OCR错题本-AI自动开发执行书.md](./拍照OCR错题本-AI自动开发执行书.md)（自主推进版；本文是人工逐卡版）

---

## 10 秒版

1. AI **一次只做一张任务卡**，做完停下，不自动开始下一张。
2. 每张卡必须有**可执行的验收命令**，并贴真实输出。
3. 相机 / 权限 / 通知 / 打印 / 手感 / 准确率 → 一律只报「**待手测**」，不得声称已验证。
4. 只在 `android-pro/` 里读写；`D:\Project\university` 下其他目录一律不碰。
5. 不新增白名单外依赖、不升级 AGP/Kotlin/Compose。
6. 不编造结果。跑不了就说跑不了。

---

## 0. 这份文档怎么用

### 0.1 人类只做三件事

| 职责 | 具体动作 | 频率 |
|---|---|---|
| **定范围** | 确认 `TASKS.md` 的卡片顺序，拒绝计划外功能 | 每周一次，10 分钟 |
| **真机验证** | 按 AI 给的手测清单在 Android Studio 跑一遍，按模板回报 | 每张真机卡 |
| **拍板** | 架构变更、新依赖、版本升级、数据库迁移 | 按需 |

其余全部交给 AI：写代码、跑测试、改文档、出 APK、写提交信息。

### 0.2 AI 只做一件事

> 按 `TASKS.md` 的顺序，**一次完成一张卡**，自证到当前环境能自证的最高级别，然后停下等指令。

### 0.3 文件地图（AI 每次会话按此顺序读）

| 文件 | 作用 | 谁维护 |
|---|---|---|
| `AGENTS.md` | 铁律 + 汇报格式，每次会话必读 | 人类定稿，AI 不得改 |
| `docs/AI开发流程书.md` | 本文件，完整规程 | 人类定稿 |
| `docs/TASKS.md` | 任务卡与状态，唯一工作来源 | AI 更新状态，人类改顺序 |
| `docs/PROGRESS.md` | 会话日志，跨会话的记忆 | AI 每次追加 |
| `docs/DECISIONS.md` | 架构决策记录（ADR 精简版） | AI 提议，人类确认 |
| `docs/BACKLOG.md` | 计划外想法，只记不做 | AI 追加 |

> **规则**：`TASKS.md` 之外的需求不构成开工理由。有想法 → 写 `BACKLOG.md` → 继续当前卡。
>
> **首次开工的引导**：若 `android-pro/docs/` 已预置两份文档，直接读工程内副本；否则按 §13.1 的 GOAL 从 `D:\Project\search` 读取并复制进来，此后以工程内副本为准。

---

## 1. 角色边界

### 1.1 人类不可委托的（AI 不许代劳）

| 事项 | 原因 |
|---|---|
| 在真机上点一遍相机、权限、通知、打印 | AI 无法感知真实交互与系统弹窗 |
| 判断切题准不准、录入顺不顺手 | 这是产品判断，不是编译问题 |
| 决定要不要加功能 / 改范围 | 范围只能由人守 |
| 管理 API Key、keystore、签名 | 凭据不进 AI 上下文 |
| 批准新依赖、版本升级、数据库迁移 | 影响面大，必须人拍板 |

### 1.2 AI 可独立完成的

- Kotlin 代码、Gradle 配置、资源文件、单元测试
- `./gradlew` 构建、测试、lint、生成 APK
- 读 logcat、读崩溃栈、定位编译错误
- 写文档、写提交信息、更新任务状态
- 用 `adb` 安装 APK / 拉日志（只读为主）

### 1.3 明确不做

- AI **不操控 Android Studio 的图形界面**，也不创建/删除 AVD。
- AI **不复制工程到别处**，不建"临时副本"绕过编译错误。
- AI **不代替人类下结论**："能用/没问题/应该可以" 不属于 AI 的词汇。

---

## 2. 项目坐标（先钉死，避免 AI 迷路）

### 2.1 路径

```
工程根：D:\Project\university\android-pro
```

| 规则 | 说明 |
|---|---|
| 只在此目录内读写 | `D:\Project\university` 下的其他目录（`android_class`、`实训`、`算法设计`、`在线超市管理系统` 等）与项目无关，**禁止读取、修改、删除** |
| 全 ASCII、无空格、短路径 | 避免 NDK / CMake / Gradle 的 Windows 路径问题；模块名短（`core/ocr` 而不是 `core/ocr-recognition-engine`） |
| 不放 OneDrive / 同步盘 | 同步进程会锁文件，导致 Gradle 随机失败 |
| `local.properties` 不进 git | 里面是本机 SDK 路径 |

### 2.2 版本基线

| 项 | 取值 | 纪律 |
|---|---|---|
| JDK | Android Studio 内置 JBR（≥17） | 命令行 `java -version` 必须与 AS 一致；不一致先修环境，不改工程 |
| Gradle | 只用 wrapper（`./gradlew`） | 不装系统 Gradle，不用 `gradle` 命令 |
| AGP / Kotlin / Compose | **以 Android Studio 新建工程模板为准** | 本文件不锁版本号；升级必须单独一张卡，并由人类在 AS Sync 通过 |
| `minSdk` | 26 | 定死 |
| `compileSdk` / `targetSdk` | 跟随 AS 模板 | 不为追新而改 |
| 包名 | 自定，建议 `com.<你的名字>.cuotiben` | 一次性定死，后期不改 |
| 语言 / UI | Kotlin + Jetpack Compose + Material 3 | 不混用 XML 布局 |

### 2.3 标准命令（Git Bash）

```bash
cd /d/Project/university/android-pro

./gradlew :app:assembleDebug          # L1 编译
./gradlew test                        # L2 全部单元测试
./gradlew :core:segmentation:test     # L2 单模块
./gradlew :app:lintDebug              # 静态检查
adb install -r app/build/outputs/apk/debug/app-debug.apk   # 装到已连接设备
adb logcat -d -s CuotiBen:V AndroidRuntime:E | tail -100    # 拉日志
```

> 如果 `./gradlew` 在 Git Bash 里异常，用 `cmd //c gradlew.bat <task>`，**不要在工程里加自定义脚本绕过**。
> **AS 正在构建时不要跑 gradlew**（Windows 文件锁）。遇到 `Unable to delete directory` / `Could not lock`：让人类停掉 AS 的构建，重试一次；仍失败就报告，不要连试。

---

## 3. 一次会话的标准动作（7 步）

| 步 | 动作 | 时间盒 | 产出 |
|---|---|---|---|
| 1 | 读 `AGENTS.md` → `PROGRESS.md` 末尾 → `TASKS.md` 当前卡 | ≤ 2 min | — |
| 2 | **复述**：目标 / 验收 / 将改哪些文件（≤ 5 行） | ≤ 1 min | 一段话 |
| 3 | **计划**：≤ 5 步，写进 `PROGRESS.md` 本次条目 | ≤ 2 min | 计划 |
| 4 | **实现**：小步改，每 30 分钟能编译一次 | 主体 | 代码 |
| 5 | **验证**：跑验收命令，记录真实输出 | ≤ 10 min | 命令 + 结果 |
| 6 | **提交**：一个逻辑一个 commit；更新 `TASKS.md` 状态 | ≤ 3 min | commit hash |
| 7 | **汇报**：按 §6.3 模板，停下 | ≤ 3 min | 汇报 |

**硬性上限**：
- 一次会话**只允许一张卡**。
- 单次 diff 建议 < 600 行；超过说明卡没拆好，停下来拆卡。
- 单卡实际耗时 > 预估 1.5 倍 → 停，写清楚卡在哪，交人判断。
- **唯一例外**：D0 开工包（T-00~T-03）允许一次做完——四件都是脚手架，拆开反而增加往返。

### 3.1 上下文管理（AI 会忘，文件不会）

每次会话结束，`PROGRESS.md` 追加固定的四行：

```markdown
## 2026-11-18 / T-11 切题测试集
- 做了：新增 10 个 fixture，Segmenter v0 通过 8/10
- 验证：L2 `./gradlew :core:segmentation:test` → 8 passed, 2 failed
- 遗留：双栏用例失败，已拆 T-11b
- 下一卡：T-11b（不要自动开始）
```

> 新会话只读最后一条 + `TASKS.md`，不复述全部历史。`PROGRESS.md` 超过 300 行时，人类归档一次。

---

## 4. 任务卡制度

### 4.1 卡片模板（`TASKS.md` 里的每一条）

```markdown
### T-32 纸张四角检测
- 为什么现在做：没有校正就没有稳定 OCR
- 输入：Bitmap（相机/相册）
- 输出：Quad(四个角点) + 置信度；检测失败返回 null
- 影响范围：core/image（只改这个模块 + 它的测试）
- 验收命令：./gradlew :core:image:test
- 手测步骤：无（合成图可覆盖）；真机效果并入 T-33 验证
- 禁止：引入新依赖；改 UI；动 core/ocr
- 预估：1 天
- 依赖：T-31
- 状态：TODO
```

### 4.2 状态机

```
TODO ──▶ DOING ──▶ DONE
            │
            └──▶ BLOCKED（等人/等设备/等决策）
```

**DONE 的四个必要条件**（缺一不可）：
1. 验收命令跑过，输出贴在汇报里；
2. 有 commit hash；
3. `TASKS.md` 状态已更新；
4. 汇报里明确标注验证级别（L1–L5）。

### 4.3 拆卡规则

出现以下任一情况，**必须拆卡**，不许硬做：

| 情况 | 拆法 |
|---|---|
| 预估 > 1 天 | 按"能独立编译通过"的边界拆 |
| 同时动 2 个以上模块 | 先接口后实现，或先 A 模块后 B 模块 |
| 同时含算法 + UI | 算法卡（可单测）+ UI 卡（需手测） |
| 一个卡里有 2 个可独立验收的结果 | 一卡一验收 |
| 需要人类先做决定 | 拆出 `BLOCKED` 卡，先做别的 |

### 4.4 排序原则（为什么是这个顺序）

1. **先做 AI 能自证的**（纯 Kotlin、Room、排版计算），后做必须真机的（相机、权限、通知）。
2. **先数据结构与算法，后界面**；界面最后拼，避免反复改。
3. **尽早上一条端到端最短链路**（内置图片 → OCR → 一题入库 → 列表可见，T-23），哪怕很粗糙。它能一次性验证 ML Kit、数据库、导航三件事。
4. **每个阶段结束必须有一个能装的 APK**，不允许出现"两周跑不起来"。

---

## 5. 验证分级与「可声称」边界

这是防止 AI 虚报的核心机制。**每条结论必须标注级别。**

| 级别 | 内容 | 谁来验证 | AI 能否自证 |
|---|---|---|---|
| **L1** | 编译通过、APK 产出 | AI | ✅ 能 |
| **L2** | JVM 单元测试（算法、DAO、排版计算） | AI | ✅ 能 |
| **L3** | Robolectric / Compose UI 测试 | AI | ⚠️ 部分（不稳，失败先怀疑环境） |
| **L4** | 真机功能：相机、权限、文件、通知、打印、OCR 实际效果 | **人类** | ❌ 不能 |
| **L5** | 体验与准确率：切题对不对、录入快不快、排版好不好看 | **人类** | ❌ 不能 |

### 5.1 固定措辞（照抄，不要自由发挥）

| 场景 | 必须这样写 |
|---|---|
| 编译过了 | `L1 通过：BUILD SUCCESSFUL（命令 + 耗时）` |
| 单测过了 | `L2 通过：12 passed / 0 failed` |
| 只写了代码没跑 | `未验证（未执行构建）` |
| 需要真机 | `L4 待手测：步骤见下` |
| 环境缺东西 | `无法验证：缺少 <SDK/设备/依赖>，需要你处理` |

### 5.2 禁止的表述

- ❌「应该可以」「理论上没问题」「一般来说」
- ❌「已实现拍照功能」（实际只写了 Activity）
- ❌「测试通过」（不说跑了几条、哪条）
- ❌ 把 Robolectric 的结果说成真机验证

---

## 6. 人机交接协议

### 6.1 AI 发起手测请求的格式

```markdown
### 需要你手测：T-33 透视校正
设备：你的主力机（Android __）
准备：./gradlew :app:installDebug 已装好

1. 打开 App → 点「+」→ 拍照
2. 对一张 A4 纸（有字）拍，纸要占画面 2/3
3. 观察：四角是否贴合纸边？拖动角点是否跟手？
4. 点「确认」→ 看结果图是否方正、文字是否被拉伸

预期：角点误差 < 5% 边长；拉伸后文字比例正常
失败时请给我：截图 + `adb logcat -d -s CuotiBen:V | tail -50`
```

**要求**：步骤 ≤ 5 步、每步可观察、明确"失败时抓什么"。不要写"你试一下看看"。

### 6.2 人类回报格式（复制粘贴即可）

```markdown
T-33 手测结果
设备：Pixel 7 / Android 15
1. 正常
2. 正常
3. 角点偏移约 1cm，右下角拖不动
4. 结果图右上角被裁掉
日志：<粘贴>
```

### 6.3 AI 汇报格式（每张卡结束必须用）

```markdown
任务：T-33
状态：DONE / PARTIAL / BLOCKED
改动：<文件列表，标注新增/修改>
验证：L2 通过（命令 + 通过数）；L4 待手测
手测：<步骤或"无">
风险/遗留：<没有就写"无">
建议下一卡：T-34（等你确认，不自动开始）
```

### 6.4 阻塞处理

- 需要真机但人类不在 → 标 `BLOCKED`，**转做标注 `[无需真机]` 的卡**。
- 不许"先假装通过"继续往下做。
- 同一张卡被阻塞超过 2 次 → 人类必须介入，判断是拆卡还是换顺序。

### 6.5 Android Studio 协作五条

1. AI 改完**依赖/插件/SDK 版本**后，人类必须在 AS 里 **Sync + Build 一次**，AI 才能继续下一卡。
2. AI 不改 `.idea/`、不改 `local.properties`、不提交 `build/`。
3. AI 不跑 `gradlew --stop` 去抢构建锁；遇到锁先让人停构建。
4. 出现 **AS 能跑、命令行不能跑**（或反之）→ 先对齐 JDK 与 Gradle JDK 设置，不要改代码。
5. 人类在 AS 用断点/Profiler 得到的信息，贴给 AI 时请带上**类名 + 方法 + 行号**。

---

## 7. 代码规范（够用就好）

### 7.1 分层与依赖方向

```
feature → domain ← data
             ↑
        ocr / image / export / ai（都是 domain 的适配器）
```

- `core/domain` 不依赖 Android 框架（除 `Parcelable` 外）。
- `Segmenter` 必须是**纯 Kotlin 纯函数**：`OcrPage → List<QuestionDraft>`，不碰 `Bitmap`、不碰 `Context`。
- UI 层不直接调 `OcrEngine` / DAO，一律走 UseCase 或 Repository。

### 7.2 协程与线程

| 规则 | 说明 |
|---|---|
| 只在 `viewModelScope` / `WorkManager` 里起协程 | 禁止 `GlobalScope` |
| IO 显式切 | `withContext(Dispatchers.IO)` 包住数据库、文件、Bitmap 解码 |
| 不阻塞主线程 | 主线程只做 UI 状态变更 |
| 取消要传播 | 不在 `catch` 里吞 `CancellationException` |
| 一次性事件用 `Channel`/`SharedFlow` | 不用 `LiveData` 混搭 |

### 7.3 Bitmap 三律（这个项目最容易 OOM）

1. **解码必须采样**：先 `inJustDecodeBounds` 算 `inSampleSize`，长边目标 ≤ 1600px。
2. **不把 Bitmap 放进 ViewModel / 数据库 / 静态变量**；用文件路径 + 按需加载。
3. **用完即释放**：大图处理完 `recycle()`（确认无引用后），列表用缩略图（≤ 256px WebP）。

### 7.4 错误处理

- 不写 `catch (Throwable) {}`；不吞异常。
- 可恢复错误用 `Result<T>`；不可恢复用异常 + 顶层兜底。
- 用户可见错误必须是**人话**（"图片太大，换一张试试"），技术细节进日志。
- OCR / AI 失败**不得阻塞**保存流程。

### 7.5 日志与隐私

- 统一 tag：`CuotiBen`。
- **禁止**打印题干全文、图片路径中的用户名、API Key、请求体。
- 开发期用 `Log.d`，提交前把调试日志删掉或降到 `Log.v`。

### 7.6 资源与 Compose

- 所有用户可见文案进 `strings.xml`，不硬编码中文。
- Compose：状态上提、`LazyColumn` 必须给稳定 `key`、不在组合中做 IO。
- 颜色/字号走主题，不散落魔法值。

---

## 8. Git 与工程纪律

### 8.1 分支与提交

| 项 | 规则 |
|---|---|
| 主分支 | `main` 永远可编译 |
| 分支 | `task/T-33-perspective`，短生命周期，完成后合回 `main`（`--no-ff`） |
| 提交 | 一个逻辑一个 commit；信息格式见下 |
| 标签 | 每个阶段结束打 `w2`、`w3`…；自用可装版本打 `v0.1` |
| 禁止 | `push --force`、`reset --hard` 已提交内容、`rebase` 已合并分支 |

```text
T-33: 实现透视校正与手动拖角

- 新增 QuadDetector，合成图单测 6 例
- 新增 CropEditor 页面，角点可拖拽
- 修复：采样后 EXIF 方向丢失

验证：L2 6 passed；L4 待手测
```

### 8.2 `.gitignore` 必须包含

```gitignore
*.iml
.gradle/
local.properties
.idea/
build/
captures/
.externalNativeBuild/
.cxx/
*.apk
*.aab
*.jks
*.keystore
```

### 8.3 依赖白名单

**只有下面这些可以按卡引入**；清单外的库，必须人类书面同意（在 `DECISIONS.md` 记一条）。

```
androidx.core / lifecycle / activity-compose
compose-bom / material3 / navigation-compose
room-runtime / room-ktx / room-compiler(KSP)
hilt-android / hilt-compiler / hilt-navigation-compose
camerax-core / camera2 / lifecycle-view / view
datastore-preferences
work-runtime-ktx
paging-runtime / paging-compose
kotlinx-coroutines-android / kotlinx-serialization-json
okhttp
opencv（Android SDK）
mlkit text-recognition-chinese
junit / truth / turbine / coroutines-test / robolectric
compose ui-test-junit4
```

引入时必须说明三件事：**体积增量、许可证、最近一次发布/维护状态**。

### 8.4 数据库纪律

- 从 v0.1 起**禁止 `fallbackToDestructiveMigration`**（自用没有云备份，删库 = 全丢）。
- 改 schema 必须：升版本号 + 写迁移 + 迁移测试 + 人类先导出一次备份。
- 迁移前自动备份到 `/Documents/错题本备份/`，由人类确认存在。

### 8.5 版本升级

- AGP / Kotlin / Compose / Gradle 升级 = **独立一张卡** + 人类在 AS Sync 通过 + 打 tag。
- 升级卡里必须包含"回滚方式"（改回哪个 commit）。

---

## 9. 阶段路线与 Gate（10 周）

| 周 | 卡片 | 交付 | Gate（人类确认） | AI 可自证 |
|---|---|---|---|---|
| **D0**（0.5–1 天） | T-00 ~ T-03 | 环境报告、多模块空壳、4 个空 Tab、规范文件、verify 脚本 | 能装、能启动、`git status` 干净 | L1 |
| **W1** | T-10 ~ T-14 | 切题器 v0 + 10 个 fixture、ML Kit 探针页、包体/耗时数据 | 3 页真实试卷切题可用率 ≥ 70%，CER ≤ 8% | L2 + L4 手测 |
| **W2** | T-20 ~ T-23 | Room v1、主题、导航、**垂直切片**（内置图 → OCR → 入库 → 列表） | 冷启动 → 列表能看到那道题 | L1/L2 + L4 |
| **W3–W4** | T-30 ~ T-35 | CameraX、相册、四角检测、透视、增强、图片存储 | 20 张实拍校正无形变 | L2 + L4 |
| **W5–W6** | T-40 ~ T-44 | OCR 抽象与实现、预处理、切题接入、结果页、编辑页、入库 | 20 页端到端，单题 ≤ 15s | L1/L2 + L4 |
| **W7** | T-50 ~ T-53 | 列表、详情、搜索、标签、回收站 | 1000 条假数据 60fps | L2 + L4 |
| **W8** | T-60 ~ T-62 | SM-2、今日队列、复习 UI、提醒 | 跨日调度正确 | L2 + L4 |
| **W9** | T-70 ~ T-73 | PDF 排版、打印、备份恢复、AI 入口 | 打印无裁切；AI 未配置不影响主流程 | L2 + L4 |
| **W10** | T-80 ~ T-81 | 空态/错误态/深色/性能、自用 7 天修复 | 切题修正率 < 40%，单题 ≤ 12s，无崩溃 | L1/L2 + L5 |

> D0 的骨架只是"能跑的空壳"；正式的模块化装配在 W2 完成。两处不重复。

---

## 10. 红线清单（不该做什么）

### A. 数据与安全

1. **不读写 `android-pro/` 之外的文件**。`D:\Project\university` 下的其他课程/项目目录一律不碰。
2. **不执行破坏性命令**：`rm -rf`、`git reset --hard`、`git clean -fdx`、`adb shell rm`、`DROP TABLE`。
3. **不删除或覆盖用户数据**（图片、数据库、备份）。要动先导出，再动。
4. **不提交**密钥、keystore、`local.properties`、试卷照片、签名文件。
5. **不在开发期调用任何外部 API**；AI 功能只在用户点按钮时发生。

### B. 范围

6. **不做 `TASKS.md` 之外的功能**；想法写 `BACKLOG.md`，不动手。
7. **不擅自改产品决策**（科目体系、复习算法、导出样式、切题兜底交互）。
8. **不并行做多张卡**；不做"顺手重构"；发现该重构 → 记 backlog。
9. **不引入白名单外依赖**；不在同一张卡里既加依赖又加功能。

### C. 工程

10. **不升级** AGP / Kotlin / Compose / Gradle；升级必须单独卡。
11. **不用** `fallbackToDestructiveMigration`，不做静默 schema 变更。
12. **不在主线程**做 IO / 解码；不用 `GlobalScope`；不吞异常。
13. **不伪造/篡改测试**；不为让测试变绿而放宽断言（除非卡片本身就是改断言）。
14. **不把 `TODO/FIXME` 留在标为 DONE 的代码里**（要么做完，要么拆卡）。
15. **不动** `.idea/`、`local.properties`、`gradle.properties` 的 JVM 参数（除非卡写明）。

### D. AI 行为

16. **不声称未验证的结论**；不写"应该可以"；不把 L1 说成 L4。
17. **build 失败不连续盲试**：同一错误改 2 次仍失败 → 停，给诊断（完整报错 + 已试方案 + 怀疑点）。
18. **不猜 API / 版本 / 路径**：查（本地依赖、官方文档）或问；不许写"看起来对"的代码。
19. **不自动开始下一张卡**；不因为"顺便"改别的模块。
20. **不修改本流程书和 `TASKS.md` 的规则来给自己放行**——只有人类能改规则。

> 违反任何一条，人类一句「**STOP，回到 TASKS**」，AI 必须停手、说明、回滚到上一个绿 commit。

---

## 11. 正向检查清单（该做什么）

### 每张卡开始前

- [ ] 我读的是 `TASKS.md` 里的哪张卡？编号念一遍。
- [ ] 验收命令是什么？现在能跑吗？
- [ ] 会改哪些文件？在哪个模块？有没有越界？
- [ ] 需要新依赖吗？在不在白名单？

### 每张卡提交前

- [ ] `./gradlew :模块:test` 或 `:app:assembleDebug` 跑过，输出是真的。
- [ ] `git diff --stat` 看一遍，没有跑题文件。
- [ ] 没有遗留 `TODO`；没有注释掉的代码。
- [ ] 没有硬编码中文；没有打印题干/Key。
- [ ] `TASKS.md` 状态已更新；`PROGRESS.md` 已追加。

### 每个阶段结束

- [ ] `assembleDebug` 出的 APK 能装、能启动。
- [ ] 打 tag；人类在 AS 里 Sync + Build 通过。
- [ ] 把"下一阶段要人类准备什么"写清楚。

---

## 12. 卡住了怎么办

| 症状 | 处理 |
|---|---|
| 编译错误改 2 次还不过 | 停。贴完整报错 + 已试方案 + 怀疑点，等人。 |
| 依赖下载失败 / 仓库超时 | 不换源、不改全局配置。报告 URL 与错误码，等人处理网络。 |
| AS 能跑、命令行不能跑 | 对齐 JDK（AS 的 Gradle JDK 设置）与 `java -version`，不改代码。 |
| 设备连不上 | `adb devices` 结果贴出来；不自行重启 adb server 超过一次。 |
| 需求有歧义 | 问，并给 2 个候选方案 + 推荐。不猜。 |
| 卡比预想大 | 停，按 §4.3 拆卡，回到 `TASKS.md`。 |
| 人类手测回报"不对" | 先复现 → 再定位 → 给最小修复；不顺手改别的。 |

---

## 13. GOAL 模板（直接复制给 AI）

### 13.1 首次开工（D0）

```text
【GOAL】D0：环境探测 + 工程骨架 + 规范文件落地

项目：拍照 OCR 智能错题本（Android / Kotlin / Compose / 个人自用）
工程根：D:\Project\university\android-pro（不存在就创建）

先读工程内预置的两份：
1. docs/拍照OCR错题本-AI开发流程书.md
2. docs/拍照OCR智能错题本-开发计划书.md
（若 docs/ 不存在，再从 D:\Project\search 读取后复制进来）

本卡只做四件事：
1. 环境探测：java -version、Android SDK 路径、adb devices、可用 AVD。只读，不改任何文件。
2. 创建多模块工程（app + core/* + feature/*），包名 com.<你的名字>.cuotiben，minSdk 26。
3. 只实现 4 个空 Tab（今日 / 错题本 / 复习 / 我的）+ Material3 主题，能编译、能启动。
4. 落地 AGENTS.md、docs/TASKS.md、docs/PROGRESS.md、docs/DECISIONS.md、docs/BACKLOG.md，以及 scripts/verify.sh。

明确不做：Room、Hilt、OCR、相机、AI 入口、任何业务逻辑。本卡只交付“能跑的空壳”。

完成标准（逐条自证）：
- L1：./gradlew :app:assembleDebug → BUILD SUCCESSFUL（贴命令与最后 20 行）
- APK 存在（贴路径与大小）
- git status 干净，至少 1 个 commit
- android-pro/ 之外没有任何新增或修改

结束后按流程书 §6.3 汇报，并给出下一卡建议。不要自动开始下一张。
```

### 13.2 日常推进（一张卡）

```text
【GOAL】继续开发：T-<编号> <卡名>

先读：AGENTS.md → docs/PROGRESS.md 最后一条 → docs/TASKS.md 中 T-<编号>。
上次进度：<粘贴 PROGRESS 最后一条>

只做这一张卡，验收命令必须真跑。完成后停下汇报，不要开始下一张。
如果需要真机，给我不超过 5 步的手测清单和失败时要抓的日志命令。
```

### 13.3 修 Bug（带手测回报）

```text
【GOAL】修 Bug：<一句话现象>

手测回报：
<粘贴人类的回报>

复现步骤：<步骤>
期望：<期望>
实际：<实际>
日志：<粘贴 logcat>

要求：先复现，再定位，给最小修复；只改相关文件；修完跑验收命令并说明影响范围。
如果判断是需求问题而不是 Bug，先告诉我，不要改代码。
```

---

## 附录 A：`AGENTS.md`（复制到工程根）

```markdown
# AGENTS.md

## 项目
拍照 OCR 智能错题本（Android / Kotlin / Compose），个人自用。
工程根：D:\Project\university\android-pro
完整规程：docs/拍照OCR错题本-AI开发流程书.md（开工前必须读）

## 每次会话开始
1. 读本文件 → docs/PROGRESS.md 最后一条 → docs/TASKS.md 当前卡
2. 用 ≤5 行复述：目标 / 验收 / 将改的文件
3. 得到确认后开工；人类说“直接做”则跳过确认

## 铁律
- 一次只做一张卡；做完停下，不自动开始下一张
- 只改 android-pro/ 内的文件；D:\Project\university 下其他目录一律不读不写
- 每张卡必须跑 ./gradlew :模块:test 或 :app:assembleDebug，并贴真实输出
- 相机/权限/通知/打印/手感/准确率只能说“待手测”，不得声称已验证
- 不新增白名单外依赖；不升级 AGP/Kotlin/Compose；不改 .idea/ 和 local.properties
- 不做 TASKS.md 之外的功能；想法写 docs/BACKLOG.md
- 不执行破坏性命令（rm -rf / git reset --hard / git clean -fdx）
- 不提交密钥、keystore、试卷照片、local.properties
- 开发期不调用任何外部 API
- 不改本文件与 TASKS.md 的规则来给自己放行

## 汇报格式
任务 / 状态 / 改动文件 / 验证（L1–L5）/ 手测步骤 / 风险与遗留 / 建议下一卡
```

---

## 附录 B：`docs/TASKS.md` 初始 backlog

```markdown
# TASKS

状态：TODO / DOING / BLOCKED / DONE
规则：一次只允许一张 DOING；DONE 必须附 commit hash 与验证级别。

| ID | 目标 | 验收 | 真机 | 依赖 | 状态 |
|---|---|---|---|---|---|
| T-00 | 环境探测（只读） | 环境报告：JDK/SDK/adb/AVD | 否 | — | TODO |
| T-01 | 多模块空壳 + 4 Tab | assembleDebug 绿；APK 可装 | 是 | T-00 | TODO |
| T-02 | 落地规范文件与 verify 脚本 | 5 个文件存在；verify.sh 可跑 | 否 | T-01 | TODO |
| T-10 | Segmenter 数据模型 + 题号正则 v0 | 单测覆盖 6 种题号样式 | 否 | T-02 | TODO |
| T-11 | 10 个 fixture + 测试 | 正常/双栏/无题号/页码/跨栏/公式行 | 否 | T-10 | TODO |
| T-12 | 行距聚类 + 分栏检测 | 双栏用例通过 | 否 | T-11 | TODO |
| T-13 | ML Kit 探针页（debug） | 选图→显示文本+耗时 | 是 | T-01 | TODO |
| T-14 | 包体与耗时实测 | 数据表：安装包/单页耗时/内存 | 是 | T-13 | TODO |
| T-20 | Room schema v1 + DAO + 迁移测试 | DAO 测试全绿 | 否 | T-02 | TODO |
| T-21 | 主题/组件骨架 | 4 Tab 视觉统一，暗色可用 | 否 | T-01 | TODO |
| T-22 | 导航接线 | 4 个页面可跳转，返回栈正确 | 是 | T-21 | TODO |
| T-23 | 垂直切片：内置图→OCR→入库→列表 | 冷启动后列表可见该题 | 是 | T-13/T-20 | TODO |
| T-30 | CameraX 预览 + 快门 + 权限 | 拍照得到 Bitmap；拒绝权限不崩 | 是 | T-22 | TODO |
| T-31 | Photo Picker 导入 | 选图成功；无权限也能用 | 是 | T-22 | TODO |
| T-32 | 四角检测（合成图单测） | 6 组合成图通过 | 否 | T-31 | TODO |
| T-33 | 透视校正 + 手动拖角 | 校正无形变；角点可拖 | 是 | T-32 | TODO |
| T-34 | 增强（灰度/自适应/去阴影） | 3 组光照对比图 | 是 | T-33 | TODO |
| T-35 | 图片存储与缩略图 | 长边≤1600；缩略图≤256KB | 否 | T-33 | TODO |
| T-40 | OcrEngine 抽象 + MlKit 实现 | 接口单测 + 真机识别 | 是 | T-23 | TODO |
| T-41 | 预处理管线（旋转/缩放） | EXIF 方向正确；长边限制生效 | 否 | T-40 | TODO |
| T-42 | 切题接入 + 结果页 | 一图多题分卡片；分割线可拖 | 是 | T-12/T-40 | TODO |
| T-43 | 合并/拆分/重框选 | 3 种修正操作可用 | 是 | T-42 | TODO |
| T-44 | 编辑页 + 入库 + OcrJob 状态机 | 杀进程后可恢复草稿 | 是 | T-20/T-43 | TODO |
| T-50 | 列表 + 详情 | 1000 条假数据 60fps | 是 | T-44 | TODO |
| T-51 | 搜索（LIKE）+ 筛选 | 中文关键词可命中 | 否 | T-50 | TODO |
| T-52 | 标签/科目管理 | 增删改查 + 过滤正确 | 否 | T-50 | TODO |
| T-53 | 回收站/软删除 | 恢复与彻底删除 | 否 | T-50 | TODO |
| T-60 | SM-2 + 今日队列 | 跨日调度单测 | 否 | T-44 | TODO |
| T-61 | 复习 UI | 三档自评写入 ReviewLog | 是 | T-60 | TODO |
| T-62 | 提醒（WorkManager + 通知） | 次日准时提醒；拒绝权限不崩 | 是 | T-61 | TODO |
| T-70 | PDF 排版引擎 | 分页/边距/缩放单测 | 否 | T-50 | TODO |
| T-71 | 打印 + 分享 | A4 实打印无裁切 | 是 | T-70 | TODO |
| T-72 | 备份/恢复（ZIP） | 导出→清空→导入后数据一致 | 否 | T-53 | TODO |
| T-73 | AiAnalyzer + 设置页 + 测试连接 | 默认关闭；未配置全流程可用 | 是 | T-72 | TODO |
| T-80 | 空态/错误态/深色/性能 | 无崩溃、无 ANR | 是 | 全部 | TODO |
| T-81 | 自用 7 天问题修复 | 按人类记录逐条关闭 | 是 | T-80 | TODO |
```

---

## 附录 C：人类 5 分钟验收法

AI 汇报后，不用读全部代码，按这五步看：

1. **看影响面**：`git diff --stat`，文件数和目录是否在卡范围内。
2. **看依赖**：`git diff` 里有没有 `build.gradle.kts` / `libs.versions.toml` 的新增。
3. **看测试**：测试文件是否真的新增，断言有没有被放宽。
4. **自己跑一遍**：`./gradlew test` 或 `assembleDebug`，30 秒。
5. **真机点一遍**：只走卡里描述的那条路径，不扩散。

出现以下任一信号，立刻叫停：

- 一次改了 10+ 个文件
- 开始加新库
- 说"应该可以"
- 做 TASKS 里没有的功能
- build 红了还在连续改

---

## 附录 D：一句话启动语（日常用）

```text
读 AGENTS.md 和 TASKS.md，做 T-12，完成按模板汇报，不要开始下一张。
```
