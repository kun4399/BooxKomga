#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

TAG="${1:-v0.0.2}"
VERSION="${TAG#v}"

if [[ ! -f "signing.properties" ]]; then
  echo "Error: signing.properties not found. Run ./scripts/init-release-signing.sh first." >&2
  exit 1
fi

SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
if [[ ! -d "$SDK_DIR/build-tools" ]]; then
  echo "Error: Android build-tools not found under $SDK_DIR/build-tools" >&2
  exit 1
fi

APKSIGNER="$(ls -1 "$SDK_DIR"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -n 1)"
if [[ -z "$APKSIGNER" ]]; then
  echo "Error: apksigner not found." >&2
  exit 1
fi

./gradlew :app:assembleRelease --no-daemon

SIGNED_APK="app/build/outputs/apk/release/app-release.apk"
if [[ ! -f "$SIGNED_APK" ]]; then
  SIGNED_APK="$(find app/build/outputs/apk/release -maxdepth 1 -type f -name '*.apk' ! -name '*-unsigned.apk' | head -n 1)"
fi

if [[ -z "$SIGNED_APK" || ! -f "$SIGNED_APK" ]]; then
  echo "Error: signed release APK not found." >&2
  echo "Output directory: app/build/outputs/apk/release" >&2
  exit 1
fi

"$APKSIGNER" verify --verbose "$SIGNED_APK"

echo "Signed APK: $SIGNED_APK"
shasum -a 256 "$SIGNED_APK"

if ! command -v gh >/dev/null 2>&1; then
  echo "gh CLI not found. Skipping GitHub release creation."
  exit 0
fi

NOTES=$(cat <<TXT
BooxKomga ${VERSION}

- Rewrote README with English-first bilingual content and updated screenshots.
- Added reusable local release-signing workflow.
- Added automated release helper script.
TXT
)

if gh release view "$TAG" >/dev/null 2>&1; then
  gh release upload "$TAG" "$SIGNED_APK" --clobber
  gh release edit "$TAG" --title "BooxKomga ${VERSION}" --notes "$NOTES"
else
  gh release create "$TAG" "$SIGNED_APK" --title "BooxKomga ${VERSION}" --notes "$NOTES"
fi

echo "Release published: $TAG"
