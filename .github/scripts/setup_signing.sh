#!/usr/bin/env bash
# Fully automated one-time Android release signing & GitHub Actions secret setup
# for ERD CONTROL (Linux / macOS / WSL / Git Bash).
#
# What it does:
#   1. Reuses an existing permanent keystore if found (NEVER overwrites it).
#   2. Otherwise generates a permanent RSA-2048 keystore (validity: 10,000 days / ~27.4 years)
#      with a cryptographically secure random password and unique alias.
#   3. Stores the keystore, protected metadata, and backup copy OUTSIDE this repository (chmod 700/600).
#   4. Never prints passwords or base64 keystore contents to stdout/logs.
#   5. If GitHub CLI (gh) is authenticated, automatically sets all 4 GitHub Actions
#      repository secrets via stdin and verifies their names via `gh secret list`.
#   6. Otherwise writes a protected local recovery/setup package outside the repo.
#
# Usage:
#   bash .github/scripts/setup_signing.sh [owner/repo]
#
# Optional flags / env overrides:
#   SIGNING_DIR   Protected directory outside repo (default: $HOME/.android-keystores/erd-control)
#   DRY_RUN=1     Generate keystore & backup locally without calling GitHub APIs.
set -euo pipefail

REPO_ARG="${1:-}"
SIGNING_DIR="${SIGNING_DIR:-${HOME}/.android-keystores/erd-control}"
BACKUP_DIR="${SIGNING_DIR}/backups"
KEYSTORE_PATH="${SIGNING_DIR}/erd-control-release.jks"
META_PATH="${SIGNING_DIR}/signing-metadata.env"
SETUP_PKG="${SIGNING_DIR}/SIGNING_SETUP_PACKAGE.txt"
RECOVERY_FILE="${SIGNING_DIR}/RECOVERY.txt"
DRY_RUN="${DRY_RUN:-0}"

# ------------------------------------------------------------------------------
# Prerequisite checks
# ------------------------------------------------------------------------------
for tool in keytool base64; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    echo "ERROR: Required tool '${tool}' not found. Install JDK 17/21 and retry." >&2
    exit 1
  fi
done

rand_secret() {
  if command -v openssl >/dev/null 2>&1; then
    openssl rand -base64 32 | tr -d '\r\n/+= ' | cut -c1-32
  elif command -v python3 >/dev/null 2>&1; then
    python3 -c 'import secrets, string; a=string.ascii_letters+string.digits; print("".join(secrets.choice(a) for _ in range(32)))'
  else
    head -c 48 /dev/urandom | base64 | tr -d '\r\n/+= ' | cut -c1-32
  fi
}

rand_hex() {
  if command -v openssl >/dev/null 2>&1; then
    openssl rand -hex 4
  elif command -v python3 >/dev/null 2>&1; then
    python3 -c 'import secrets; print(secrets.token_hex(4))'
  else
    head -c 8 /dev/urandom | od -An -tx1 | tr -d ' \n' | cut -c1-8
  fi
}

# Create protected directories outside the repository
mkdir -p "$SIGNING_DIR" "$BACKUP_DIR"
chmod 700 "$SIGNING_DIR" "$BACKUP_DIR" 2>/dev/null || true

# ------------------------------------------------------------------------------
# Step 1: Detect existing permanent keystore or create a new one ONCE
# ------------------------------------------------------------------------------
if [ -f "$KEYSTORE_PATH" ]; then
  echo "[OK] Existing permanent release keystore detected: ${KEYSTORE_PATH}"
  echo "     Refusing to overwrite or regenerate signing key."
  if [ ! -f "$META_PATH" ]; then
    echo "ERROR: Existing keystore found without metadata file '${META_PATH}'." >&2
    echo "       Restore '${META_PATH}' or enter your existing alias/passwords manually in GitHub Secrets." >&2
    exit 1
  fi
  # shellcheck disable=SC1090
  source "$META_PATH"
  if [ -z "${KEY_ALIAS:-}" ] || [ -z "${STORE_PASSWORD:-}" ] || [ -z "${KEY_PASSWORD:-}" ]; then
    echo "ERROR: Incomplete metadata in '${META_PATH}'. Existing keystore was NOT modified." >&2
    exit 1
  fi
else
  echo "[*] No permanent release keystore found. Generating a new one-time keystore..."
  KEY_ALIAS="erd-control-$(rand_hex)"
  STORE_PASSWORD="$(rand_secret)"
  KEY_PASSWORD="$STORE_PASSWORD"
  CREATED_UTC="$(date -u '+%Y-%m-%dT%H:%M:%SZ')"

  umask 077
  keytool -genkeypair -noprompt \
    -keystore "$KEYSTORE_PATH" \
    -storetype PKCS12 \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -storepass "$STORE_PASSWORD" \
    -keypass "$KEY_PASSWORD" \
    -dname "CN=ERD CONTROL Release, O=ERD CONTROL, C=US" >/dev/null

  chmod 600 "$KEYSTORE_PATH"

  cat > "$META_PATH" <<EOF
KEY_ALIAS='${KEY_ALIAS}'
STORE_PASSWORD='${STORE_PASSWORD}'
KEY_PASSWORD='${KEY_PASSWORD}'
CREATED_UTC='${CREATED_UTC}'
EOF
  chmod 600 "$META_PATH"
  echo "[OK] Generated permanent RSA-2048 keystore (10,000 days validity, alias: ${KEY_ALIAS})."
fi

# Verify keystore can be opened without printing secrets
if ! keytool -list -keystore "$KEYSTORE_PATH" -storepass "$STORE_PASSWORD" -alias "$KEY_ALIAS" >/dev/null 2>&1; then
  echo "ERROR: Failed to verify keystore '${KEYSTORE_PATH}' with configured alias/password." >&2
  exit 1
fi

CERT_SHA256="$(
  keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$STORE_PASSWORD" -alias "$KEY_ALIAS" 2>/dev/null \
    | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' | head -n 1 || true
)"
CERT_VALIDITY="$(
  keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$STORE_PASSWORD" -alias "$KEY_ALIAS" 2>/dev/null \
    | grep -m1 'Valid from:' | sed 's/^[[:space:]]*//' || true
)"

# ------------------------------------------------------------------------------
# Step 2: Automatic timestamped backup & recovery documentation (outside repo)
# ------------------------------------------------------------------------------
STAMP="$(date -u '+%Y%m%d-%H%M%S')"
BACKUP_KS="${BACKUP_DIR}/erd-control-release-${STAMP}.jks"
if [ ! -f "${BACKUP_DIR}/erd-control-release-primary.jks" ]; then
  cp -p "$KEYSTORE_PATH" "${BACKUP_DIR}/erd-control-release-primary.jks"
  chmod 600 "${BACKUP_DIR}/erd-control-release-primary.jks"
fi
cp -p "$KEYSTORE_PATH" "$BACKUP_KS"
chmod 600 "$BACKUP_KS"

cat > "$RECOVERY_FILE" <<EOF
ERD CONTROL — Permanent Android Signing Recovery Notes
======================================================
Keystore Location : ${KEYSTORE_PATH}
Backup Location   : ${BACKUP_DIR}/erd-control-release-primary.jks
Timestamped Copy  : ${BACKUP_KS}
Metadata File     : ${META_PATH} (contains alias + passwords; keep encrypted/private)
Key Alias         : ${KEY_ALIAS}
Cert SHA-256      : ${CERT_SHA256:-unavailable}
${CERT_VALIDITY}

CRITICAL RULES
1. NEVER commit any .jks, .keystore, or signing-metadata.env file to Git.
2. Copy '${SIGNING_DIR}' to an encrypted backup drive or password manager vault.
3. Always use this SAME keystore for every future ERD CONTROL update so Android
   allows in-place upgrades without uninstalling.
4. Re-running setup_signing.sh / setup_signing.ps1 reuses this existing keystore
   and NEVER overwrites or replaces it.
EOF
chmod 600 "$RECOVERY_FILE"
echo "[OK] Backup and recovery instructions saved under: ${SIGNING_DIR}"
echo "     Certificate SHA-256: ${CERT_SHA256:-unavailable}"

# ------------------------------------------------------------------------------
# Step 3: Encode keystore to single-line base64 in memory / temp file only
# ------------------------------------------------------------------------------
TMP_B64="$(mktemp)"
trap 'rm -f "$TMP_B64"' EXIT
chmod 600 "$TMP_B64"
base64 "$KEYSTORE_PATH" | tr -d '\r\n' > "$TMP_B64"

if [ ! -s "$TMP_B64" ]; then
  echo "ERROR: Base64 encoding produced an empty file." >&2
  exit 1
fi

# ------------------------------------------------------------------------------
# Step 4: Configure GitHub Actions repository secrets if authorized via gh CLI
# ------------------------------------------------------------------------------
detect_repo() {
  if [ -n "$REPO_ARG" ]; then
    printf '%s' "$REPO_ARG"
    return 0
  fi
  if git remote get-url origin >/dev/null 2>&1; then
    local url
    url="$(git remote get-url origin)"
    url="${url%.git}"
    case "$url" in
      *github.com[:/]*)
        printf '%s' "$url" | sed -E 's#.*github\.com[:/]([^/]+/[^/]+)$#\1#'
        return 0
        ;;
    esac
  fi
  return 1
}

write_setup_package() {
  local reason="$1"
  cat > "$SETUP_PKG" <<EOF
ERD CONTROL — GitHub Signing Secret Setup Package
=================================================
Status: GitHub secrets were NOT uploaded automatically.
Reason: ${reason}

Local Protected Files (NEVER commit to Git):
  Keystore : ${KEYSTORE_PATH}
  Metadata : ${META_PATH}
  Backup   : ${BACKUP_DIR}/erd-control-release-primary.jks
  Recovery : ${RECOVERY_FILE}

Cert SHA-256: ${CERT_SHA256:-unavailable}
Key Alias   : ${KEY_ALIAS}

OPTION A — Automatic Upload via GitHub CLI (Recommended)
  1. Install GitHub CLI: https://cli.github.com/
  2. Authorize: gh auth login
  3. Re-run: bash .github/scripts/setup_signing.sh <owner/repo>
     (It will reuse your existing keystore and upload all 4 secrets securely.)

OPTION B — Manual Secret Entry in GitHub Web UI
  Open: GitHub Repo -> Settings -> Secrets and variables -> Actions -> New repository secret
  Add these 4 repository SECRETS (NOT variables):
    1. ANDROID_KEYSTORE_BASE64    -> base64 content of ${KEYSTORE_PATH} (single line, no newlines)
    2. ANDROID_KEYSTORE_PASSWORD  -> STORE_PASSWORD value in ${META_PATH}
    3. ANDROID_KEY_ALIAS          -> ${KEY_ALIAS}
    4. ANDROID_KEY_PASSWORD       -> KEY_PASSWORD value in ${META_PATH}

  (To copy base64 without printing it to screen on Linux:
     base64 -w 0 "${KEYSTORE_PATH}" | xclip -selection clipboard
   or macOS:
     base64 -i "${KEYSTORE_PATH}" | tr -d '\\n' | pbcopy)
EOF
  chmod 600 "$SETUP_PKG"
}

if [ "$DRY_RUN" = "1" ]; then
  write_setup_package "DRY_RUN=1 requested; GitHub API upload skipped."
  echo "[DRY_RUN] Local keystore verified and setup package written to: ${SETUP_PKG}"
  exit 0
fi

if ! command -v gh >/dev/null 2>&1; then
  write_setup_package "GitHub CLI (gh) is not installed on this machine."
  echo "[WARN] GitHub CLI (gh) not found — secrets were NOT uploaded."
  echo "       Protected setup package written to: ${SETUP_PKG}"
  echo "       Install gh, run 'gh auth login', then re-run this script."
  exit 0
fi

if ! gh auth status >/dev/null 2>&1; then
  write_setup_package "GitHub CLI (gh) is not authenticated."
  echo "[WARN] GitHub CLI is not authenticated — secrets were NOT uploaded."
  echo "       Run 'gh auth login', then re-run this script."
  echo "       Protected setup package written to: ${SETUP_PKG}"
  exit 0
fi

TARGET_REPO="$(detect_repo || true)"
if [ -z "$TARGET_REPO" ]; then
  write_setup_package "Could not detect GitHub repository slug (owner/repo)."
  echo "[WARN] Could not detect GitHub repository — secrets were NOT uploaded."
  echo "       Re-run with: bash .github/scripts/setup_signing.sh <owner/repo>"
  echo "       Protected setup package written to: ${SETUP_PKG}"
  exit 0
fi

echo "[*] Configuring 4 encrypted GitHub Actions secrets on '${TARGET_REPO}' (values hidden)..."
gh secret set ANDROID_KEYSTORE_BASE64   --repo "$TARGET_REPO" --app actions < "$TMP_B64"
printf '%s' "$STORE_PASSWORD" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$TARGET_REPO" --app actions
printf '%s' "$KEY_ALIAS"      | gh secret set ANDROID_KEY_ALIAS         --repo "$TARGET_REPO" --app actions
printf '%s' "$KEY_PASSWORD"   | gh secret set ANDROID_KEY_PASSWORD      --repo "$TARGET_REPO" --app actions

echo "[*] Verifying secret names exist on GitHub..."
SECRET_LIST="$(gh secret list --repo "$TARGET_REPO" --app actions --json name --jq '.[].name')"
MISSING=0
for name in ANDROID_KEYSTORE_BASE64 ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD; do
  if printf '%s\n' "$SECRET_LIST" | grep -Fxq "$name"; then
    echo "  [CONFIRMED] ${name}"
  else
    echo "  [MISSING]   ${name}" >&2
    MISSING=1
  fi
done

if [ "$MISSING" -ne 0 ]; then
  echo "ERROR: One or more GitHub secrets could not be verified on '${TARGET_REPO}'." >&2
  exit 1
fi

echo ""
echo "SUCCESS: Permanent keystore is backed up and all 4 GitHub Actions secrets are verified on '${TARGET_REPO}'."
echo "Next step: Push to 'main' — GitHub Actions will automatically build, sign, validate, and publish your release APK."
