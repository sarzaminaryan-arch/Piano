#!/usr/bin/env bash
# خلاصهٔ ساخت و تست را در صفحهٔ اجرای گیت‌هاب می‌نویسد.
# جدا از YAML است تا بشود سینتکسش را محلی هم بررسی کرد: bash -n scripts/ci-summary.sh
set -uo pipefail

OUT="${GITHUB_STEP_SUMMARY:-/dev/stdout}"

test_summary() {
    local found=0
    for dir in */build/test-results/*/; do
        [ -d "$dir" ] && ls "$dir"TEST-*.xml >/dev/null 2>&1 && found=1
    done
    if [ "$found" = "0" ]; then
        echo "- نتیجه‌ای ثبت نشده"
        return
    fi
    python3 - <<'PY'
import glob, xml.etree.ElementTree as ET
total = failures = skipped = errors = 0
names = []
for path in glob.glob("*/build/test-results/*/TEST-*.xml"):
    root = ET.parse(path).getroot()
    total += int(root.get("tests", 0))
    failures += int(root.get("failures", 0))
    errors += int(root.get("errors", 0))
    skipped += int(root.get("skipped", 0))
    names.append(root.get("name", "?").split(".")[-1])
print(f"- کل تست‌ها: **{total}** · شکست: **{failures}** · خطا: **{errors}** · رد‌شده: {skipped}")
if names:
    print("- کلاس‌های تست: " + "، ".join(sorted(names)))
PY
}

apk_summary() {
    local dir="app/build/outputs/apk/debug"
    if ! ls "$dir"/*.apk >/dev/null 2>&1; then
        echo "- APK ساخته نشد"
        return
    fi
    local f size
    for f in "$dir"/*.apk; do  # shellcheck disable=SC2045
        size=$(du -h "$f" | cut -f1)
        echo "- \`$(basename "$f")\` — $size"
    done
}

{
    echo "## نتیجهٔ ساخت"
    echo ""
    echo "| مورد | مقدار |"
    echo "|---|---|"
    echo "| شاخه | \`${GITHUB_REF_NAME:-local}\` |"
    echo "| کامیت | \`${GITHUB_SHA:0:8}\` |"
    echo ""
    echo "### APK"
    echo ""
    apk_summary
    echo ""
    echo "### تست‌های واحد"
    echo ""
    test_summary
} >> "$OUT"
