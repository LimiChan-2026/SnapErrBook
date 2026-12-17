<!-- RUN_STATE
phase: D0
next_task: T-81
blocked: []
pending_tests: [M-01, M-02, M-03, M-04, M-05, M-06, M-07, M-08, M-09, M-10, M-11, M-12, M-13, M-14, M-15, M-16, M-17]
last_green: cd67bc8
last_verify: 2026-12-17 导出按学科分组：app 单测 43 passed / 0 failed / 0 skipped，lint 0 errors（真机 UI 待解锁复核）
updated: 2026-12-17 22:32
-->

# 进度

## T-81 打印与导出：题目按学科分组

- 需求（用户）：导出页题目按学科分类，点击学科再展示该学科的错题。
- ExportViewModel：加载学科与有效题目（前 1000 条），按 subjectId 分组（学科按 sortOrder、id 排序，无题学科不显示；学科缺失归「未分类」），默认全部折叠；新增 `toggleSubjectExpanded`；选择集合/全选/导出仍基于全部题目，`exportPdf` 只导出勾选题目。
- ExportScreen：LazyColumn 先渲染学科行（▸/▾ + 学科色点 + 名称 + 「已选 a / b 题」），点学科展开/收起该学科题目行（缩进 Checkbox + 题干）；顶部总计数与全选/取消全选不变；折叠不丢失已选。
- 新增字符串 `export_group_summary`、`export_uncategorized`。
- L2/L3：`ExportViewModelTest`（分组顺序、无题学科不出现、默认折叠、展开/收起、只导出所选）、`ExportSelectionFlowTest`（折叠/展开、逐题勾选联动、全选/取消全选、按钮禁用态）。`./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --offline` → BUILD SUCCESSFUL，43 passed / 0 failed / 0 skipped，lint 0 errors / 17 warnings。
- 真机：新 APK 已安装；验证时手机息屏锁屏（mWakefulness=Asleep、isKeyguardShowing=true），未做真机 UI 走查，待解锁后复核（或用户自测）。

## T-81 打印与导出：按题勾选 / 全选

- 需求（用户）：打印与导出页的「导出 PDF 并分享」支持选择需要的题目导出，或全选。
- ExportScreen：顶部「已选 X / 共 Y 道题」+「全选 / 取消全选」切换；中间可滚动题目列表，逐题 Checkbox 勾选（默认全选，保持原来一键导出全部的习惯）；空库显示「暂无可导出的题目」；未选任何题时「导出 PDF 并分享」「打印」禁用。
- ExportViewModel：加载有效题目（前 1000 条）并维护 selectedIds；`exportPdf` 只把勾选题目交给 `PdfExporter`（`writePdf` 可注入便于单测），空选择不触发。
- 新增字符串：`export_selected_count` / `export_unselect_all` / `export_empty` / `export_untitled`（移除 `export_count`）；「全选」复用 `selection_select_all`。
- L2/L3：`ExportViewModelTest`（默认全选、单题开关、全选/取消全选、只导出所选、空选择不写出）、`ExportSelectionFlowTest`（设置 → 打印与导出 → 勾选/全选/取消全选/按钮禁用态）。`./gradlew :app:testDebugUnitTest :app:lintDebug --offline` → BUILD SUCCESSFUL，43 passed / 0 failed / 0 skipped，lint 0 errors / 17 warnings。
- L4（真机 M2006J10C，adb 验证）：勾选联动（取消单题→67、全选→68、取消全选→0、单勾→1）；全选 1000 题导出 106 页 PDF（507,939 B）；取消全选后只勾 1 题导出 `cuotiben_20261217_220747.pdf` 2 页 48,688 B，分享面板弹出、页面显示「已生成 …」。

## T-81 合入同事仓库修复（xiaonaifu1/Snap-Err-Book）

- 同事仓库为独立初始化的单提交历史（45a2251，无共同祖先），以 `colleague` 远端 + `git merge --allow-unrelated-histories` 合入。
- 带入修复：拖角改用 `rememberUpdatedState(fitRect)`、画布左右留 44dp 避开系统返回手势区（CropScreen.kt）；设置页回收站副标题改用 `settings_trash_desc`（Screens.kt / strings.xml）；新增 `.gitattributes`（gradlew/*.sh 固定 LF）；README 更新构建说明（JDK 21 / SDK 36 / Release APK）。Manifest 应用类名同事也已修为 `.SnapErrBookApplication`，与本地一致。
- 冲突处理：PROGRESS.md / TASKS.md 保留本地（含 12-17 启动闪退记录与回归测试），README、代码、文案取同事版本。
- L1/L2/L3：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --offline` → BUILD SUCCESSFUL，41 passed / 0 failed / 0 skipped，lint 0 errors / 17 warnings。
- L4（用户真机手测，2026-12-17，M2006J10C，全面屏手势 navigation_mode=2，同事快照与合并后 App 代码一致）：调整边框拖动圆点跟手，贴屏幕左右边缘的角点不再被系统返回手势抢走 → **M-19 通过**。

## T-81 真机启动闪退：更名漏改 Manifest 应用类名

- 现象（M2006J10C，12-17 20:53–20:55 多次复现）：装包后启动即崩，`Unable to instantiate application com.cuotiben.app.CuotiBenApplication: ClassNotFoundException`。
- 根因：更名提交 248d754 把 `CuotiBenApplication.kt` 改为 `SnapErrBookApplication`、改了 Manifest 的 theme，但漏改 `<application android:name=".CuotiBenApplication">`；Robolectric 测试都显式 `@Config(application = ...)`，绕过了 Manifest，没拦住。
- 修复：Manifest 的 `android:name` 改为 `.SnapErrBookApplication`；新增 `ApplicationClassManifestTest`（不写 `application=`，按 Manifest 实例化）——未修前实测红灯（ClassNotFoundException），修复后绿灯。
- L1/L2/L3：`./gradlew :app:testDebugUnitTest :app:lintDebug --offline` → BUILD SUCCESSFUL，41 passed / 0 failed / 0 skipped，lint 0 errors / 17 warnings；`assembleDebug` 产物 62,101,474 B。
- L4：`adb install -r` 新包后 `am start -W` → Status ok / COLD / TotalTime 1730ms；前台 `com.cuotiben.app/.MainActivity`；首屏「拍照」正常（`build/crash-fix/screen.png`）；崩溃缓冲区无新记录（最新仍为 20:55:34 旧崩溃）。

## 示例题随仓库分发

- `docs/case` 整理为 `printed/`（36 张渲染合成纯打印）、`handwritten/`（21 张渲染合成手写作答）、`photos/`（9 张实拍样式试卷照片，含转录题干与答案）；`scripts/build_sample_backup.py` 把 66 道样题打成 App 备份包 `docs/case/snaperrbook-samples.zip`（data.json + images/ + thumbs/，3.2 MB）；同事克隆仓库后用「设置 → 备份与恢复 → 导入」即可得到示例题。导入是整体替换，README 已注明只在空库时使用。
- L3：`BackupServiceTest.repositorySampleBackupImports` 走真实导入路径校验：66 题、9 科目、66 张图片可解码、实拍样例带题干与答案、示例题干已合并折行。全量 153 passed / 0 failed。
- 开发机向真机灌样图仍用 `scripts/import_cases_to_device.py`（直接写库，保留原题）。

## T-81 真机反馈：题干小问被折成多行

计划：OCR 行拼成题干时，被排版折行的句子经常被拆成多行（如「（2）…并求出函数」与「的最大值或最小值。」各占一行），阅读体验差。
- 新增 `core:segmentation` 的 `QuestionText`，判断信号全部来自 OCR 本身、与题目内容无关：
  - 文字：上一行以句末标点（。？！；：）结尾，或下一行以小问/选项/答解标记开头（（1）/1./1)/①/A./(A)/第x问/答：/解：/证明：）→ 另起一行；
  - 位置（`joinLocated`，用 OCR 文字框）：两行空隙 > 0.7 倍行高（段落）→ 另起一行；下一行行首缩进 > 1.2 倍行高（新小问）→ 另起一行；
  - 公式：上一行是不含中文的完整公式且不以运算符/逗号结尾（如 `x² + y² = 1`）→ 不与下一行粘连；
  - 其余视为同一句折行直接拼接（中文之间不加空格，英文单词之间补空格）。
- 用真机原有的 15 道手写题原始 OCR 输出做了对照（`build/case-import-20261216-221327/backup`），暴露出「答：5」被并入题干的问题，已补答/解/证明标记规则；手写行距大的行由位置规则分开。
- 切题（`QuestionSegmenter`）与草稿重算（`DraftEditor.recompute`）统一改用该规则。
- L2：`QuestionTextTest` 6 项 + `QuestionTextGeometryTest` 6 项（紧排折行合并、段落空隙分开、缩进新项、方程不粘连、运算符后续行合并、半角编号/答解标记）；全量 152 passed / 0 failed。
- 另：新增 `scripts/import_cases_to_device.py`，把 `docs/case` 的 57 张样图（含手写版）直接写入真机数据库（备份在 `build/case-import-*/backup`）；真机上已导入 57 题 + 原有 15 题 = 72 题，详情页图片/题干/答案正常。待手测 M-22：拍照或导入后题干是否不再把一个小问拆成多行。

## T-81 真机反馈：错题与回收站多选批量删除

计划：按用户要求给错题列表加多选批量移入回收站，回收站加多选批量恢复 / 批量彻底删除。
- 数据层：`QuestionDao` 新增 `softDeleteAll / restoreAll / purgeAll`（`IN (:ids)`），仓库接口与实现同步。
- 错题列表：右上角「选择」或长按卡片进入多选；操作条显示已选数量，支持全选、删除所选、取消。删除即移入回收站，可恢复。
- 回收站：同样的多选操作条，支持全选、恢复所选、彻底删除所选（弹窗二次确认）、取消；原有单项恢复/彻底删除与清空回收站保留。
- 修复过程中发现回收站的操作条与列表原本叠在同一个 Box 里，点「全选」会穿透到第一张卡片，已改为纵向排列。
- L3：新增 `BatchDeleteFlowTest`（列表批量删除 2 题 → 回收站全选恢复 → 列表全选删除 → 回收站勾选 1 题二次确认后彻底删除）。全量 `BUILD SUCCESSFUL`，XML 汇总 140 passed / 0 failed。
- 待手测 M-21：真机错题页多选删除与回收站多选恢复/彻底删除。

## T-81 真机反馈：拖角只能动一下 / 横拍页面不旋正

计划：按真机（M2006J10C）反馈修复两个体验问题，L1/L2 回归后装机复测。
- 拖角：`CropScreen` 的 `pointerInput(fitRect, corners)` 把 `corners` 当作 key，每移动一次角点就重启手势协程，所以一次触摸只能动一下。改为 `pointerInput(Unit)`，手势回调内用 `rememberUpdatedState` 读取最新角点与画布区域。
- 横拍：拍照页锁竖屏，横握手机时页面在竖版图里是横躺的；透视校正只按四边长度输出横版图，OCR、切题与保存的题目图都继承该方向。现在 `ScanPipeline` 在首次 OCR 后按行角度（ML Kit 中文行角度，缺失时按首末字符框推断阅读方向）取多数方向，把页面顺时针旋正后重新识别；内置样图与拍照校正两条路径都改用旋正后的位图。
- 新增 `core:segmentation` 的 `PageOrientation`（6 个单测）；`OcrLine` 增加 `angle` 字段。
- L1/L2：`./gradlew :app:assembleDebug :core:segmentation:test :core:ocr:testDebugUnitTest :app:testDebugUnitTest` → `BUILD SUCCESSFUL`，XML 汇总 139 passed / 0 failed。APK 62.1 MB 已装到真机。
- 待手测 M-19：调整边框页按住一个圆点连续拖动，应跟手。待手测 M-20：横握手机拍一张竖版试卷并校正，结果页与保存的题目图应为正立竖版；真机首测出现上下颠倒：ML Kit 行角度实为顺时针约定，已改为按 `360-angle` 旋正并更新单测；竖排文字进一步改为以一行首末字符的阅读方向定旋转方向（左横拍/右横拍分别得到相反角度），ML Kit 行角度只用于倒置判断。待真机两个横拍方向各复测一次。

## T-81 录题科目与错题查找

计划：复现录题科目截断、千题分页上限及搜索符号误匹配，修复后执行回归。
- 修复前 3 项定向回归全部失败：无法在录题页选地理，1001 道题只加载前 1000 道，搜索百分号会命中无关题目。
- 代码提交 `a7c6458`。科目按原有顺序横向滚动，错题列表按每批 20 道继续加载。题干、答案及解析共用字面子串匹配规则，可检索百分号、下划线及感叹号。
- L1–L3 验收：`./gradlew :core:segmentation:test :core:domain:test :core:image:test :core:export:test :core:data:testDebugUnitTest :core:ocr:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug --offline --rerun-tasks --console=plain`。
- 输出 `BUILD SUCCESSFUL in 38s`，`119 actionable tasks: 119 executed`。XML 统计 133 项通过、0 项失败、0 项跳过。千题列表的真机帧率待测。

## T-81 草稿校对内容保护

计划：复现轻拖分割线与合并卡片时的内容丢失，修复草稿编辑，回归验证并同步说明。
- 修复前草稿编辑测试输出 `11 tests completed, 3 failed`。分割线轻拖会改回 OCR 题干，合并会遗漏后一题解析，恢复草稿后合并还会遗漏后一题的图像区域。
- 代码提交 `5588dea`。以两题原有题框的并集裁图，按卡片顺序拼接文字。分割线两侧的行归属相同时，直接保留原草稿。
- L1–L3 验收命令：`./gradlew :core:segmentation:test :core:domain:test :core:image:test :core:export:test :core:data:testDebugUnitTest :core:ocr:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug --offline --rerun-tasks --console=plain`。
- 输出 `BUILD SUCCESSFUL in 51s`，`119 actionable tasks: 119 executed`。七模块 XML 合计 131 项通过、0 项失败、0 项跳过。M-07、M-08、M-09 真机待手测。

## T-00 环境探测（DONE · 只读）
| 项 | 实测 |
|---|---|
| JDK | 21.0.10，`JAVA_HOME=D:\Environment\JDK\jdk-21.0.10` |
| Android SDK | `D:\Environment\Android\SDK`，`ANDROID_HOME` 为空（已写 `local.properties`） |
| platforms | `android-34`、`android-36.1`（无 `android-36`） |
| build-tools | 34.0.0、36.0.0、36.1.0 |
| Gradle 缓存 | 8.7、8.13、9.2.1 |
| AGP / Kotlin 缓存 | 9.0.0 / 2.2.10 |
| adb | 37.0.0，0 设备 |
| AVD | 无 |
| Git | 2.33.0 |

## T-01a 最小工程（DONE · L1）
- 关键决策：AGP 9.0 内置 Kotlin，**不 apply `org.jetbrains.kotlin.android`**（会与内置 `kotlin` 扩展冲突）。
- 验证：`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL in 4m 56s`。
- APK：`app/build/outputs/apk/debug/app-debug.apk`（845,002 B）。

## T-01b Compose + 4 Tab + M3 主题（DONE · L1）
计划：
1. 解析 Compose BOM；2. 写 `libs.versions.toml`；3. 开 `buildFeatures.compose` + compose 编译器插件；
4. M3 主题（seed `#4F6BED`、动态取色、深色）+ 4 Tab；5. 构建验证 + 手测。

过程与修复：
- 网络：dl.google.com 大文件被限速 ~1.6 KB/s → 人类更换代理；Gradle JVM 不读 Windows 系统代理，故在项目 `gradle.properties` 加 `systemProp.http(s).proxy*`（127.0.0.1:7897，见 D-004）。下载恢复。
- 依赖：BOM `2026.09.00`（Compose 1.12.1）与 `lifecycle 2.11.0` 要求 AGP 9.1 → 按附录 C 降档：BOM `2026.05.01`（Compose 1.11.2）+ `lifecycle 2.10.0`；`core-ktx` 降 `1.17.0`（D-002/D-003）。
- 图标：不使用 `material-icons-core`（白名单外），改本地 vector drawable（D-005）。
- 一次 XML 手误（sed 删 tint 行吞掉 `>`）导致 `parseDebugLocalResources` 失败，已修正。

验证：`./gradlew :app:assembleDebug` → **BUILD SUCCESSFUL in 35s**；APK 11,488,567 B。
设备：启动不崩 → **L4 待手测：见 MANUAL_TESTS M-01**（本机 0 设备、无 AVD）。

## T-02 治理文件与验收脚本（DONE · 文件齐 + 脚本可跑）
- 新增 `AGENTS.md`、`DECISIONS.md`、`BACKLOG.md`、`MANUAL_TESTS.md`、`scripts/verify.sh`；`TASKS.md`/`PROGRESS.md` 已落地。
- 验证：`./scripts/verify.sh` → `BUILD SUCCESSFUL in 2s`（`testDebugUnitTest NO-SOURCE`）。

## T-03 git 初始化（DONE）
- 提交 1 `15a9716` 骨架；提交 2 `18612da` 治理文件；提交 3 状态收尾；tag `d0`。
- `.gitignore` 覆盖 `local.properties`、`build/`、`.gradle/`、`.kotlin/`、`*.apk`、keystore。

## T-10 切题数据模型 + 题号正则（DONE · L2）
- 新模块 `:core:segmentation`（纯 Kotlin JVM，无 Android 依赖）：`OcrModels.kt`（Box/OcrLine/OcrPage/QuestionDraft）、`QuestionNumber.kt`（5 类正则 + 中文数字转换）。
- 验证：`./gradlew :core:segmentation:test` → `BUILD SUCCESSFUL in 17s`，**10 tests / 0 failed**；覆盖 阿拉伯数字（./、/．/））、全/半角括号、①..⑩、中文数字（含十一/二十/二十一）、第N题、行首空白、4 类反例。

## T-11 OCR fixtures（DONE · L2）
- `fixtures/OcrFixtures.kt`：10 个 fixture（F01 单栏 / F02 双栏 / F03 无题号 / F04 页码页眉 / F05 跨栏 / F06 公式行 / F07 中文数字 / F08 带圈 / F09 括号 / F10 混合+干扰行），带 expectedQuestionCount / expectedColumns / 题首行样式。
- `FixtureSanityTest`：5 个用例（数量与 ID、行框在页内、题首样式、干扰行拒绝、题首数 ≤ 期望题数）。
- 验证：`:core:segmentation:test` → **15 tests / 0 failed**（10 + 5）。

## T-12 行距聚类 + 分栏 + 归组（DONE · L2）
- `QuestionSegmenter`：行高中位数、栏内按 (top,left) 排序；30%~70% 扫描空白带判双栏（容忍 10% 跨栏行）；题号为主切点、gap>1.8·hMed 为次切点、缩进/小间距为续行；页码/页眉页脚过滤；置信度 <0.5 整页一题；bbox = union + 8px 且裁剪到页内。
- 新增 `QuestionSegmenterTest` 11 个用例：10 个 fixture 全部题数符合期望（含双栏阅读顺序、跨栏行不增题、公式行不切题、页眉页脚剔除、空页、单行）。
- 验证：`:core:segmentation:test` → **26 tests / 0 failed**（5 + 11 + 10）。

## T-20 Room v1（DONE · L2/Robolectric）
- 新模块 `:core:data`（Android library）：6 Entity（subjects/questions/review_logs/tags/question_tags/ocr_jobs）严格按 §9.2，索引齐全；5 个 DAO；`CuotiBenDatabase` version=1、`exportSchema=true`、无 destructive migration。
- 队列 SQL：`deletedAt IS NULL AND dueAt <= :now ORDER BY dueAt, id LIMIT 30`。
- KSP：`2.2.10-2.0.2`；AGP 9 内置 Kotlin 需 `android.disallowKotlinSourceSets=false`（AGP 官方开关，见 D-006）。
- 验证：`:core:data:testDebugUnitTest` → `BUILD SUCCESSFUL in 15m 35s`，**10 tests / 0 failed**（Robolectric 内存库：CRUD、今日队列过滤/上限、软删除恢复彻底删除、中文搜索、复习日志、标签关联、OCR 任务状态机、分页）；`core/data/schemas/.../1.json` 已生成。

## T-21 主题与组件骨架（DONE · L1）
- 新增 `ui/components/Components.kt`（CuotiBenTopBar / EmptyState / ScreenContainer，零状态栏重复 inset）与 4 个页面骨架（拍照/错题/复习空态，设置页 2 组列表项）。
- 深色：沿用 T-01b 的 M3 深浅两套色板 + Android 12 动态取色。
- 验证：`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL in 22s`。
- 视觉与深色可读性 → **L4 待手测：M-01**。

## T-22 导航接线（DONE · L1）
- navigation-compose `2.9.8`（2.10.x 要求 compileSdk 37，降档，D-007）；4 条路由（scan/questions/review/settings），底部栏选中态跟随返回栈，`popUpTo(startDestination)+saveState/restoreState+launchSingleTop`。
- 验证：`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL in 17s`；返回栈行为 → **L4 待手测：M-02**。

## T-23 垂直切片（DONE · L1；真机待手测）
- 新增 `:core:domain`（纯 Kotlin：模型 + 3 个仓库接口）与 `:core:ocr`（`OcrEngine` + ML Kit 中文 bundle 实现）。
- `:core:data` 增加 `RepositoryImpls` + `EntityMappers`；`QuestionDao.pageFlow`；Room 改为 `api` 暴露。
- `:app` 增加 `AppContainer`（持有 DB/仓库/OCR/切题器）、`CuotiBenApplication`、`QuestionsViewModel`、`ScanViewModel`；拍照页按钮「用内置样题体验」→ 解码 `assets/sample_exam.png` → ML Kit → 切题 → 写 `questions` → 自动跳到错题页列表。
- 内置样题由 `scripts/tools/GenSample.java` 生成（1240×1754，3 道题 + 答案行）。
- 依赖：ML Kit `text-recognition-chinese:16.0.1`（bundle，离线）；新增约 20 MB 体积，Apache-2.0/Google ML Kit 条款。
- 验证：`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL in 12s`；`:core:segmentation:test :core:data:testDebugUnitTest` → **36 tests / 0 failed**。
- 真机链路 → **L4 待手测：M-03**。

## T-31 Photo Picker 导入（DONE · L1）
- 拍照页新增「从相册选择图片」（`PickVisualMedia`，无需 READ_MEDIA_* 权限）；选图后落盘到 cache 待校正位并进入校正页。
- 验证：`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL`；真机 → **L4 待手测：M-04**。

## T-32 四角检测（DONE · L2）
- 新模块 `:core:image`（纯 Kotlin）：`GrayImage`、`Quad`、`QuadDetector`（Otsu → 最大亮连通域 → 四极值点）。
- 10 个合成图用例：轴对齐 / 旋转 30° / 透视梯形 / 带文字横条 / 低对比 / 满幅 / 全暗返回 null / 小亮斑返回 null / Otsu / 面积。
- 验证：`:core:image:test` → **10 tests / 0 failed**。

## T-33 透视校正 + 手动拖角（DONE · L2 + L1）
- `PerspectiveWarper`（纯 Kotlin 单应矩阵 + 双线性采样，5 个用例：恒等、子区域提取、缩放、透视、越界背景）。
- 校正页：图片自适应显示、四角圆点可拖（命中 64px）、重置/取消/确认；确认后按四边形尺寸 warp 并送 OCR 流水线。
- 验证：`:core:image:test` → **15 tests / 0 failed**；`:app:assembleDebug` 绿；拖角手感 → **L4 待手测：M-04**。

## T-35 图片存储与缩略图（DONE · L2/Robolectric）
- `ImageStore`：`files/images/`（长边 1600、WebP 80）+ `files/thumbs/`（长边 256）；数据库存相对路径；防目录穿越。
- `ScanPipeline` 按切题 bbox 裁剪每题图片后入库（`imagePath`）。
- 验证：`:app:testDebugUnitTest` → **7 tests / 0 failed**。

## T-34 图像增强（DONE · L2）
- `ImageEnhancer`：灰度、积分图局部均值去阴影、自适应阈值；5 个用例（均匀/渐变阴影/低对比/阴影+阈值/灰度公式）。
- 流水线：OCR 前生成「灰度+去阴影」副本，原图仍按原样存储。
- 验证：`:core:image:test` → **20 tests / 0 failed**；3 组真实光照 → **L4 待手测：M-05**。

## T-30 CameraX（DONE · L1）
- 依赖 CameraX `1.6.2`（core/camera2/lifecycle/view）；`CAMERA` 权限 + `camera.any` 非必需特性。
- 拍照页：权限未授予时显示说明与「允许使用相机」，授予后 PreviewView 预览；快门用 `takePicture(OnImageCapturedCallback)` 取 ImageProxy→Bitmap→按 rotationDegrees 旋正→缩到 1600→进入校正页。
- 验证：`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL in 1m 18s`；预览/拍照/拒绝权限 → **L4 待手测：M-06**。

## T-40 OcrEngine 抽象 + ML Kit（DONE · L1）
- `:core:ocr`：`OcrEngine` 接口（recognize/isAvailable，输入 Bitmap、输出纯 Kotlin `OcrPage`）+ `MlKitOcrEngine`（中文 bundle，Text→OcrLine 映射，按 y/x 排序）。
- 接口 contract 测试 2 个通过；真机识别由 M-03/M-04 验证。

## T-41 EXIF 旋正 + 缩放（DONE · L2）
- `JpegExifOrientation`（纯 Kotlin 解析 APP1/TIFF，支持大小端、7 个用例）；导入路径 `decodeOriented` 按 orientation 旋转后再缩到 1600。
- 验证：`:core:image:test` → **27 tests / 0 failed**。

## T-42 切题结果页（DONE · L1）
- OCR 与入库拆开：`ScanPipeline.recognize()` 产出 `RecognitionOutput` 并落 `ocr_jobs.rawJson`（DRAFT）。
- 结果页：页面预览（草稿框 + 可拖分割线）、草稿卡片（裁剪缩略图 + 文本 + 原题号）、科目 chips、保存全部。
- 边界拖动按行中心重新分配 lineIndices 并重算 bbox/文本（`DraftEditor.moveBoundary`）。
- 验证：`:app:assembleDebug` 绿；分割线手感 → **L4 待手测：M-07**。

## T-43 合并 / 拆分 / 删除（DONE · L2 + L1）
- `DraftEditor.mergeWithPrevious` / `split`（最大行间距处切）/ `delete`；卡片内按钮。
- `DraftEditorTest` 7 个用例（边界重分配、空侧拒绝、合并、拆分、删除、可拖边界判定、JSON 往返）。
- 验证：`:app:testDebugUnitTest` → **14 passed / 0 failed**；真机 → **M-08**。

## T-44 编辑页 + 入库 + 草稿恢复（DONE · L1）
- 编辑页（题干/答案/解析）→ 写回会话并持久化 rawJson；保存全部时按 bbox 裁剪图片入库并置 OcrJob DONE。
- 页面图落盘 `files/drafts/<jobId>_page.jpg`；重启后拍照页出现「恢复未完成的录入（N 题）」。
- 验证：`:app:assembleDebug` 绿；杀进程恢复 → **L4 待手测：M-09**。

## T-50 列表 + 详情（DONE · L1）
- 错题列表：搜索框 + 科目标签筛选 + 20 条/页增量加载（滚动到底自动 +20，上限 1000）。
- 详情页：题目图片、题干/答案/解析可编辑、收藏、软删除、标签开关；保存写回 Room。
- 设置页 debug 分区「生成 1000 条测试数据」（仅 BuildConfig.DEBUG）。
- 验证：`:app:assembleDebug` 绿；1000 条滚动帧率 → **L4 待手测：M-10**。

## T-51 搜索 + 筛选（DONE · L2/L1）
- DAO `filterFlow(keyword, subjectId, limit)`：LIKE 命中题干/答案/解析 + 科目过滤；ViewModel 250ms 防抖 + `flatMapLatest`。
- 验证：DAO 新增 2 个用例（关键词/科目/无结果、回收站流 + 清空）；`:core:data:testDebugUnitTest` → **12 passed**。

## T-52 科目 / 标签管理（DONE · L1）
- 科目：新增、重命名、删除（设置 → 科目管理）；标签：新增、删除、题目打标签。
- 标签通过 `question_tags` 关联，详情页可开关。
- 验证：`:app:assembleDebug` 绿；CRUD 交互 → **L4 待手测：M-11**。

## T-53 回收站（DONE · L2/L1）
- 软删除列表（trashFlow）、恢复、彻底删除、清空回收站；详情页「移入回收站」。
- 验证：DAO 回收站用例通过；**L4 待手测：M-11**。

## T-60 SM-2 + 今日队列（DONE · L2）
- `:core:domain` `Sm2`：三档 0/3/5，EF 1.3–2.8、0 档重置、mastery = min(100, reps*25 - lapses*10)。
- 9 个用例：首次 1 天、二次 6 天、三次 6×EF、失败重置+ lapse、EF 上下限、模糊档、mastery、整天对齐。
- 今日队列沿用 `dueAt <= now AND deletedAt IS NULL ORDER BY dueAt LIMIT 30`。
- 验证：`:core:domain:test` → **9 passed / 0 failed**。

## T-61 复习 UI（DONE · L1）
- 复习页：进度、题目图、显示答案、三档自评；自评后写 Question 调度字段 + `review_logs`（含 elapsedMs）。
- 验证：`:app:assembleDebug` 绿；三档写入 → **L4 待手测：M-12**。

## T-62 每日提醒（DONE · L1 + L2）
- WorkManager `2.11.2`：每日 08:00 唯一周期任务，`ReminderSchedule.delayToNext` 纯函数 + 5 个用例；Worker 查到期数 >0 才通知；Android 13+ 无通知权限时静默跳过不崩。
- 设置页「复习提醒」开关（SharedPreferences），开启时申请 POST_NOTIFICATIONS。
- 验证：`:core:domain:test` 5 passed；真机通知 → **L4 待手测：M-13**。

## T-70 PDF 排版引擎（DONE · L2）
- 新模块 `:core:export`（纯 Kotlin）：`PageSpec`（A4 595×842、边距 45、1/2 栏）、`PrintLayoutEngine`（图片按栏宽与宽高比缩放、文本高度估算、跨栏/跨页、答案另起页）。
- 9 个用例：单栏/双栏宽度、跨页、块不越界、答案页在题目后、图片比例与上限、文本高度、空列表、边距。
- 验证：`:core:export:test` → **9 passed / 0 failed**。

## T-71 PDF 渲染 + 打印/分享（DONE · L1）
- `PdfExporter`：PdfDocument + Canvas + StaticLayout，图片按目标宽采样（inSampleSize），页脚页码/日期/标题。
- 分享用 FileProvider；打印用 `PdfPrintAdapter` + PrintManager（A4）。
- 设置 → 打印与导出：栏数 1/2、导出分享、打印。
- 验证：`:app:assembleDebug` 绿；A4 实打印 → **L4 待手测：M-14**。

## T-72 备份 / 恢复（DONE · L2）
- `BackupManager`（:core:data）：六表 JSON 全量导出、整体替换导入（事务 + 原 id 保留）。
- `BackupService`（:app）：ZIP = data.json + images/ + thumbs/；Q+ 写 MediaStore `Documents/错题本备份/`，低版本回退公共目录；恢复走 SAF 选择 ZIP + 防穿越解压。
- 4 个用例：导出→清空→导入一致、替换导入、空值往返、空库。
- 验证：`:core:data:testDebugUnitTest` → **16 passed**；真机 ZIP → **L4 待手测：M-15**。

## T-73 AI 入口（DONE · L1）
- `:core:domain` `AiAnalyzer` + `NoopAiAnalyzer`；`OpenAiCompatibleAnalyzer`（OkHttp，`POST {baseUrl}/chat/completions`），默认关闭。
- `AiSettings`：开关/Base URL/Model + API Key Keystore AES-GCM 加密；设置页独立 AI 配置与测试连接。
- 编辑页「AI 生成解析」：先弹确认（显示 host 与发送内容），结果必须点「采纳」才写入解析/答案；未配置时按钮不显示，全流程不受影响。
- 验证：`:app:assembleDebug` 绿；真机（人类自备 key）→ **L4 待手测：M-16**。

## T-80 空态 / 错误态 / 深色 / 性能（DONE · L1）
- 空态：错题/复习/结果/回收站/标签均有空态；错误态：拍照、校正、保存、导出、备份、AI 均有错误提示。
- 深色：全部页面使用 M3 colorScheme；校正/结果页覆盖层用主题色 + 白色描边。
- 性能：列表 20 条增量加载、结果页缩略图限 256px、PDF 图片按目标宽采样、重活均在 Dispatchers.IO/Default。
- 跨页状态：编辑返回结果页会 `refresh()`；复习页空/完成后重新加载。
- 验证：`assembleDebug` + `assembleRelease` 均绿；无崩溃/无 ANR/60fps → **L4 待手测：M-17**。
- 包体：debug 62,256,940 B（ML Kit 中文 bundle 占大头，T-14 实测时记录）。

## 全量重建校验（clean build）
- `./gradlew clean` 后重新执行 `:app:assembleDebug` + 7 模块测试：**BUILD SUCCESSFUL in 29s**，**123 passed / 0 failed**（67 个任务命中内容哈希构建缓存）。
- KSP 重新生成 `core/data/schemas/.../1.json`；debug APK 62,081,338 B；`lintDebug` 仍为 BUILD SUCCESSFUL（0 error）。
- clean 状态下 `:app:assembleRelease` → BUILD SUCCESSFUL（1m1s），`app-release-unsigned.apk` 57,067,940 B。
- 说明：验证交付物不依赖增量产物；构建缓存按内容寻址，不影响正确性。

## 交付物静态校验（APK）
- `aapt2 dump badging`：`com.cuotiben.app` v1.0、minSdk 26、targetSdk 36、compileSdk 36；权限：CAMERA、POST_NOTIFICATIONS、WRITE_EXTERNAL_STORAGE(maxSdk 28)、WAKE_LOCK、ACCESS_NETWORK_STATE、RECEIVE_BOOT_COMPLETED、FOREGROUND_SERVICE、INTERNET。
- `apksigner verify`：debug 证书（Android Debug），SHA-256 `f46ffe65…a60e846`，APK 结构可验签。
- 说明：静态可安装性通过；实际安装/运行仍需真机（L4）。

## L3 冒烟（AI 自证，不替代 L4）
- `AppStartupTest`：真实 `CuotiBenApplication` + `MainActivity` 启动、首帧组合、content 有子 View —— **2 passed**。
- `NavigationSmokeTest`（Compose + Robolectric）：默认「拍照」→ 错题（搜索框）→ 复习（空态）→ 设置（科目管理）→ 拍照 —— **1 passed**。
- `ResultFlowTest`（Compose + Robolectric 端到端，假 OCR 引擎）：内置样题 → 切题结果 3 卡 → 拆分变 4 卡 → 删除 1 卡 → 保存 → 会话清空并跳转错题列表 —— **2 passed**。
- `ReviewFlowTest`（Compose + Robolectric 端到端）：两道到期题 → 「会」→ 1 天/熟练度 25；「不会」→ reps 0/lapse 1；ReviewLog 2 条；完成文案正确 —— **1 passed**。
- `BackupServiceTest`（Robolectric，服务层）：ZIP 含 data.json/images/thumbs；导出→追加→导入后行数与图片恢复一致；缺 data.json 的包被拒绝 —— **3 passed**。
- PDF：`PdfDocument.startPage` 在 Robolectric 下直接抛 `document is closed`，渲染路径无法在 JVM 验证（排版已由 :core:export 的 9 个用例覆盖，渲染留 M-14 真机）。
- `SearchAndTrashFlowTest`（Compose + Robolectric 端到端）：搜索「函数」过滤命中、科目 chip 过滤、软删除→回收站→恢复→彻底删除/清空 —— **2 passed**。
- `CropPipelineTest`（Robolectric + NATIVE graphics）：合成「深底白纸」→ 四角检测误差 <5% → 透视校正 → 假 OCR/切题 → 会话 3 题 —— **1 passed**。
- `ReminderNotificationTest`（Robolectric）：有通知权限时写入渠道 `review_reminder`、内容含到期数；无权限时静默跳过 —— **2 passed**。
- `OpenAiCompatibleAnalyzerTest`（本地回环 HTTP，不访问外网）：POST `/chat/completions` 的路径/模型/题干、JSON 内容解析、纯文本回退、HTTP 401 失败、`GET /models` 探测 —— **5 passed**。
- 合计：**128 passed / 0 failed**（7 模块）。
- `:app:lintDebug`：**0 error**（26 warnings：版本更新提示、KTX 建议等，均不处理：执行书禁止升级依赖）。
- 启动崩溃风险已降低：提醒调度失败改为记录日志，不再影响启动。
- 说明：真机视觉/权限/相机仍只能 L4 手测。

## T-13 OCR 探针页（DONE · L1）
- 设置 → 开发 → 「OCR 探针（debug）」：内置样题 → 显示引擎 id、耗时 ms、识别行文本。
- 验证：`assembleDebug` 绿；真机耗时 → **L4 待手测：M-18**。

## T-14 包体与耗时（BLOCKED）
- 已测包体：debug **62,081,338 B**、release（未签名）57,049,376 B（ML Kit 中文 bundle 占大头）。
- 单页耗时/内存峰值需真机 → BLOCKED，待 M-18 结果回填。

## T-81 自用问题修复（BLOCKED）
- 依赖人类 7 天使用记录；收到「测试 ...」或问题清单后逐条开卡。

## 模拟器实测（2026-11-20 · Pixel_4 AVD / Android 14 x86_64）
- 启动：`-no-window` 启动既有 AVD（非新建），`adb install -r` 成功（62,081,338 B）。
- 冷启动 `am start -W`：**2591 / 2315 / 2009 ms**；热启动 **495 ms**；首屏 4 Tab 正常。
- OCR 探针：mlkit-chinese-bundled，**686–865 ms / 7 行**，中文识别正确；PSS **116.0 MB → 173.7 MB**，原生堆 78.3 MB（探针新增内存显示）。
- 走查结果：
  - M-01 安装/启动/4 Tab：通过（截图）
  - M-02 导航/返回栈：**发现 bug** —— 从「设置」点「拍照」会落到「错题」；根因 `saveState/restoreState` 与嵌套路由（result）组合恢复错栈；已改为无状态恢复的顶层切换，复测通过，并加回归测试（ResultFlowTest 保存后点「拍照」应回拍照页）。
  - M-03 内置样题：ML Kit 真识别 → 切题 3 题 → 保存 → 列表出现 3 题。
  - M-04 相册导入：系统 Photo Picker 打开（"This app can only access the photos you select"）→ 选 Camera 相册照片 → 进入「调整边框」，全程无存储权限弹窗。
  - M-05：三种光照未做（缺真实照片）；去阴影由 L3 用例覆盖。
  - M-06 相机：权限说明页 → 系统授权 → 虚拟场景预览 → 拍摄 → 进入「调整边框」。
  - M-07 分割线拖动：边界上移后「答：5」从 #1 移到 #2，卡片文本/框同步更新。
  - M-08 拆分/合并/删除：合并/删除通过；走查发现单行题「拆分」会复制出两条相同文本 → 已改为 **仅 ≥2 行可拆**（按钮同步禁用），补单测与回归。
  - M-09 编辑/杀进程恢复：编辑答案=42 → 保存 → `am force-stop` → 重启出现「恢复未完成的录入（2 题）」→ 恢复后答案仍为 42。
  - M-10 造数：1005 条下列表正常、搜索 "999" 命中 #999/#1000（帧率未量化）。
  - M-12 复习：5 题分别用不会/模糊/会评完，出现「今日复习完成，共 5 题」；恢复草稿中的答案 42 也可见。
  - M-14 PDF/打印：生成 `cuotiben_*.pdf` 并弹出分享面板；从分享进「Print」→ 系统打印预览（107 页，页脚/图片正常）→ Save as PDF → `/sdcard/Download/downloadfile.pdf`（247,770 B）。**打印适配器链路已验证**；A4 实体打印与纸张选择仍待真机。
  - M-15 备份：`Documents/错题本备份/cuotiben_backup_20261119_161805.zip`（35,441 B）已生成；SAF 恢复未走。
  - M-16 AI：默认关闭、配置为空、流程不受影响。
  - M-18 探针：见上（686–865 ms；PSS 116.0→173.7 MB）。
- 未覆盖：M-04 系统相册选择、M-05 三种光照、M-11 回收站全流程（L3 已覆盖）、M-13 次日 08:00 通知、M-14 实打印、M-17 深色/帧率、T-14 内存峰值。

## 决策记录
见 `DECISIONS.md` D-001 ~ D-006。
