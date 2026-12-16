# -*- coding: utf-8 -*-
"""把 docs/case 下的样图作为题目直接写入真机 App 数据库（仅开发期使用）。

流程：停止 App → 通过 run-as 拉出数据库并备份到 build/ → 插入科目/题目 → 转好 WebP 图写回
files/images、files/thumbs → 推回数据库 → 重启 App。

用法：python scripts/import_cases_to_device.py [--serial rcxoea7tcyypqwg6] [--only case|handwritten]
依赖：Pillow、numpy；adb 在 PATH 或 ANDROID_SDK_ROOT/platform-tools。
"""
from __future__ import annotations

import argparse
import io
import json
import re
import shutil
import sqlite3
import subprocess
import sys
import time
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
CASE_DIR = ROOT / "docs" / "case"
PKG = "com.cuotiben.app"
DB_REL = "databases/cuotiben.db"
NOW = int(time.time() * 1000)

ITEM_START = re.compile(r"^(?:[（(]\s*(?:[一二三四五六七八九十\d]+|[A-Ha-h])\s*[)）]|\d+\s*[)）.．、]|[①-⑳]|[A-Ha-h]\s*[.．、)）]|第\s*[一二三四五六七八九十\d]+\s*[问小题题]|(?:答|解|证明|分析|解析|注|提示)\s*[：:])")
LINE_ENDERS = set("。？！；：!?;:")


def join_lines(lines: list[str]) -> str:
    """与 App 内 QuestionText.join 相同的规则。"""
    cleaned = [l.strip() for l in lines if l.strip()]
    out = ""
    for i, line in enumerate(cleaned):
        if i > 0:
            prev = cleaned[i - 1]
            if prev[-1] in LINE_ENDERS or ITEM_START.match(line):
                out += "\n"
            elif _cjk(prev[-1]) or _cjk(line[0]):
                out += ""
            else:
                out += " "
        out += line
    return out


def _cjk(c: str) -> bool:
    code = ord(c)
    return 0x2E80 <= code <= 0x9FFF or 0xF900 <= code <= 0xFAFF or 0xFE30 <= code <= 0xFE4F or 0xFF00 <= code <= 0xFFEF


def adb(serial: str, *args: str, binary: bool = False) -> bytes | str:
    cmd = ["adb", "-s", serial, *args]
    r = subprocess.run(cmd, capture_output=True)
    if r.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} 失败：{r.stderr.decode(errors='replace')}")
    return r.stdout if binary else r.stdout.decode(errors="replace")


def run_as(serial: str, shell_cmd: str) -> str:
    # 远端 shell 会再次拆分参数，整条命令必须作为一个字符串传过去
    return adb(serial, "shell", f"run-as {PKG} sh -c '{shell_cmd}'")


def pull_db(serial: str, work: Path) -> Path:
    for name in [DB_REL, DB_REL + "-wal", DB_REL + "-shm"]:
        target = work / Path(name).name
        r = subprocess.run(["adb", "-s", serial, "exec-out", "run-as", PKG, "cat", name], capture_output=True)
        if r.returncode == 0 and r.stdout:
            target.write_bytes(r.stdout)
        elif name == DB_REL:
            raise SystemExit("拉取数据库失败：" + r.stderr.decode(errors="replace"))
    return work / Path(DB_REL).name


def push_db(serial: str, work: Path) -> None:
    """把 work 目录里的 db / wal / shm 原样推回（三者必须来自同一份快照）。"""
    for name in [DB_REL, DB_REL + "-wal", DB_REL + "-shm"]:
        src = work / Path(name).name
        if src.exists():
            push_bytes(serial, name, src.read_bytes())


def push_bytes(serial: str, rel_path: str, data: bytes) -> None:
    """adb shell 不转发 stdin，改为先 push 到 /data/local/tmp（全局可读），再由 run-as 复制进应用目录。"""
    run_as(serial, f"mkdir -p {rel_path.rsplit('/', 1)[0]}")
    tmp = f"/data/local/tmp/{PKG}-payload"  # 固定名，每次覆盖
    local = ROOT / "build" / "tmp-push"
    local.mkdir(parents=True, exist_ok=True)
    (local / "payload").write_bytes(data)
    adb(serial, "push", str(local / "payload"), tmp)
    adb(serial, "shell", "chmod", "644", tmp)
    run_as(serial, f"cp {tmp} {rel_path}")


def webp(src: Path, max_edge: int, quality: int) -> bytes:
    img = Image.open(src).convert("RGB")
    scale = max_edge / max(img.size)
    if scale < 1:
        img = img.resize((round(img.width * scale), round(img.height * scale)), Image.LANCZOS)
    buf = io.BytesIO()
    img.save(buf, "WEBP", quality=quality)
    return buf.getvalue()


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--serial", default="rcxoea7tcyypqwg6")
    ap.add_argument("--only", choices=["case", "handwritten", "ai"], default=None)
    ap.add_argument("--images-only", action="store_true", help="只补写图片文件，不改数据库")
    args = ap.parse_args()


    sets = []
    if args.only in (None, "case"):
        sets.append((CASE_DIR / "printed", CASE_DIR / "printed" / "cases.json", ""))
    if args.only in (None, "handwritten"):
        sets.append((CASE_DIR / "handwritten", CASE_DIR / "handwritten" / "cases.json", "手写"))
    if args.only in (None, "ai"):
        sets.append((CASE_DIR / "ai-generated", CASE_DIR / "ai-generated" / "cases.json", "AI生成"))
    items = [(d, e) for d, f, _ in sets for e in json.loads(f.read_text(encoding="utf-8"))]

    if args.images_only:
        for base, _, _ in sets:
            for entry in json.loads((base / "cases.json").read_text(encoding="utf-8")):
                name = f"case-{entry['id']}"
                src = base / entry['file']
                if not src.exists():
                    src = base / Path(entry['file']).name
                push_bytes(args.serial, f"files/images/{name}.webp", webp(src, 1600, 80))
                push_bytes(args.serial, f"files/thumbs/{name}.webp", webp(src, 256, 80))
        print("图片已补写")
        return

    stamp = time.strftime("%Y%m%d-%H%M%S")
    work = ROOT / "build" / f"case-import-{stamp}"
    work.mkdir(parents=True)
    backup = work / "backup"
    backup.mkdir()

    adb(args.serial, "shell", "am", "force-stop", PKG)
    db_path = pull_db(args.serial, work)
    for f in work.glob("cuotiben.db*"):
        shutil.copy2(f, backup / f.name)
    print(f"数据库已备份到 {backup}")

    conn = sqlite3.connect(db_path)
    cur = conn.cursor()
    existing_sources = {r[0] for r in cur.execute("SELECT source FROM questions WHERE source LIKE 'case:%'")}
    inserted = skipped = 0
    for i, (base, entry) in enumerate(items):
        source = f"case:{entry['id']}"
        if source in existing_sources:
            skipped += 1
            continue
        stem = join_lines(entry.get("expected_text", entry.get("stem", "")).split("\n"))
        answer = entry.get("answer") or None
        name = f"case-{entry['id']}"
        src = base / entry['file']
        if not src.exists():
            src = base / Path(entry['file']).name
        push_bytes(args.serial, f"files/images/{name}.webp", webp(src, 1600, 80))
        push_bytes(args.serial, f"files/thumbs/{name}.webp", webp(src, 256, 80))

        cur.execute("SELECT id FROM subjects WHERE name = ? AND archived = 0", (entry["subject"],))
        row = cur.fetchone()
        if row is None:
            cur.execute(
                "INSERT INTO subjects(name, colorArgb, sortOrder, archived) VALUES (?, ?, ?, 0)",
                (entry["subject"], 0xFF4F6BED, 100),
            )
            subject_id = cur.lastrowid
        else:
            subject_id = row[0]
        ts = NOW - i * 60_000  # 错开创建时间，列表顺序稳定
        cur.execute(
            """INSERT INTO questions(subjectId, stemText, answerText, analysisText, imagePath, answerImagePath,
               source, grade, difficulty, mastery, starred, createdAt, updatedAt, dueAt, intervalDays,
               easeFactor, repetitions, lapses, lastReviewedAt, deletedAt)
               VALUES (?, ?, ?, NULL, ?, NULL, ?, NULL, 3, 0, 0, ?, ?, ?, 0, 2.5, 0, 0, NULL, NULL)""",
            (subject_id, stem, answer, f"images/{name}.webp", source, ts, ts, ts),
        )
        inserted += 1
    conn.commit()
    cur.execute("PRAGMA wal_checkpoint(TRUNCATE)")  # 需在事务外执行
    conn.commit()
    conn.close()
    push_db(args.serial, work)
    adb(args.serial, "shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    print(f"完成：新增 {inserted} 题，跳过已存在 {skipped} 题；备份目录 {backup}")


if __name__ == "__main__":
    sys.exit(main())
