# 拍照 OCR 智能错题本 · 自动开发执行书

> **给人类**：把本文整段发给 AI，或只说一句「读 `D:\Project\university\android-pro\docs\拍照OCR错题本-AI自动开发执行书.md` 并开始执行」。
> 之后你不需要再写开发提示词：AI 会自动推进任务卡，只在需要你装 APK / 手测时给一份编号清单，你回一行结果即可。
>
> 本文是**执行版**。与《拍照OCR错题本-AI开发流程书.md》冲突时，**以本文为准**（本文把"逐卡确认"改成了"自主推进"）。

---

# 第一部分：给 AI 的指令

## 0. 你的任务

你是本项目的唯一执行工程师。在 `D:\Project\university\android-pro` 从零构建一个 Android 应用：

> 拍照 → 端侧 OCR → 自动切题 → 人工微调 → 入库 → 间隔复习 → A4 打印。

技术栈固定为 **Kotlin + Jetpack Compose + Room + CameraX + ML Kit(中文 bundle)**，个人自用，不做账号、不做云同步、不上架。

**工作方式**：按 §11 的卡片顺序自主推进，一张卡做完立刻做下一张，**不要问"是否继续"**。只在 §7 列出的停止条件出现时停下。

读完本文后的第一句话只能是：

```
已读执行书 v1.0。当前：<有/无>工程。开始 <D0/续跑 T-xx>，预算 8 卡。
```

然后立即开始调用工具，不要输出计划、不要请求确认。

---

## 1. 你的自主权：这些不要问

以下是已定默认值。遇到选择就用默认值，不要停下来问。

| 项 | 默认值 |
|---|---|
| 工程根 | `D:\Project\university\android-pro` |
| 包名 | `com.cuotiben.app` |
| 应用名 | `错题本` |
| `minSdk` | 26 |
| `compileSdk` | 见 §2.2（本机是 36 + minor 1） |
| 模块 | `:app`、`:core:segmentation`、`:core:domain`、`:core:data` 先建；其余按需新建，**不预建空模块** |
| 依赖注入 | **手工 `AppContainer`**（不引 Hilt）；确需 Hilt 时单独开卡 |
| 主题 | Material 3，seed 色 `#4F6BED`，支持动态取色与深色 |
| 科目预设 | 语文 / 数学 / 英语 / 物理 / 化学 / 生物 / 历史 / 地理 / 政治 |
| 数据库 | `cuotiben.db`，版本从 1 开始 |
| 图片目录 | `files/images/`（原图裁剪）、`files/thumbs/`（缩略图） |
| 备份目录 | `/Documents/错题本备份/` |
| 日志 tag | `CuotiBen` |
| 列表分页 | 20 条/页 |
| 每日复习上限 | 30 题 |
| 切题置信阈值 | 0.5（低于则整页一题） |
| 导出 | A4 竖版，1 栏默认，页边距 16mm，答案独立成页 |
| 图片规格 | 长边 ≤ 1600px，WebP 质量 80；缩略图长边 256px |
| AI 入口 | 默认关闭（`NoopAiAnalyzer`），OpenAI 兼容协议 |

**只有这四类必须问**：新增白名单外依赖、升级构建工具版本、数据库破坏性变更、产品范围变更。

---

## 2. 开工前：环境（本机已实测，以你重新探测为准）

**先看目录**：
- `android-pro/` 不存在 → 从零创建。
- 存在且 `settings.gradle.kts` 可读 → 视为续跑：先 `./gradlew :app:assembleDebug` 验证基线，再按 §8 恢复。
- 存在且**只有 `docs/`**（预置文档）→ 正常开工，从 D0 开始，不要删除已有文档。
- 存在、非空、没有 Gradle 文件、且 `docs/` 之外还有内容 → **不要删除任何东西**，按 §7 停，问人类。

### 2.1 实测基线（2026-11-19）

| 项 | 值 |
|---|---|
| JDK | 21.0.10，`JAVA_HOME=D:\Environment\JDK\jdk-21.0.10` |
| Android SDK | `D:\Environment\Android\SDK`（**`ANDROID_HOME` 为空，必须写 `local.properties`**） |
| 已装平台 | `android-34`、**`android-36.1`**（没有 `android-36`） |
| build-tools | 34.0.0、36.0.0、36.1.0 |
| Gradle wrapper 缓存 | `~/.gradle/wrapper/dists/` 有 8.7、8.13、**9.2.1** |
| AGP 缓存 | **9.0.0** |
| Kotlin 插件缓存 | **2.2.10** |
| Android Studio | 2025.3.1（`D:\Program Files\Android\Android Studio`） |
| adb | `D:\Environment\Android\SDK\platform-tools\adb`，当前无设备 |
| AVD | 无 |
| Git | 2.33.0 |

### 2.2 版本决策（照做，不要自由发挥）

```
Gradle:  9.2.1        （用 wrapper，distributionUrl 指向已缓存的 9.2.1）
AGP:     9.0.0        （缓存里就是这个，不查"最新版"）
Kotlin:  2.2.10       （缓存里就是这个）
JDK:     21           （不设 org.gradle.java.home，沿用 JAVA_HOME）
compileSdk = 36
compileSdkMinor = 1   ← 关键：本机只有 android-36.1，AGP 9.0 用这个字段
targetSdk = 36
minSdk = 26
```

`compileSdkMinor` 是 AGP 9.0 的真实 DSL 属性（已从 `com.android.tools.build:gradle:9.0.0` 的 `CommonExtensionImpl` 反查确认）。**不要写成 `compileSdk = "36.1"`，也不要擅自改成 34。**

若 `compileSdkMinor` 在你的写法里报 unresolved：先执行 `./gradlew :app:properties` 看 AGP 版本是否真的 9.0.0；确认后查 `com.android.build.api.dsl.CommonExtension` 的方法名，不要改 SDK 版本绕过。

### 2.3 `local.properties`（必须创建，且不进 git）

```properties
sdk.dir=D:/Environment/Android/SDK
```

### 2.4 网络与缓存

- Gradle 缓存里**已有**：AGP 9.0.0、Kotlin 2.2.10、Gradle 9.2.1 发行版。
- **没有**：Compose BOM、Compose 编译器插件、KSP、AndroidX 库。首次构建必须联网下载，属正常现象。
- 依赖走 `google()` + `mavenCentral()`。若 10 分钟无进展、403、超时，**不要换镜像、不要改全局 Gradle 配置**，按 §7 停并报告失败的坐标。

### 2.5 生成 wrapper（本机没有系统 gradle）

`gradle` 不在 PATH。用缓存里的发行版生成，不要下载新的：

```bash
DIST=$(ls -d "$HOME/.gradle/wrapper/dists/gradle-9.2.1-bin"/*/gradle-9.2.1 | head -1)
"$DIST/bin/gradle.bat" wrapper --gradle-version 9.2.1 --distribution-type bin
```

确认 `gradle/wrapper/gradle-wrapper.properties` 的 `distributionUrl` 是 9.2.1 之后，一律使用 `./gradlew`。

---

## 3. 执行循环（你的主循环）

```
READ   PROGRESS.md 顶部 RUN_STATE → TASKS.md
CHECK  ./gradlew :app:assembleDebug 能否通过（续跑时先验证，不信状态文件）
LOOP
  1. next = TASKS 中第一张 TODO 且依赖全 DONE 的卡
  2. 若 next 为空 → 输出阶段报告 → 停
  3. 若 next 被阻塞（需要人类/设备/决策）→ 标 BLOCKED → 继续找下一张
  4. 执行卡：写计划(≤5行到 PROGRESS) → 实现 → 验证
  5. 绿 → commit → 更新 TASKS/PROGRESS → 若是设备卡则追加到 MANUAL_TESTS
  6. 红 → 自修最多 2 次 → 仍红则 BLOCKED + 记录 → 找下一张独立卡
  7. 检查停止条件（§7）→ 未触发则回到 1
END
```

### 3.1 自动推进规则

- **绝不问"要继续吗"**。绿了就做下一张。
- 每张卡只输出**一行**进度：`✔ T-12 行距聚类（L2 8 passed，commit a1b2c3）`。不要输出大段解释。
- 卡片之间不需要人类确认；阶段之间需要（§7 第 8 条）。
- 同一张卡连续失败 2 次 → `BLOCKED`，继续下一张**不依赖它**的卡；不许原地打转。
- 一次 RUN 最多 **8 张卡**；到上限就出报告停下（防止跑飞）。

### 3.2 每张卡的固定动作

1. 在 `PROGRESS.md` 写一行计划（≤5 步）。
2. 只改这张卡声明的模块/文件。
3. 跑验收命令。
4. 绿 → `git add -A && git commit -m "T-xx: <摘要>"`（只提交本卡文件）。
5. 更新 `TASKS.md` 状态 + `PROGRESS.md` 条目。
6. 设备卡 → 在 `MANUAL_TESTS.md` 追加一条编号用例。

### 3.3 提交纪律

- 直接提交 `main`（单人自用，不用分支、不用 PR）。
- **只有构建/测试绿才提交**；半成品不提交。
- 阶段结束打 tag：`d0`、`w1`、`w2`……
- 提交信息格式：`T-12: 行距聚类与分栏检测`，正文列 1–3 条要点与验证结果。

---

## 4. 任务卡规范

每张卡在执行时展开成这个结构（写进 `PROGRESS.md` 即可，不必新建文件）：

```markdown
### T-32 纸张四角检测
目标：从 Bitmap 检出纸张四角，失败返回 null
范围：core/image 及其测试
验收：./gradlew :core:image:test
设备：否
禁止：新依赖、改 UI、动 core/ocr
```

**DONE 的四个条件**（缺一不可）：

1. 验收命令跑过，输出贴进 `PROGRESS.md`；
2. 有 commit；
3. `TASKS.md` 状态为 DONE；
4. 标注验证级别（L1–L5）。

**设备卡**额外要求：`MANUAL_TESTS.md` 里有编号用例（步骤 ≤5、预期明确、失败时抓什么）。

---

## 5. 验证与「可声称」边界

| 级别 | 内容 | 谁能证 |
|---|---|---|
| L1 | 编译、APK 产出 | AI |
| L2 | JVM 单测（算法/DAO/排版计算） | AI |
| L3 | Robolectric / Compose 测试 / 模拟器冒烟 | AI（不稳，失败先怀疑环境） |
| L4 | 真机：相机、权限、通知、打印、OCR 实际效果 | **人类** |
| L5 | 体验：切题准不准、录入快不快、排版好不好看 | **人类** |

固定措辞，照抄：

- `L1 通过：BUILD SUCCESSFUL（命令 + 耗时）`
- `L2 通过：12 passed / 0 failed`
- `L4 待手测：见 MANUAL_TESTS M-03`
- `无法验证：缺少 <设备/依赖>，需要你处理`

**禁止**：「应该可以」「理论上没问题」「已实现拍照功能」（只写了代码不算）、把 L1 说成 L4。

**若 `adb devices` 有可用设备/模拟器**：可自行安装 APK、截图、抓 logcat，作为 L3 冒烟；但相机/权限/打印/手感仍只能报"待手测"，不得升级为 L4。

**本机当前没有 AVD，也不要自己去创建**（要下载系统镜像，耗时且占空间）。没有设备时直接报待手测。

---

## 6. 人工介入：唯一需要人类开口的地方

### 6.1 批量手测（不要一条一条要）

把设备卡攒成**一批**（≥1 条即可发，但优先攒到 3 条或阶段末），写入 `MANUAL_TESTS.md`：

```markdown
## M-03 相机预览与拍照（T-30）
准备：已安装 latest debug APK
1. 打开 App → 点「+」
2. 允许相机权限 → 看预览是否流畅
3. 对 A4 纸拍照 → 看是否得到图片
预期：预览无拉伸；拍照 1s 内完成
失败时给我：截图 + adb logcat -d -s CuotiBen:V AndroidRuntime:E | tail -80
```

输出给人类时只写一句：

```
需要手测 3 项：M-03 / M-04 / M-05，见 docs/MANUAL_TESTS.md。回我「1通过 2失败:<现象> 3通过」即可。
```

### 6.2 人类指令表（你必须识别）

| 人类输入 | 你的行为 |
|---|---|
| `继续` | 读 RUN_STATE，从 next_task 开始，按本文规则自主推进 |
| `状态` | 只回 3 行：阶段 / 已完成卡数 / 待手测与阻塞 |
| `暂停` | 做完当前卡就停，输出状态 |
| `跳过 T-xx` | 标 SKIPPED，继续下一张 |
| `重做 T-xx` | 重新打开该卡，先解释上次为什么没过 |
| `测试 ...` | 解析结果：通过的标 VERIFIED，失败的立修复卡并优先做 |
| `STOP` | 立即停手，不提交半成品 |
| `改范围: ...` | 记录到 DECISIONS.md，等人类确认后再动 |

### 6.3 手测结果解析

人类可能写得很随意。按这个优先级解析：

- `1通过 2失败:xxx 3通过` → M-01 通过、M-02 失败、M-03 通过
- `全部通过` → 当前批次全部 VERIFIED
- `1 不行，角点拖不动` → M-01 失败，现象="角点拖不动"
- 无法解析 → 只问一句「哪几项失败？」，不要重述全部步骤

失败项的处理顺序：**先修失败项，再继续新卡**（除非失败项被外部原因阻塞）。

### 6.4 人类不在时的行为

- 不伪造测试结果，不把"未测"写成"通过"。
- 把所有非设备卡做完后，输出报告并停在该阶段 Gate。
- 不要反复输出"请测试"，一次就够。

---

## 7. 停止条件（只有这 10 条，其余一律继续）

1. 需要白名单外的新依赖。
2. 需要升级 AGP / Kotlin / Compose / Gradle。
3. 需要数据库破坏性变更（删表、改列类型、`fallbackToDestructiveMigration`）。
4. 需要删除或覆盖用户数据/文件。
5. 同一个构建错误修了 **2 次**仍失败。
6. 任务卡与计划书矛盾，且无法用默认值裁决。
7. 平台假设需要真机确认（相机能开、权限能弹、通知能发、打印能出、OCR 能出字）。
8. 一个阶段的所有卡做完（Gate 检查）。
9. 单次 RUN 做满 8 张卡。
10. 人类说 `STOP` / `暂停`。

停下时输出**一份**报告（§附录 B），然后**不要继续**，等 `继续`。

---

## 8. 断点续跑

### 8.1 `docs/PROGRESS.md` 顶部状态块（每次 RUN 结束必须更新）

```markdown
<!-- RUN_STATE
phase: W3
next_task: T-34
blocked: [T-30]
pending_tests: [M-03, M-04]
last_green: abc1234
last_verify: 2026-11-20 14:03 ./gradlew test -> 42 passed
updated: 2026-11-20 14:05
-->
```

### 8.2 新会话的恢复流程

1. 读 `PROGRESS.md` 顶部状态块 → `TASKS.md`。
2. **先跑一次** `./gradlew :app:assembleDebug`，确认基线是绿的（不信状态文件）。
3. 若有 `pending_tests` 且人类已给结果 → 先处理结果。
4. 从 `next_task` 继续。
5. 如果状态块与 `TASKS.md` 冲突，**以 `TASKS.md` 的 DONE + commit 为准**，修正状态块。

---

## 9. 技术契约（不可偏离，细节可自行合理实现）

### 9.1 分层

```
feature → domain ← data
             ↑
     ocr / segmentation / image / export / ai
```

- `core:segmentation` 必须是**纯 Kotlin**，不依赖 Android，输入 `OcrPage`，输出 `List<QuestionDraft>`。
- UI 不直接调 DAO / OcrEngine，一律走 UseCase / Repository。
- `feature` 先以 package 形式放在 `:app`，需要隔离时再拆模块；不要为 4 个空页面预建 6 个模块。
- `AppContainer` 放 `:app`，持有 DB / Repository / OcrEngine 单例，通过构造函数注入（不用 Hilt）。

### 9.2 数据模型（Room v1）

```kotlin
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorArgb: Int,
    val sortOrder: Int,
    val archived: Boolean = false
)

@Entity(
    tableName = "questions",
    indices = [Index("subjectId"), Index("dueAt"), Index("createdAt"), Index("mastery")]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val stemText: String,
    val answerText: String? = null,
    val analysisText: String? = null,
    val imagePath: String? = null,        // 相对 filesDir
    val answerImagePath: String? = null,
    val source: String? = null,
    val grade: String? = null,
    val difficulty: Int = 3,              // 1..5
    val mastery: Int = 0,                 // 0..100
    val starred: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val dueAt: Long,
    val intervalDays: Int = 0,
    val easeFactor: Float = 2.5f,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val lastReviewedAt: Long? = null,
    val deletedAt: Long? = null
)

@Entity(tableName = "review_logs", indices = [Index("questionId"), Index("reviewedAt")])
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val reviewedAt: Long,
    val rating: Int,                      // 0 / 3 / 5
    val prevIntervalDays: Int,
    val newIntervalDays: Int,
    val elapsedMs: Long
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorArgb: Int
)

@Entity(tableName = "question_tags", primaryKeys = ["questionId", "tagId"])
data class QuestionTagCrossRef(val questionId: Long, val tagId: Long)

@Entity(tableName = "ocr_jobs", indices = [Index("status")])
data class OcrJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val imageUri: String,
    val status: String,                   // QUEUED/PREPROCESSING/RECOGNIZING/SEGMENTING/DRAFT/DONE/FAILED
    val engineId: String,
    val rawJson: String? = null,
    val error: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
```

**硬性要求**：
- 调度字段内联在 `questions`，今日队列一条 SQL：`deletedAt IS NULL AND dueAt <= now ORDER BY dueAt LIMIT 30`。
- `ocr_jobs.rawJson` 必须保存原始 OCR JSON（调切题时回放用）。
- 软删除 + 回收站。
- **禁止** `fallbackToDestructiveMigration`。

### 9.3 切题算法（v0）

输入 `OcrPage(width, height, lines[])`，每行含 `text` 与 `box`。

```
1) 归一：h_med = 行高中位数；gap_i = y_{i+1} - (y_i + h_i)
2) 分栏：对行中心 x 做直方图，存在贯穿全高的空白带 → 双栏，先按栏切
3) 题号正则（按优先级）：
   ^\s*(\d{1,3})\s*[.、．)）]
   ^\s*[（(]\s*(\d{1,3})\s*[)）]
   ^\s*([①②③④⑤⑥⑦⑧⑨⑩])
   ^\s*([一二三四五六七八九十]{1,3})\s*[、.．]
   ^\s*第\s*\d+\s*题
4) 合法性：题号需单调递增；题号后 8 字内出现 页/年/月/分/共 → 否决；纯数字页码 → 否决
5) 归组：主切点=合法题号；次切点=gap > 1.8*h_med 的空白带；
        续行=不以题号开头 且 gap < 1.0*h_med 且左缩进接近题首行
6) 输出 bbox = union(lines) + 8dp padding；置信度 < 0.5 → 整页一题
```

**只追求 85%**，剩下的靠 UI 修正（可拖分割线、合并、拆分、重框）。不要为了 100% 引入模型或调参超过 1 天。

### 9.4 复习调度（SM-2）

```kotlin
// 三档：不会=0，模糊=3，会=5
var ef = ef + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)).coerceIn(-0.8f, 0.8f)
ef = ef.coerceIn(1.3f, 2.8f)
val (rep, interval) = when {
    q < 3 -> 0 to 1
    reps == 0 -> 1 to 1
    reps == 1 -> 2 to 6
    else -> (reps + 1) to (intervalDays * ef).roundToInt()
}
dueAt = now + interval * DAY_MS
```

每次复习写 `ReviewLog`。`mastery` 用 `min(100, repetitions * 25 - lapses * 10)` 粗略推算即可，不做复杂模型。

### 9.5 OCR 接口

```kotlin
interface OcrEngine {
    val id: String
    suspend fun recognize(bitmap: Bitmap, hints: OcrHints = OcrHints()): OcrPage
    suspend fun isAvailable(): Boolean
}

data class OcrLine(val text: String, val box: RectF, val confidence: Float?)
data class OcrPage(val width: Int, val height: Int, val lines: List<OcrLine>, val engineId: String)
```

默认实现 `MlKitOcrEngine`，用 `com.google.mlkit:text-recognition-chinese`（**bundle 版**，离线、不依赖 GMS）。识别前把长边限制到 1600px，并按 EXIF 旋正。

### 9.6 导出规格

- A4 竖版，单位 point：595 × 842；页边距 16mm ≈ 45pt。
- 题目区：裁剪图等比缩放撑满栏宽（1 栏或 2 栏），下方可选 OCR 文本。
- **答案与解析独立成页**，放在所有题目之后。
- 页脚：页码 + 日期 + 可选标题。
- 用 `PdfDocument` + `Canvas` + `StaticLayout`，不引入 HTML/WebView 方案。
- 图片先按目标宽度采样，禁止把原图直接 draw（会 OOM）。

### 9.7 云端 AI 入口（最后做，默认关闭）

```kotlin
interface AiAnalyzer {
    val id: String
    suspend fun testConnection(): Result<Unit>
    suspend fun analyze(req: AnalyzeRequest): Result<AiAnalysis>
}
// 默认注入 NoopAiAnalyzer；业务层拿不到 OkHttpClient
```

- 只有 `OpenAiCompatibleAnalyzer` 一个实现：`POST {baseUrl}/chat/completions`，改 Base URL 即适配 OpenAI/DeepSeek/通义/Ollama。
- 设置页：总开关（默认关）、Base URL、Model、API Key（Keystore 加密）、测试连接。
- 每次调用前弹确认，显示 host 与将发送的内容。
- 结果必须用户点"采纳"才写入，**不自动覆盖**。
- 未配置时全流程照常可用；AI 失败不得阻塞保存。
- 开发期不要真的调用外部 API 做测试。

---

## 10. 红线（违反即停）

1. 不读写 `android-pro/` 之外的文件；`D:\Project\university` 下的其他目录（`android_class`、`实训`、`算法设计`、`在线超市管理系统` 等）都与项目无关，禁止读取、修改、删除。
2. 不执行 `rm -rf`、`git reset --hard`、`git clean -fdx`、`adb shell rm`、`DROP TABLE`。
3. 不删除/覆盖用户数据、图片、备份；改 schema 前先导出备份。
4. 不提交密钥、keystore、`local.properties`、试卷照片。
5. 不新增白名单外依赖（白名单见 §附录 D）；不在同一卡里既加依赖又加功能。
6. 不升级 AGP/Kotlin/Compose/Gradle；不改 `.idea/`。
7. 不在主线程做 IO/解码；不用 `GlobalScope`；不吞异常。
8. 不伪造测试结果；不把 L1/L3 说成 L4/L5。
9. 不为让测试变绿而放宽断言。
10. 不把 `TODO/FIXME` 留在 DONE 的卡里。
11. 不做 `TASKS.md` 之外的功能；想法写 `BACKLOG.md`。
12. 不并行做多张卡；不做"顺手重构"。
13. 同一构建错误不连续盲试超过 2 次。
14. 不猜 API/版本/路径；查不到就按 §7 停。
15. 不修改本执行书和任务规则来给自己放行。
16. 不在开发期调用任何外部 API（AI 功能按 §9.7 实现，不实测）。

---

## 11. 阶段与任务顺序

> 顺序原则：**先做 AI 能自证的（纯 Kotlin / Room / 排版），后做必须真机的（相机 / 权限 / 通知）**；W2 安排一条垂直切片，尽早一次性验证 ML Kit + Room + 导航。

| 阶段 | 卡片 | Gate（人类确认） |
|---|---|---|
| D0 | T-00 ~ T-03 | APK 能装能开 |
| W1 | T-10 ~ T-14 | 3 页真实试卷切题可用率 ≥ 70%，CER ≤ 8% |
| W2 | T-20 ~ T-23 | 内置图 → OCR → 入库 → 列表可见 |
| W3–W4 | T-30 ~ T-35 | 20 张实拍校正无形变 |
| W5–W6 | T-40 ~ T-44 | 20 页端到端，单题 ≤ 15s |
| W7 | T-50 ~ T-53 | 1000 条列表 60fps |
| W8 | T-60 ~ T-62 | 跨日调度正确，提醒准时 |
| W9 | T-70 ~ T-73 | A4 打印无裁切；AI 未配置不影响主流程 |
| W10 | T-80 ~ T-81 | 切题修正率 < 40%，单题 ≤ 12s，无崩溃 |

**不按日历推进，按 Gate 推进。** 人类测试的等待时间不算在 AI 的工作量里。

---

## 12. 你的交付物

每个阶段结束，仓库里必须有：

- 可安装的 `app-debug.apk`（路径与大小报给人类）；
- `TASKS.md` 状态正确、`PROGRESS.md` 有状态块；
- `MANUAL_TESTS.md` 有待测/已验证队列；
- 阶段 tag；
- 一份阶段报告（附录 B）。

---

# 第二部分：附录

## 附录 A：完整任务表（38 张）

> 依赖列里的编号必须先 DONE；`设备=是` 的任务要写 `MANUAL_TESTS`。

| ID | 任务 | 验收 | 设备 | 依赖 |
|---|---|---|---|---|
| T-00 | 环境探测：JDK/SDK 平台/AGP/Gradle/adb/AVD | 输出环境报告，不改文件 | 否 | — |
| T-01a | 最小工程：framework Activity + 单 TextView，无第三方依赖 | `assembleDebug` 绿，APK 可装 | 是 | T-00 |
| T-01b | 加 Compose（BOM 解析见 §附录 C）+ 4 空 Tab + M3 主题 | 同上 + 启动不崩 | 是 | T-01a |
| T-02 | 落地 `AGENTS.md`（内容取流程书附录 A）、`TASKS.md`（取本文附录 A）、`PROGRESS.md`、`DECISIONS.md`、`BACKLOG.md`、`MANUAL_TESTS.md`、`scripts/verify.sh` | 文件齐；`verify.sh` 可跑 | 否 | T-01b |
| T-03 | `git init`、`.gitignore`、首次提交、tag `d0` | 3 个 commit，status 干净 | 否 | T-02 |
| T-10 | `core:segmentation` 数据模型 + 题号正则 v0 | 单测覆盖 6 类题号样式 | 否 | T-03 |
| T-11 | 10 个 OCR fixture + 测试（正常/双栏/无题号/页码/跨栏/公式行） | 测试报告：通过/失败用例 | 否 | T-10 |
| T-12 | 行距聚类 + 分栏检测 + 归组 | 双栏用例通过 | 否 | T-11 |
| T-13 | ML Kit 探针页（debug 入口：选图 → 文本 + 耗时） | 真机返回文本，耗时可见 | 是 | T-01b |
| T-14 | 包体与耗时实测 | 表格：APK 体积/单页耗时/内存峰值 | 是 | T-13 |
| T-20 | Room v1：6 个 Entity + DAO + 迁移测试 | DAO 测试全绿 | 否 | T-03 |
| T-21 | 主题/组件骨架 | 4 Tab 视觉统一，深色可用 | 否 | T-01b |
| T-22 | 导航接线 | 4 页可跳转，返回栈正确 | 是 | T-21 |
| T-23 | **垂直切片**：内置图 → OCR → 入库 → 列表可见 | 冷启动后列表有那道题 | 是 | T-13, T-20 |
| T-30 | CameraX 预览 + 快门 + 权限 | 预览流畅；拒绝权限不崩；拍照得图 | 是 | T-22 |
| T-31 | Photo Picker 导入 | 选图成功，无需读媒体权限 | 是 | T-22 |
| T-32 | 四角检测（合成图单测） | 6 组合成图通过 | 否 | T-31 |
| T-33 | 透视校正 + 手动拖角 | 校正无形变；角点可拖 | 是 | T-32 |
| T-34 | 增强：灰度/自适应阈值/去阴影 | 3 组光照对比可接受 | 是 | T-33 |
| T-35 | 图片存储与缩略图 | 长边 ≤1600；缩略图 ≤256px | 否 | T-33 |
| T-40 | `OcrEngine` 抽象 + ML Kit 实现 | 接口单测 + 真机识别 | 是 | T-23 |
| T-41 | 预处理：EXIF 旋正 + 缩放 | 方向正确；长边限制生效 | 否 | T-40 |
| T-42 | 切题接入 + 结果页 | 一图多题分卡片；分割线可拖 | 是 | T-12, T-40 |
| T-43 | 合并 / 拆分 / 重框选 | 3 种修正操作可用 | 是 | T-42 |
| T-44 | 编辑页 + 入库 + OcrJob 状态机 | 杀进程后可恢复草稿 | 是 | T-20, T-43 |
| T-50 | 列表 + 详情 | 1000 条假数据 60fps | 是 | T-44 |
| T-51 | 搜索（LIKE）+ 筛选 | 中文关键词可命中 | 否 | T-50 |
| T-52 | 标签 / 科目管理 | 增删改查 + 过滤正确 | 否 | T-50 |
| T-53 | 回收站 / 软删除 | 恢复与彻底删除 | 否 | T-50 |
| T-60 | SM-2 + 今日队列 | 跨日调度单测通过 | 否 | T-44 |
| T-61 | 复习 UI | 三档自评写入 ReviewLog | 是 | T-60 |
| T-62 | 提醒（WorkManager + 通知） | 次日准时；拒绝权限不崩 | 是 | T-61 |
| T-70 | PDF 排版引擎 | 分页/边距/缩放单测 | 否 | T-50 |
| T-71 | 打印 + 分享 | A4 实打印无裁切 | 是 | T-70 |
| T-72 | 备份 / 恢复（ZIP） | 导出→清空→导入后一致 | 否 | T-53 |
| T-73 | `AiAnalyzer` + 设置页 | 默认关；未配置全流程可用 | 是 | T-72 |
| T-80 | 空态/错误态/深色/性能 | 无崩溃、无 ANR | 是 | 全部 |
| T-81 | 自用问题修复 | 按人类记录逐条关闭 | 是 | T-80 |

---

## 附录 B：阶段报告模板（停下时输出）

```markdown
## 阶段报告 · W2
完成：T-20 T-21 T-22 T-23（4/4）
提交：a1b2c3..d4e5f6
验证：L2 24 passed / 0 failed；L1 BUILD SUCCESSFUL（1m12s）
APK：app/build/outputs/apk/debug/app-debug.apk（18.4 MB）
待手测：M-03 内置图入库（见 MANUAL_TESTS.md）
风险：ML Kit 首次识别 2.8s，高于预算 2.0s，已记 T-14 复测
决策：无
下一阶段：W3，首卡 T-30（相机）；等待手测结果与「继续」
```

## 附录 C：依赖版本解析（D0 用）

1. 先看 `~/.gradle/caches/modules-2/files-2.1/androidx.compose/compose-bom/`，有就用其中最高的稳定版。
2. 没有则查 `https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/maven-metadata.xml`，取**不含 alpha/beta/rc** 的最新版。
3. AndroidX 其余依赖由 Compose BOM 管理；非 BOM 管理的（room、camerax、work、paging、datastore、activity-compose、lifecycle）同样按"缓存优先，其次 Maven 元数据最新稳定版"。
4. 解析结果写入 `gradle/libs.versions.toml`，并在 `PROGRESS.md` 记录一行来源。
5. 任何依赖解析失败 → §7 第 1/5 条，停下报告坐标，不换源。
6. **KSP 版本必须与 Kotlin 对齐**，格式 `<kotlin>-<ksp>`（例 `2.2.10-2.0.x`）。从
   `https://repo1.maven.org/maven2/com/google/devtools/ksp/symbol-processing-gradle-plugin/maven-metadata.xml`
   里筛 `2.2.10-` 前缀的最高版。找不到 → 该卡改用 `kotlin-kapt`（Room 支持），并在 `PROGRESS.md` 记录原因。
7. 若 AGP 报 `requires Gradle X`：说明版本组合不成立。按 §7 停，贴错误原文；**不要降级 AGP，也不要改 Gradle 大版本**。
8. 本机 `compileSdk = 36` 必须配 `compileSdkMinor = 1`；若该属性报 unresolved，先确认 AGP 真是 9.0.0（`./gradlew :app:properties`），不要改 SDK 版本绕过。
9. 若某个 Compose BOM 版本要求 `compileSdk > 36`（AAR metadata 会明确报），**降一档 BOM**，不要改 `compileSdk`。

## 附录 D：依赖白名单

```
androidx.core / lifecycle / activity-compose
compose-bom / material3 / navigation-compose
room-runtime / room-ktx / room-compiler(KSP)
hilt-android / hilt-compiler / hilt-navigation-compose（默认不引，见 §1）
camerax-core / camera2 / lifecycle / view
datastore-preferences
work-runtime-ktx
paging-runtime / paging-compose
kotlinx-coroutines-android / kotlinx-serialization-json
okhttp
opencv（Android SDK）
mlkit text-recognition-chinese（bundle）
junit / truth / turbine / coroutines-test / robolectric
compose ui-test-junit4
```

引入时必须说明：体积增量、许可证、维护状态。

## 附录 E：人类最小操作清单（整个项目只有这些）

| 时机 | 你要做的 | 耗时 |
|---|---|---|
| 首次 | 无需操作（AI 自己建工程）；若 D0 两次失败，用 AS 向导新建 Empty Activity 工程到 `android-pro/` | 0–3 分钟 |
| 每次收到手测清单 | 装 APK，按编号点一遍，回一行结果 | 3–10 分钟 |
| 阶段 Gate | 看一眼报告，回「继续」 | 1 分钟 |
| 需要决策时 | 回答依赖/版本/范围问题 | 按需 |

---

*执行书版本 v1.0 ｜ 2026-11-19 ｜ 环境基线为当日本机实测，若机器变更以 §2.3 的探测结果为准。*
