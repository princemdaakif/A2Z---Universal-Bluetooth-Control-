#!/usr/bin/env bash
# One-time generator for the permanent ERD CONTROL Android release keystore.
# Run this ONCE on your local machine — NEVER run it in GitHub Actions!
# Keep the generated .jks file and passwords backed up safely outside the repository.
set -euo pipefail

KEYSTORE_DIR="${HOME}/.android-keystores"
KEYSTORE_PATH="${1:-${KEYSTORE_DIR}/erd-control-release.jks}"
KEY_ALIAS="${2:-upload}"

if [ -f "$KEYSTORE_PATH" ]; then
  echo "ERROR: Keystore already exists at: ${KEYSTORE_PATH}" >&2
  echo "Refusing to overwrite your permanent release signing key." >&2
  exit 1
fi

if ! command -v keytool >/dev/null 2>&1; then
  echo "ERROR: keytool not found. Install JDK 17 or JDK 21 and retry." >&2
  exit 1
fi

mkdir -p "$(dirname "$KEYSTORE_PATH")"

read -r -s -p "Enter new keystore password (min 6 chars): " STORE_PW
echo
read -r -s -p "Confirm keystore password: " STORE_PW_CONFIRM
echo
if [ "$STORE_PW" != "$STORE_PW_CONFIRM" ] || [ "${#STORE_PW}" -lt 6 ]; then
  echo "ERROR: Passwords do not match or are shorter than 6 characters." >&2
  exit 1
fi

read -r -s -p "Enter key password (press Enter to reuse keystore password): " KEY_PW
echo
if [ -z "$KEY_PW" ]; then
  KEY_PW="$STORE_PW"
fi

read -r -p "Certificate Name (CN) [ERD CONTROL]: " CERT_CN
CERT_CN="${CERT_CN:-ERD CONTROL}"
read -r -p "Organization (O) [ERD CONTROL]: " CERT_O
CERT_O="${CERT_O:-ERD CONTROL}"
read -r -p "Country code (C) [US]: " CERT_C
CERT_C="${CERT_C:-US}"

keytool -genkeypair -v \
  -keystore "$KEYSTORE_PATH" \
  -storetype PKCS12 \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storepass "$STORE_PW" \
  -keypass "$KEY_PW" \
  -dname "CN=${CERT_CN}, O=${CERT_O}, C=${CERT_C}"

echo ""
echo "=== Permanent Release Keystore Created ==="
echo "Path  : ${KEYSTORE_PATH}"
echo "Alias : ${KEY_ALIAS}"
keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$STORE_PW" -alias "$KEY_ALIAS" | grep -E "SHA1:|SHA256:|Valid from:" || true

echo ""
echo "=== GitHub Repository Secrets to Configure ==="
echo "Open: GitHub Repo -> Settings -> Secrets and variables -> Actions -> New repository secret"
echo ""
echo "1. ANDROID_KEYSTORE_BASE64  -> base64 output of the file (single line):"
if base64 --help 2>&1 | grep -q -- '-w'; then
  echo "   Run: base64 -w 0 \"${KEYSTORE_PATH}\""
else
  echo "   Run: base64 -i \"${KEYSTORE_PATH}\" | tr -d '\\n'"
fi
echo "2. ANDROID_KEYSTORE_PASSWORD -> (the keystore password you entered)"
echo "3. ANDROID_KEY_ALIAS         -> ${KEY_ALIAS}"
echo "4. ANDROID_KEY_PASSWORD      -> (the key password you entered)"
echo ""
echo "IMPORTANT:"
echo "- Do NOT commit ${KEYSTORE_PATH} to Git."
echo "- Back up this file and both passwords in a secure password manager/vault."
echo "- Use this SAME keystore for every future update so Android allows in-place upgrades."
