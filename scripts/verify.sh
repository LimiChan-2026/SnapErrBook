#!/usr/bin/env bash
# 项目验收脚本：编译 + 全部 JVM 单测
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew --console=plain :app:assembleDebug :app:testDebugUnitTest "$@"
