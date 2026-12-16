# -*- coding: utf-8 -*-
"""把 docs/case 的样题打包成 App 可导入的备份 ZIP（设置 → 备份与恢复 → 导入）。

用法：python scripts/build_sample_backup.py
输出：docs/case/snaperrbook-samples.zip（data.json + images/ + thumbs/，66 道示例题（36 纯打印 + 21 手写作答 + 9 AI 生成仿真卷））
注意：App 的备份导入是整体替换，示例包应在刚安装、还没有自己的题目时导入。
"""
from __future__ import annotations

import io
import json
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
CASE_DIR = ROOT / "docs" / "case"
OUT = CASE_DIR / "snaperrbook-samples.zip"

# 与 SubjectRepositoryImpl.DEFAULT_SUBJECTS 一致
DEFAULT_SUBJECTS = [
    ("语文", 0xFFE57373), ("数学", 0xFF4F6BED), ("英语", 0xFF64B5F6), ("物理", 0xFF9575CD),
    ("化学", 0xFF4DB6AC), ("生物", 0xFF81C784), ("历史", 0xFFFFB74D), ("地理", 0xFFA1887F), ("政治", 0xFFF06292),
]
BASE_TIME = 1_765_000_000_000  # 2025-12-06 前后，固定值保证示例包可重现


def join_lines(lines: list[str]) -> str:
    import re
    item_start = re.compile(r"^(?:[（(]\s*(?:[一二三四五六七八九十\d]+|[A-Ha-h])\s*[)）]|\d+\s*[)）.．、]|[①-⑳]|[A-Ha-h]\s*[.．、)）]|第\s*[一二三四五六七八九十\d]+\s*[问小题题]|(?:答|解|证明|分析|解析|注|提示)\s*[：:])")
    enders = set("。？！；：!?;:")
    cleaned = [l.strip() for l in lines if l.strip()]
    out = ""
    for i, line in enumerate(cleaned):
        if i > 0:
            prev = cleaned[i - 1]
            if prev[-1] in enders or item_start.match(line):
                out += "\n"
            elif _cjk(prev[-1]) or _cjk(line[0]):
                pass
            else:
                out += " "
        out += line
    return out


def _cjk(c: str) -> bool:
    code = ord(c)
    return 0x2E80 <= code <= 0x9FFF or 0xF900 <= code <= 0xFAFF or 0xFE30 <= code <= 0xFE4F or 0xFF00 <= code <= 0xFFEF


def webp(src: Path, max_edge: int, quality: int) -> bytes:
    img = Image.open(src).convert("RGB")
    scale = max_edge / max(img.size)
    if scale < 1:
        img = img.resize((round(img.width * scale), round(img.height * scale)), Image.LANCZOS)
    buf = io.BytesIO()
    img.save(buf, "WEBP", quality=quality)
    return buf.getvalue()


def main() -> None:
    sets = [(CASE_DIR / "printed", "cases.json", ""), (CASE_DIR / "handwritten", "cases.json", "handwritten/"),
            (CASE_DIR / "ai-generated", "cases.json", "ai-generated/")]
    entries = [dict(e, base=base) for base, name, _ in sets for e in json.loads((base / name).read_text(encoding="utf-8"))]
    subjects = {name: i + 1 for i, (name, _) in enumerate(DEFAULT_SUBJECTS)}
    questions = []
    files: dict[str, bytes] = {}
    for i, e in enumerate(entries):
        qid = i + 1
        stem = join_lines(e.get("expected_text", e.get("stem", "")).split("\n"))
        answer = e.get("answer")
        created = BASE_TIME + i * 3_600_000
        image_name = f"sample-{e['id']}.webp"
        src = e["base"] / e["file"]
        if not src.exists():
            src = e["base"] / Path(e["file"]).name
        files[f"images/{image_name}"] = webp(src, 1600, 80)
        files[f"thumbs/{image_name}"] = webp(src, 256, 80)
        questions.append({
            "id": qid, "subjectId": subjects[e["subject"]], "stemText": stem,
            "answerText": answer if answer else None, "analysisText": None,
            "imagePath": f"images/{image_name}", "answerImagePath": None,
            "source": f"sample:{e['id']}", "grade": None, "difficulty": 3, "mastery": 0, "starred": False,
            "createdAt": created, "updatedAt": created, "dueAt": created,
            "intervalDays": 0, "easeFactor": 2.5, "repetitions": 0, "lapses": 0,
            "lastReviewedAt": None, "deletedAt": None,
        })
    data = {
        "version": 1,
        "subjects": [{"id": i + 1, "name": n, "colorArgb": c & 0xFFFFFFFF, "sortOrder": i, "archived": False}
                      for i, (n, c) in enumerate(DEFAULT_SUBJECTS)],
        "questions": questions, "reviewLogs": [], "tags": [], "questionTags": [], "ocrJobs": [],
    }
    with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("data.json", json.dumps(data, ensure_ascii=False))
        for name, blob in files.items():
            z.writestr(name, blob)
    print(f"{OUT} : {len(questions)} 题, {OUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
