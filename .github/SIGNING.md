# ERD CONTROL — Permanent Android Release Signing Guide

Official GitHub Releases only publish **signed, verified** `ERD-CONTROL-vX.Y.Z.apk` builds. Unsigned APKs are rejected by Android with *"App not installed as package appears to be invalid."* and are blocked by the release workflows.

## One-Time Automated Setup (Never Repeat Per Build)

Run **once** on your own computer. Both scripts generate a permanent RSA-2048 keystore (10,000-day / ~27.4-year validity) with a cryptographically random password and unique alias, store it **outside** the repository, create a backup copy, and automatically configure all 4 GitHub Actions secrets when `gh` CLI is authenticated. Re-running either script **reuses** the existing keystore and never overwrites it.

### Windows 10 / 11 (PowerShell)
```powershell
gh auth login
powershell -ExecutionPolicy Bypass -File .github\scripts\setup_signing.ps1
```

### Linux / macOS / WSL / Git Bash
```bash
gh auth login
bash .github/scripts/setup_signing.sh
```
*(Compatibility wrapper: `bash .github/scripts/generate_release_keystore.sh` calls `setup_signing.sh`.)*

If `gh` is not installed or not authenticated, the script still creates/backs up the keystore safely and writes `SIGNING_SETUP_PACKAGE.txt` inside your protected local folder (`~/.android-keystores/erd-control/` on Linux/macOS, `%USERPROFILE%\.android-keystores\erd-control\` on Windows). It never commits secrets or pretends they were uploaded.

## Required GitHub Actions Repository Secrets

Add as **Repository secrets** (not ordinary Variables) under **GitHub → Settings → Secrets and variables → Actions**:

| Secret Name | Purpose |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Single-line Base64 of `erd-control-release.jks`. |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password (`STORE_PASSWORD` / `storePassword`). |
| `ANDROID_KEY_ALIAS` | Unique key alias generated once by the setup script. |
| `ANDROID_KEY_PASSWORD` | Key password (`KEY_PASSWORD` / `keyPassword`). |

## Automatic CI/CD Flow

Once the 4 secrets are set and **Settings → Actions → General → Workflow permissions** is set to **Read and write permissions**:

1. Push to `main`.
2. `.github/workflows/auto-release.yml` validates secrets, allocates the next unique tag (`v1.0.N`), runs tests, decodes the permanent keystore into `${RUNNER_TEMP}` (deleted unconditionally with `if: always()`), and builds `./gradlew clean assembleRelease`.
3. `.github/scripts/verify_apk.sh` enforces archive integrity (`unzip -tq`), `AndroidManifest.xml`, `apksigner verify --verbose --print-certs`, `zipalign -c -v 4` (+ 16 KB check), `aapt dump badging` (`com.erdcontrol.bluetooth`, `ERD CONTROL`, `minSdkVersion`, `launchable-activity`, launcher icon, non-split standalone APK).
4. GitHub CLI creates the published Release and uploads `ERD-CONTROL-vX.Y.Z.apk` + SHA-256 checksum, then updates `README.md` (`[skip ci]`).

## Recovery Procedure

- **Missing secret in CI:** Re-run `setup_signing.ps1` / `setup_signing.sh` on the machine that holds your permanent keystore. It reuses the existing key and re-syncs all 4 secrets without changing your signing certificate.
- **Lost local folder:** Restore from your encrypted backup of `~/.android-keystores/erd-control/` (or `%USERPROFILE%\.android-keystores\erd-control\`). Always keep an off-machine encrypted copy so future app updates remain compatible with existing installations.
- **Never** generate a new key for a release of an already-installed app — Android blocks updates signed with a different certificate.
