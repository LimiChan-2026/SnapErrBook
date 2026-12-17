# AGENTS.md

## 项目
拍照OCR智能错题本 SnapErrBook（Android / Kotlin / Compose），个人自用。
工程根：`D:\Project\university\SnapErrBook`
执行规程：`docs/拍照OCR智能错题本-AI自动开发执行书.md`（最高优先级）；背景：`docs/拍照OCR智能错题本-AI开发流程书.md`

## 每次会话开始
1. 读本文件 → `PROGRESS.md` 顶部 RUN_STATE → `TASKS.md`。
2. 先跑一次 `./gradlew :app:assembleDebug` 验证基线，不信状态文件。
3. 按执行书 §3 自主推进，只在 §7 的 10 条停止条件处停下。

## 铁律
- 一次只做一张卡；不并行、不"顺手重构"。
- 只改 `SnapErrBook/` 内的文件；`D:\Project\university` 下其他目录一律不读不写。
- 每张卡必须跑验收命令并贴真实输出；绿了才提交。
- 相机/权限/通知/打印/手感/准确率只能说"待手测"，不得声称已验证。
- 不新增白名单外依赖；不升级 AGP/Kotlin/Compose/Gradle；不改 `.idea/` 和 `local.properties`。
- 不做 `TASKS.md` 之外的功能；想法写 `BACKLOG.md`。
- 不执行破坏性命令（`rm -rf` / `git reset --hard` / `git clean -fdx`）。
- 不提交密钥、keystore、试卷照片、`local.properties`。
- 开发期不调用任何外部 API。
- 不改本文件与 `TASKS.md` 的规则来给自己放行。

## 汇报格式
任务 / 状态 / 改动文件 / 验证（L1–L5）/ 手测步骤 / 风险与遗留 / 建议下一卡
