# 任务表

状态：`TODO` / `DOING` / `DONE` / `BLOCKED` / `SKIPPED`
验证级别：L1 编译产物 / L2 JVM 单测 / L3 模拟器·Robolectric / L4 真机 / L5 体验

| ID | 任务 | 验收 | 设备 | 依赖 | 状态 |
|---|---|---|---|---|---|
| T-00 | 环境探测：JDK/SDK 平台/AGP/Gradle/adb/AVD | 输出环境报告，不改文件 | 否 | — | DONE |
| T-01a | 最小工程：framework Activity + 单 TextView，无第三方依赖 | `assembleDebug` 绿，APK 可装 | 是 | T-00 | DONE |
| T-01b | 加 Compose（BOM 解析见执行书附录 C）+ 4 空 Tab + M3 主题 | 同上 + 启动不崩 | 是 | T-01a | DONE（L1；启动待 M-01） |
| T-02 | 落地 `AGENTS.md`、`TASKS.md`、`PROGRESS.md`、`DECISIONS.md`、`BACKLOG.md`、`MANUAL_TESTS.md`、`scripts/verify.sh` | 文件齐；`verify.sh` 可跑 | 否 | T-01b | DONE |
| T-03 | `git init`、`.gitignore`、首次提交、tag `d0` | 3 个 commit，status 干净 | 否 | T-02 | DONE |
| T-10 | `core:segmentation` 数据模型 + 题号正则 v0 | 单测覆盖 6 类题号样式 | 否 | T-03 | DONE（L2 10 passed） |
| T-11 | 10 个 OCR fixture + 测试（正常/双栏/无题号/页码/跨栏/公式行） | 测试报告：通过/失败用例 | 否 | T-10 | DONE（L2 15 passed） |
| T-12 | 行距聚类 + 分栏检测 + 归组 | 双栏用例通过 | 否 | T-11 | DONE（L2 26 passed） |
| T-13 | ML Kit 探针页（debug 入口：选图 → 文本 + 耗时） | 真机返回文本，耗时可见 | 是 | T-01b | DONE（L1；真机待 M-18） |
| T-14 | 包体与耗时实测 | 表格：APK 体积/单页耗时/内存峰值 | 是 | T-13 | 部分（包体 + 模拟器冷/热启动 + OCR 686–865ms + PSS 116→173.7MB；真机冷启动 1295ms/COLD + PSS 106.9MB 已测 @M2006J10C/Android 11；真机热启动与 OCR 耗时待测） |
| T-20 | Room v1：6 个 Entity + DAO + 迁移测试 | DAO 测试全绿 | 否 | T-03 | DONE（L2 10 passed，schema v1 已导出） |
| T-21 | 主题/组件骨架 | 4 Tab 视觉统一，深色可用 | 否 | T-01b | DONE（L1；视觉待 M-01） |
| T-22 | 导航接线 | 4 页可跳转，返回栈正确 | 是 | T-21 | DONE（L1 + 模拟器走查；修复拍照 Tab 回退 bug，含回归测试） |
| T-23 | 垂直切片：内置图 → OCR → 入库 → 列表可见 | 冷启动后列表有那道题 | 是 | T-13, T-20 | DONE（L1；真机待 M-03） |
| T-30 | CameraX 预览 + 快门 + 权限 | 预览流畅；拒绝权限不崩；拍照得图 | 是 | T-22 | DONE（L1；真机待 M-06） |
| T-31 | Photo Picker 导入 | 选图成功，无需读媒体权限 | 是 | T-22 | DONE（L1 + 模拟器 M-04 通过） |
| T-32 | 四角检测（合成图单测） | 6 组合成图通过 | 否 | T-31 | DONE（L2 10 passed + L3 集成 1 passed） |
| T-33 | 透视校正 + 手动拖角 | 校正无形变；角点可拖 | 是 | T-32 | DONE（L2 5 + L3 集成 1 passed；拖角待 M-04） |
| T-34 | 增强：灰度/自适应阈值/去阴影 | 3 组光照对比可接受 | 是 | T-33 | DONE（L2 5 passed；光照待 M-05） |
| T-35 | 图片存储与缩略图 | 长边 ≤1600；缩略图 ≤256px | 否 | T-33 | DONE（L2/Robolectric 7 passed） |
| T-40 | `OcrEngine` 抽象 + ML Kit 实现 | 接口单测 + 真机识别 | 是 | T-23 | DONE（L1 + contract 2 passed；真机待 M-03/M-04） |
| T-41 | 预处理：EXIF 旋正 + 缩放 | 方向正确；长边限制生效 | 否 | T-40 | DONE（L2 7 passed） |
| T-42 | 切题接入 + 结果页 | 一图多题分卡片；分割线可拖 | 是 | T-12, T-40 | DONE（L1 + L3 端到端；真机待 M-07） |
| T-43 | 合并 / 拆分 / 重框选 | 3 种修正操作可用 | 是 | T-42 | DONE（L2 + L3 + 模拟器；单行题禁止拆分） |
| T-44 | 编辑页 + 入库 + OcrJob 状态机 | 杀进程后可恢复草稿 | 是 | T-20, T-43 | DONE（L1 + L3 端到端；真机待 M-09） |
| T-50 | 列表 + 详情 | 1000 条假数据 60fps | 是 | T-44 | DONE（L1 + L3；fps 待 M-10） |
| T-51 | 搜索（LIKE）+ 筛选 | 中文关键词可命中 | 否 | T-50 | DONE（L2 DAO + L3 端到端） |
| T-52 | 标签 / 科目管理 | 增删改查 + 过滤正确 | 否 | T-50 | DONE（L1；真机待 M-11） |
| T-53 | 回收站 / 软删除 | 恢复与彻底删除 | 否 | T-50 | DONE（L2 + L3 + 模拟器走查） |
| T-60 | SM-2 + 今日队列 | 跨日调度单测通过 | 否 | T-44 | DONE（L2 9 passed） |
| T-61 | 复习 UI | 三档自评写入 ReviewLog | 是 | T-60 | DONE（L1 + L3 端到端；真机待 M-12） |
| T-62 | 提醒（WorkManager + 通知） | 次日准时；拒绝权限不崩 | 是 | T-61 | DONE（L1 + 时序 5 + 通知 2 passed；真机待 M-13） |
| T-70 | PDF 排版引擎 | 分页/边距/缩放单测 | 否 | T-50 | DONE（L2 9 passed） |
| T-71 | 打印 + 分享 | A4 实打印无裁切 | 是 | T-70 | DONE（L1 + 模拟器打印到 PDF 107 页；实打印待 M-14） |
| T-72 | 备份 / 恢复（ZIP） | 导出→清空→导入后一致 | 否 | T-53 | DONE（L2 4 + L3 3 passed；真机待 M-15） |
| T-73 | `AiAnalyzer` + 设置页 | 默认关；未配置全流程可用 | 是 | T-72 | DONE（L1 + 协议 5 passed；真实 key 待 M-16） |
| T-80 | 空态/错误态/深色/性能 | 无崩溃、无 ANR | 是 | 全部 | DONE（L1 + L3 + 模拟器深色；帧率待真机） |
| T-81 | 自用问题修复 | 按人类记录逐条关闭 | 是 | T-80 | 进行中（已修导航、草稿校对、录题科目截断、千题分页、符号搜索、真机拖角只能动一下、横拍页面不旋正、错题/回收站多选批量删除、题干折行合并、更名后 Manifest 应用类名漏改启动闪退、拖角手势区与画布快照修复（同事）、导出可选题目/全选（按学科分组展开）；M-19 拖角已真机通过；横拍旋正待真机两个方向复测，批量删除待真机 M-21，折行合并待 M-22） |
