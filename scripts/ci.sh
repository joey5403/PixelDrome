#!/bin/bash
# Local CI — run this before every push/release (docs/ROADMAP.md quality track).
#
#   ./scripts/ci.sh          # unit tests + lint + debug/release builds
#   ./scripts/ci.sh --device  # …plus the device e2e journey (needs adb device)
#
# Deliberately local-only: no GitHub Actions (project decision).
set -euo pipefail
cd "$(dirname "$0")/../android"

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk}"

echo "== unit tests =="
./gradlew :app:testDebugUnitTest --console=plain

echo "== lint =="
./gradlew :app:lintDebug --console=plain

echo "== builds (debug + release/R8) =="
./gradlew :app:assembleDebug :app:assembleRelease --console=plain

if [ "${1:-}" = "--device" ]; then
  echo "== device e2e (bilingual journeys + dither) =="
  ./gradlew connectedDebugAndroidTest --console=plain
fi

echo "== CI GREEN =="
