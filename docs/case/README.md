# 各学科单题样图

目录结构：

```
docs/case/
├── README.md                 本文件
├── snaperrbook-samples.zip   66 道样题的 App 备份包（可一键导入）
├── printed/                  36 张纯打印题                cases.json / cases.md
├── handwritten/              21 张打印题 + 手写作答        cases.json / cases.md
└── photos/                   9 张实拍样式试卷照片（按学科分目录） cases.json
    ├── english/    1 张（语法填空）
    ├── math/       6 张（立体几何、椭圆、解三角形、导数、概率、数列）
    ├── physics/    1 张（斜面下滑）
    └── chemistry/ 1 张（SO₂ 性质实验）
```

- `printed/`、`handwritten/`：由 `scripts/gen_cases.py` 生成（合成纸张 + 随机倾斜/透视/噪点/红笔批注）。覆盖语文 / 数学 / 英语 / 物理 / 化学 / 生物 / 政治 / 历史 / 地理，一张图一道题。
- `photos/`：实拍样式的试卷照片（打印题目 + 手写作答 + 教师红笔批改），2336×1752 横版，更接近手机拍摄的透视、手写与批注混排；`cases.json` 里 `stem` 是图上的打印题干，`answer` 是正确答案与批改要点。

## 一键导入到 App（推荐）

`snaperrbook-samples.zip` 是 App 的备份包格式（由 `scripts/build_sample_backup.py` 生成，`BackupServiceTest.repositorySampleBackupImports` 保证它能被当前版本导入）：

1. 把 `snaperrbook-samples.zip` 传到手机；
2. App → 设置 → 备份与恢复 → **导入**，选择该 ZIP；
3. 导入后错题集里就有 66 道示例题（36 道纯打印 + 21 道打印题配手写作答 + 9 道实拍样式卷），科目、题干、答案、原图齐全，复习队列里全部到期。

> 注意：App 的备份导入是**整体替换**——会清掉手机上已有的题目。请在刚安装、还没有自己的题目时导入；已有题目请先自行导出备份。

## 用途
- 拍照 → 调整边框 → 切题：把图片导入手机相册，用 App 的「相册导入」逐张测试。
- OCR / 切题回归：`cases.json` 里每张图的 `expected_text` / `stem` 是题干原文，可作识别准确率对照。
- 打印后拍摄：直接打印任意一张图片即为一张 A4 单题试卷。
- `handwritten/` 用于测试「手写作答混在题目里」时切题边界是否正确；`photos/` 用于更接近真实拍摄的回归。

## 相关脚本
- `scripts/gen_cases.py`：重新生成 `printed/` 与 `handwritten/`（改题、加题都在这里）。
- `scripts/build_sample_backup.py`：把样题打包成 `snaperrbook-samples.zip`。
- `scripts/import_cases_to_device.py`：开发期直接把样题写进真机数据库（保留手机上原有题目）。

## 清单
- `printed/cases.md`：36 张纯打印题（ID / 学科 / 知识点 / 文件 / 答案）
- `handwritten/cases.md`：21 张手写作答题（ID / 学科 / 知识点 / 文件）
- `photos/cases.json`：9 张实拍样式卷（ID / 学科 / 知识点 / 文件 / 题干 / 答案 / 说明）
