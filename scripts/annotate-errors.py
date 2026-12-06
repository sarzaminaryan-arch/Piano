#!/usr/bin/env python3
"""خطاهای کامپایل و تست Gradle را به annotation گیت‌هاب تبدیل می‌کند.

چرا: در این محیط دسترسی به لاگ کامل اجرا همیشه ممکن نیست، و بدون annotation باید
حدس زد کدام فایل مشکل دارد. خروجی این اسکریپت روی صفحهٔ اجرا و در تب «Annotations» دیده می‌شود.

قالب‌های پشتیبانی‌شده:
  e: file:///path/File.kt:12:34 message      (خطای کامپایل Kotlin)
  w: file:///path/File.kt:12:34 message      (هشدار)
  File.kt:12: error: message                 (javac)
  Task :app:testDebugUnitTest FAILED         (تسک شکست‌خورده)
"""

from __future__ import annotations

import glob
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

KOTLIN = re.compile(r"^(?P<severity>[ew]): file://(?P<file>[^:]+):(?P<line>\d+):(?P<col>\d+) (?P<message>.*)$")
JAVAC = re.compile(r"^(?P<file>[^:\s]+\.java):(?P<line>\d+): error: (?P<message>.*)$")
TASK = re.compile(r"^> Task (?P<task>:\S+) FAILED$")
TEST_FAIL = re.compile(r"^(?P<test>\S+) > (?P<method>\S+) FAILED$")

MAX_ANNOTATIONS = 40


def annotation(level: str, path: str, line: int | None, title: str, message: str) -> None:
    print(f"::{level} file={path}" + (f",line={line}" if line else "") + f",title={title}::{message}")


def main(argv: list[str]) -> int:
    if len(argv) < 2:
        print("usage: annotate-errors.py <gradle-log>", file=sys.stderr)
        return 2

    log = Path(argv[1])
    if not log.exists():
        print(f"::warning::لاگ Gradle پیدا نشد: {log}")
        return 0

    repo = Path.cwd()
    count = 0
    seen: set[str] = set()

    for raw in log.read_text(errors="replace").splitlines():
        line = raw.rstrip()

        match = KOTLIN.match(line)
        if match:
            path = Path(match["file"])
            try:
                rel = path.resolve().relative_to(repo.resolve())
            except ValueError:
                rel = path
            message = match["message"][:900]
            key = f"{rel}:{match['line']}:{message}"
            if key in seen or count >= MAX_ANNOTATIONS:
                continue
            seen.add(key)
            level = "error" if match["severity"] == "e" else "warning"
            annotation(level, str(rel), int(match["line"]), "خطای Kotlin", message)
            count += 1
            continue

        match = JAVAC.match(line)
        if match and count < MAX_ANNOTATIONS:
            annotation("error", match["file"], int(match["line"]), "خطای Java", match["message"][:900])
            count += 1
            continue

        match = TEST_FAIL.match(line)
        if match and count < MAX_ANNOTATIONS:
            annotation("error", ".", None, "تست شکست‌خورده", f"{match['test']} → {match['method']}")
            count += 1
            continue

        match = TASK.match(line)
        if match and count < MAX_ANNOTATIONS:
            annotation("error", ".", None, "تسک شکست‌خورده", match["task"])
            count += 1

    # جزئیات شکست تست‌ها از گزارش XML خوانده می‌شود (قابل‌اعتمادتر از لاگ).
    for xml_path in sorted(glob.glob("*/build/test-results/*/TEST-*.xml")) + sorted(
        glob.glob("app/build/test-results/*/TEST-*.xml")
    ):
        try:
            root = ET.parse(xml_path).getroot()
        except ET.ParseError:
            continue
        for case in root.iter("testcase"):
            failure = case.find("failure")
            if failure is None:
                failure = case.find("error")
            if failure is None or count >= MAX_ANNOTATIONS:
                continue
            message = (failure.get("message") or failure.text or "").strip()
            first_line = message.splitlines()[0] if message else "بدون پیام"
            annotation(
                "error",
                xml_path,
                None,
                "تست شکست‌خورده",
                f"{root.get('name','').split('.')[-1]} › {case.get('name')} — {first_line}"[:900],
            )
            count += 1

    if count == 0:
        # هیچ الگوی شناخته‌شده‌ای نبود؛ حداقل آخرین خطوط مهم را نشان بده.
        interesting = [
            l for l in log.read_text(errors="replace").splitlines()
            if "FAILURE" in l or "What went wrong" in l or l.startswith("Caused by")
        ][:10]
        if interesting:
            print("::error title=Gradle failure::" + " | ".join(interesting)[:900])
        else:
            print("::warning::خطایی در قالب شناخته‌شده پیدا نشد؛ لاگ کامل در آرتیفکت است.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
