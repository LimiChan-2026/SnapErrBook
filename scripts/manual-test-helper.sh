#!/usr/bin/env bash
# 一键真机手测辅助：安装 → 冷启动计时 → 截图 → logcat → meminfo
# 用法：./scripts/manual-test-helper.sh
set -euo pipefail
cd "$(dirname "$0")/.."

APK="app/build/outputs/apk/debug/app-debug.apk"
PKG="com.cuotiben.app"
ACTIVITY="$PKG/.MainActivity"
OUT="docs/manual-shots"

ADB="${ADB:-adb}"
if ! command -v "$ADB" >/dev/null 2>&1; then
  ADB="/d/Environment/Android/SDK/platform-tools/adb.exe"
fi

if [ ! -f "$APK" ]; then
  echo "缺少 APK：$APK" >&2
  echo "先运行：./gradlew :app:assembleDebug" >&2
  exit 1
fi

if ! "$ADB" devices | awk 'NR>1 && $2=="device" {found=1} END {exit !found}'; then
  echo "未检测到设备。请用 USB 连接手机并开启「USB 调试」。" >&2
  "$ADB" devices >&2
  exit 2
fi

mkdir -p "$OUT"

echo "== 安装 APK =="
"$ADB" install -r "$APK"

echo "== 冷启动计时（T-14） =="
"$ADB" shell am force-stop "$PKG"
"$ADB" logcat -c
START_OUTPUT=$("$ADB" shell am start -W -n "$ACTIVITY" | tr -d '\r')
echo "$START_OUTPUT"
TOTAL_TIME=$(echo "$START_OUTPUT" | awk -F': ' '/^TotalTime:/ {print $2}')
if [ -n "${TOTAL_TIME:-}" ]; then
  echo "冷启动 TotalTime = ${TOTAL_TIME} ms（记入 T-14）"
fi

sleep 3
"$ADB" exec-out screencap -p > "$OUT/01-launch.png"
"$ADB" logcat -d -s CuotiBen:V AndroidRuntime:E > "$OUT/launch-logcat.txt"
"$ADB" shell dumpsys meminfo "$PKG" > "$OUT/meminfo.txt"

MODEL=$("$ADB" shell getprop ro.product.model | tr -d '')
REPORT="$OUT/report-template.md"
{
  echo "# 手测结果模板"
  echo
  echo "- 设备：${MODEL}"
  echo "- 冷启动 TotalTime：${TOTAL_TIME:-未采集} ms"
  echo "- meminfo：docs/manual-shots/meminfo.txt"
  echo "- 时间：$(date '+%Y-%m-%d %H:%M')"
  echo
  echo "## 请填写（通过 / 失败:<现象>）"
  echo
  echo "- M-05 三种光照："
  echo "- M-13 次日 08:00 通知："
  echo "- M-14 A4 实体打印："
  echo "- M-17 1000 条帧率："
  echo
  echo "回传一行：\`5通过 13通过 14通过 17通过\`（失败项写现象）"
} > "$REPORT"

echo
echo "已输出："
echo "  $OUT/01-launch.png"
echo "  $OUT/launch-logcat.txt"
echo "  $OUT/meminfo.txt"
echo "  $REPORT"
echo
echo "接下来按 MANUAL_TESTS.md 走 M-01～M-18，回传一行结果，例如："
echo "  1通过 2通过 3失败:列表空 其余未测"
