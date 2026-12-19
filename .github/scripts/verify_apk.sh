#!/usr/bin/env bash
# Strict Android Release APK verification gate.
# Verifies archive integrity, AndroidManifest.xml, signature (apksigner),
# zip alignment (4-byte + 16 KB page alignment info), and package metadata (aapt/aapt2).
# Exits non-zero on ANY failure so an invalid or unsigned APK is never published.
set -euo pipefail

if [ "$#" -lt 1 ]; then
  echo "Usage: $0 <apk-path> [expected-package-id] [expected-version-code] [expected-version-name]" >&2
  exit 1
fi

APK_PATH="$1"
EXPECTED_PACKAGE="${2:-com.erdcontrol.bluetooth}"
EXPECTED_VERSION_CODE="${3:-}"
EXPECTED_VERSION_NAME="${4:-}"

if [ ! -f "$APK_PATH" ] || [ ! -s "$APK_PATH" ]; then
  echo "::error::APK file is missing or empty: ${APK_PATH}"
  exit 1
fi

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK_ROOT" ] || [ ! -d "$SDK_ROOT/build-tools" ]; then
  echo "::error::Android SDK build-tools directory not found (ANDROID_SDK_ROOT=${SDK_ROOT:-unset})."
  exit 1
fi

BT_DIR="$(find "$SDK_ROOT/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
if [ -z "$BT_DIR" ]; then
  echo "::error::No installed build-tools versions found under ${SDK_ROOT}/build-tools."
  exit 1
fi

APKSIGNER="${BT_DIR}/apksigner"
ZIPALIGN="${BT_DIR}/zipalign"
AAPT_BIN="${BT_DIR}/aapt"
if [ ! -x "$AAPT_BIN" ]; then
  AAPT_BIN="${BT_DIR}/aapt2"
fi

echo "Using Android SDK build-tools: ${BT_DIR}"
echo "Verifying APK: ${APK_PATH} ($(du -h "$APK_PATH" | awk '{print $1}'))"

echo ""
echo "=== [1/5] Archive integrity (unzip -tq) ==="
unzip -tq "$APK_PATH"
echo "OK: ZIP/APK archive is readable and uncorrupted."

echo ""
echo "=== [2/5] Required package entries ==="
APK_ENTRIES="$(unzip -l "$APK_PATH")"
if ! printf '%s\n' "$APK_ENTRIES" | grep -qE '[[:space:]]AndroidManifest\.xml$'; then
  echo "::error::APK is missing AndroidManifest.xml."
  exit 1
fi
if ! printf '%s\n' "$APK_ENTRIES" | grep -qE '[[:space:]]classes\.dex$'; then
  echo "::error::APK is missing classes.dex."
  exit 1
fi
echo "OK: AndroidManifest.xml and classes.dex present."

echo ""
echo "=== [3/5] Signature verification (apksigner) ==="
if [ ! -x "$APKSIGNER" ]; then
  echo "::error::apksigner not found at ${APKSIGNER}"
  exit 1
fi
SIGN_OUT="$("$APKSIGNER" verify --verbose --print-certs "$APK_PATH" 2>&1)" || {
  echo "$SIGN_OUT"
  echo "::error::APK signature verification FAILED. Unsigned or improperly signed APKs cannot be installed on Android."
  exit 1
}
echo "$SIGN_OUT"

echo ""
echo "=== [4/5] Alignment verification (zipalign -c -v 4) ==="
if [ ! -x "$ZIPALIGN" ]; then
  echo "::error::zipalign not found at ${ZIPALIGN}"
  exit 1
fi
ALIGN_OUT="$("$ZIPALIGN" -c -v 4 "$APK_PATH" 2>&1)" || {
  printf '%s\n' "$ALIGN_OUT" | tail -n 30
  echo "::error::APK 4-byte zipalign verification FAILED."
  exit 1
}
printf '%s\n' "$ALIGN_OUT" | tail -n 5
if "$ZIPALIGN" -c -P 16 -v 4 "$APK_PATH" >/dev/null 2>&1; then
  echo "OK: 16 KB page alignment check also passed."
else
  echo "::warning::16 KB page alignment check reported unaligned entries (standard 4-byte alignment passed)."
fi

echo ""
echo "=== [5/5] Package metadata verification (aapt dump badging) ==="
if [ ! -x "$AAPT_BIN" ]; then
  echo "::error::Neither aapt nor aapt2 found under ${BT_DIR}"
  exit 1
fi
BADGING="$("$AAPT_BIN" dump badging "$APK_PATH" 2>&1)" || {
  echo "$BADGING"
  echo "::error::Failed to parse APK metadata via ${AAPT_BIN}."
  exit 1
}

PKG_LINE="$(printf '%s\n' "$BADGING" | grep -m1 '^package:' || true)"
PKG_NAME="$(printf '%s\n' "$PKG_LINE" | sed -n "s/^package: name='\([^']*\)'.*/\1/p")"
PKG_CODE="$(printf '%s\n' "$PKG_LINE" | sed -n "s/.*[[:space:]]versionCode='\([^']*\)'.*/\1/p")"
PKG_VER="$(printf '%s\n' "$PKG_LINE" | sed -n "s/.*[[:space:]]versionName='\([^']*\)'.*/\1/p")"
MIN_SDK="$(printf '%s\n' "$BADGING" | sed -n "s/^sdkVersion:'\([^']*\)'.*/\1/p" | head -n 1)"
TARGET_SDK="$(printf '%s\n' "$BADGING" | sed -n "s/^targetSdkVersion:'\([^']*\)'.*/\1/p" | head -n 1)"
APP_LABEL="$(printf '%s\n' "$BADGING" | sed -n "s/^application-label:'\([^']*\)'.*/\1/p" | head -n 1)"
LAUNCH_ACT="$(printf '%s\n' "$BADGING" | sed -n "s/^launchable-activity: name='\([^']*\)'.*/\1/p" | head -n 1)"
NATIVE_CODE="$(printf '%s\n' "$BADGING" | grep -m1 '^native-code:' || true)"

echo "Package Name      : ${PKG_NAME:-MISSING}"
echo "App Label         : ${APP_LABEL:-MISSING}"
echo "versionCode       : ${PKG_CODE:-MISSING}"
echo "versionName       : ${PKG_VER:-MISSING}"
echo "minSdkVersion     : ${MIN_SDK:-MISSING}"
echo "targetSdkVersion  : ${TARGET_SDK:-MISSING}"
echo "Launch Activity   : ${LAUNCH_ACT:-MISSING}"
echo "Architectures     : ${NATIVE_CODE:-none}"

if [ -z "$PKG_NAME" ]; then
  echo "::error::APK package name is missing or invalid."
  exit 1
fi
if [ -n "$EXPECTED_PACKAGE" ] && [ "$PKG_NAME" != "$EXPECTED_PACKAGE" ]; then
  echo "::error::Package name mismatch: expected '${EXPECTED_PACKAGE}', got '${PKG_NAME}'."
  exit 1
fi
if [ -n "$EXPECTED_VERSION_CODE" ] && [ "$PKG_CODE" != "$EXPECTED_VERSION_CODE" ]; then
  echo "::error::versionCode mismatch: expected '${EXPECTED_VERSION_CODE}', got '${PKG_CODE}'."
  exit 1
fi
if [ -n "$EXPECTED_VERSION_NAME" ] && [ "$PKG_VER" != "$EXPECTED_VERSION_NAME" ]; then
  echo "::error::versionName mismatch: expected '${EXPECTED_VERSION_NAME}', got '${PKG_VER}'."
  exit 1
fi
if printf '%s\n' "$PKG_LINE" | grep -q "split="; then
  echo "::error::APK appears to be a split APK, not a standalone installable APK: ${PKG_LINE}"
  exit 1
fi
if [ -z "$APP_LABEL" ]; then
  echo "::error::Application label is missing in APK manifest."
  exit 1
fi
if ! printf '%s\n' "$BADGING" | grep -q '^application-icon-'; then
  echo "::error::No application launcher icon entries found in APK badging output."
  exit 1
fi
echo "Standalone APK    : YES (non-split)"
echo "Launcher Icon     : VERIFIED"
if [ -z "$MIN_SDK" ]; then
  echo "::error::minSdkVersion is missing in APK manifest."
  exit 1
fi
if [ -z "$LAUNCH_ACT" ]; then
  echo "::error::No launchable MAIN/LAUNCHER activity found in APK."
  exit 1
fi

CERT_SHA256="$(printf '%s\n' "$SIGN_OUT" | sed -n 's/.*Signer.*certificate SHA-256 digest: //p' | head -n 1 || true)"
echo ""
echo "APK VALIDATION PASSED: ${APK_PATH}"
if [ -n "${GITHUB_OUTPUT:-}" ]; then
  {
    echo "package_name=${PKG_NAME}"
    echo "version_code=${PKG_CODE}"
    echo "version_name=${PKG_VER}"
    echo "min_sdk=${MIN_SDK}"
    echo "target_sdk=${TARGET_SDK}"
    echo "cert_sha256=${CERT_SHA256}"
  } >> "$GITHUB_OUTPUT"
fi
