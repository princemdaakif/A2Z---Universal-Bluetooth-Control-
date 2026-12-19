<#
.SYNOPSIS
    Automated one-time Android release signing & GitHub Actions secret setup
    for ERD CONTROL on Windows 10/11 (PowerShell 5.1+ / PowerShell 7+).

.DESCRIPTION
    1. Detects and reuses an existing permanent keystore (NEVER overwrites it).
    2. Otherwise generates an RSA-2048 PKCS12 keystore valid for 10,000 days (~27.4 years)
       with a cryptographically secure random password and unique alias.
    3. Stores the keystore, protected metadata, and backup OUTSIDE this repository.
    4. Never prints passwords or base64 secrets to console output.
    5. If GitHub CLI (gh) is installed and authenticated, uploads all 4 GitHub Actions
       repository secrets via stdin and verifies their presence via `gh secret list`.
    6. Otherwise writes a protected local recovery/setup package outside the repo.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .github\scripts\setup_signing.ps1
    powershell -ExecutionPolicy Bypass -File .github\scripts\setup_signing.ps1 -Repo owner/erd-control
#>
[CmdletBinding()]
param(
    [string]$Repo = "",
    [string]$SigningDir = (Join-Path $HOME ".android-keystores\erd-control"),
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

# Ensure keytool is available
$keytoolCmd = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $keytoolCmd) {
    throw "Required tool 'keytool' not found. Install JDK 17 or JDK 21 and ensure its bin folder is in PATH."
}

function New-RandomSecret {
    param([int]$Length = 32)
    $chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    $bytes = New-Object byte[] $Length
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
    } finally {
        $rng.Dispose()
    }
    $sb = New-Object System.Text.StringBuilder
    foreach ($b in $bytes) {
        [void]$sb.Append($chars[$b % $chars.Length])
    }
    return $sb.ToString()
}

function New-RandomHex {
    $bytes = New-Object byte[] 4
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
    } finally {
        $rng.Dispose()
    }
    return ([System.BitConverter]::ToString($bytes) -replace "-", "").ToLowerInvariant()
}

function Protect-PathForCurrentUser {
    param([string]$TargetPath)
    try {
        $acl = Get-Acl -LiteralPath $TargetPath
        $acl.SetAccessRuleProtection($true, $false)
        $currentUser = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
        $rule = New-Object System.Security.AccessControl.FileSystemAccessRule(
            $currentUser, "FullControl", "Allow"
        )
        $acl.SetAccessRule($rule)
        Set-Acl -LiteralPath $TargetPath -AclObject $acl
    } catch {
        Write-Warning "Could not restrict NTFS ACL on ${TargetPath}: $($_.Exception.Message)"
    }
}

$backupDir    = Join-Path $SigningDir "backups"
$keystorePath = Join-Path $SigningDir "erd-control-release.jks"
$metaPath     = Join-Path $SigningDir "signing-metadata.json"
$setupPkgPath = Join-Path $SigningDir "SIGNING_SETUP_PACKAGE.txt"
$recoveryPath = Join-Path $SigningDir "RECOVERY.txt"

New-Item -ItemType Directory -Force -Path $SigningDir, $backupDir | Out-Null
Protect-PathForCurrentUser -TargetPath $SigningDir

# ------------------------------------------------------------------------------
# Step 1: Detect existing permanent keystore or create a new one ONCE
# ------------------------------------------------------------------------------
if (Test-Path -LiteralPath $keystorePath) {
    Write-Host "[OK] Existing permanent release keystore detected: $keystorePath"
    Write-Host "     Refusing to overwrite or regenerate signing key."
    if (-not (Test-Path -LiteralPath $metaPath)) {
        throw "Existing keystore found without metadata file '$metaPath'. Existing keystore was NOT modified."
    }
    $meta = Get-Content -LiteralPath $metaPath -Raw | ConvertFrom-Json
    $keyAlias      = [string]$meta.keyAlias
    $storePassword = [string]$meta.storePassword
    $keyPassword   = [string]$meta.keyPassword
    if ([string]::IsNullOrWhiteSpace($keyAlias) -or [string]::IsNullOrWhiteSpace($storePassword) -or [string]::IsNullOrWhiteSpace($keyPassword)) {
        throw "Incomplete metadata in '$metaPath'. Existing keystore was NOT modified."
    }
} else {
    Write-Host "[*] No permanent release keystore found. Generating a new one-time keystore..."
    $keyAlias      = "erd-control-$(New-RandomHex)"
    $storePassword = New-RandomSecret -Length 32
    $keyPassword   = $storePassword
    $createdUtc    = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")

    & keytool -genkeypair -noprompt `
        -keystore $keystorePath `
        -storetype PKCS12 `
        -alias $keyAlias `
        -keyalg RSA `
        -keysize 2048 `
        -validity 10000 `
        -storepass $storePassword `
        -keypass $keyPassword `
        -dname "CN=ERD CONTROL Release, O=ERD CONTROL, C=US" | Out-Null

    if ($LASTEXITCODE -ne 0) {
        throw "keytool failed to generate release keystore (exit code $LASTEXITCODE)."
    }

    $metaObj = [ordered]@{
        keyAlias      = $keyAlias
        storePassword = $storePassword
        keyPassword   = $keyPassword
        createdUtc    = $createdUtc
    }
    $metaObj | ConvertTo-Json | Set-Content -LiteralPath $metaPath -Encoding UTF8
    Protect-PathForCurrentUser -TargetPath $keystorePath
    Protect-PathForCurrentUser -TargetPath $metaPath
    Write-Host "[OK] Generated permanent RSA-2048 keystore (10,000 days validity, alias: $keyAlias)."
}

# Verify keystore opens cleanly
& keytool -list -keystore $keystorePath -storepass $storePassword -alias $keyAlias *> $null
if ($LASTEXITCODE -ne 0) {
    throw "Failed to verify keystore '$keystorePath' with configured alias/password."
}

$certDetails = (& keytool -list -v -keystore $keystorePath -storepass $storePassword -alias $keyAlias 2>$null)
$certSha256 = (($certDetails | Select-String -Pattern "^\s*SHA256:\s*(.+)$") | Select-Object -First 1)
$sha256Text = if ($certSha256) { $certSha256.Matches[0].Groups[1].Value.Trim() } else { "unavailable" }
$validityLine = (($certDetails | Select-String -Pattern "Valid from:") | Select-Object -First 1)
$validityText = if ($validityLine) { $validityLine.Line.Trim() } else { "" }

# ------------------------------------------------------------------------------
# Step 2: Automatic backup & recovery documentation (outside repo)
# ------------------------------------------------------------------------------
$stamp = (Get-Date).ToUniversalTime().ToString("yyyyMMdd-HHmmss")
$primaryBackup = Join-Path $backupDir "erd-control-release-primary.jks"
$stampedBackup = Join-Path $backupDir "erd-control-release-$stamp.jks"
if (-not (Test-Path -LiteralPath $primaryBackup)) {
    Copy-Item -LiteralPath $keystorePath -Destination $primaryBackup -Force
    Protect-PathForCurrentUser -TargetPath $primaryBackup
}
Copy-Item -LiteralPath $keystorePath -Destination $stampedBackup -Force
Protect-PathForCurrentUser -TargetPath $stampedBackup

$recoveryContent = @"
ERD CONTROL - Permanent Android Signing Recovery Notes
======================================================
Keystore Location : $keystorePath
Backup Location   : $primaryBackup
Timestamped Copy  : $stampedBackup
Metadata File     : $metaPath (contains alias + passwords; keep private/encrypted)
Key Alias         : $keyAlias
Cert SHA-256      : $sha256Text
$validityText

CRITICAL RULES
1. NEVER commit any .jks, .keystore, or signing-metadata.json file to Git.
2. Back up '$SigningDir' to an encrypted drive or password manager vault.
3. Always use this SAME keystore for every future ERD CONTROL update.
4. Re-running setup_signing.ps1 reuses this keystore and NEVER overwrites it.
"@
Set-Content -LiteralPath $recoveryPath -Value $recoveryContent -Encoding UTF8
Protect-PathForCurrentUser -TargetPath $recoveryPath

Write-Host "[OK] Backup and recovery instructions saved under: $SigningDir"
Write-Host "     Certificate SHA-256: $sha256Text"

# Base64 encode keystore in memory (never printed to stdout)
$keystoreBase64 = [Convert]::ToBase64String([System.IO.File]::ReadAllBytes($keystorePath))

# ------------------------------------------------------------------------------
# Step 3: Upload secrets to GitHub Actions if authorized via gh CLI
# ------------------------------------------------------------------------------
function Write-SetupPackage {
    param([string]$Reason)
    $pkg = @"
ERD CONTROL - GitHub Signing Secret Setup Package
=================================================
Status: GitHub secrets were NOT uploaded automatically.
Reason: $Reason

Local Protected Files (NEVER commit to Git):
  Keystore : $keystorePath
  Metadata : $metaPath
  Backup   : $primaryBackup
  Recovery : $recoveryPath

Cert SHA-256: $sha256Text
Key Alias   : $keyAlias

OPTION A - Automatic Upload via GitHub CLI (Recommended)
  1. Install GitHub CLI: winget install GitHub.cli
  2. Authorize: gh auth login
  3. Re-run: powershell -ExecutionPolicy Bypass -File .github\scripts\setup_signing.ps1 -Repo <owner/repo>

OPTION B - Manual Secret Entry in GitHub Web UI
  Open: GitHub Repo -> Settings -> Secrets and variables -> Actions -> New repository secret
  Add these 4 repository SECRETS (NOT variables):
    1. ANDROID_KEYSTORE_BASE64    -> single-line base64 of $keystorePath
    2. ANDROID_KEYSTORE_PASSWORD  -> storePassword value from $metaPath
    3. ANDROID_KEY_ALIAS          -> $keyAlias
    4. ANDROID_KEY_PASSWORD       -> keyPassword value from $metaPath

  Copy base64 to Windows clipboard without printing it:
    [Convert]::ToBase64String([IO.File]::ReadAllBytes("$keystorePath")) | Set-Clipboard
"@
    Set-Content -LiteralPath $setupPkgPath -Value $pkg -Encoding UTF8
    Protect-PathForCurrentUser -TargetPath $setupPkgPath
}

function Resolve-GitHubRepo {
    if (-not [string]::IsNullOrWhiteSpace($Repo)) {
        return $Repo.Trim()
    }
    try {
        $url = (& git remote get-url origin 2>$null)
        if ($LASTEXITCODE -eq 0 -and $url) {
            $clean = ($url.Trim() -replace '\.git$', '')
            if ($clean -match 'github\.com[:/]([^/]+/[^/]+)$') {
                return $Matches[1]
            }
        }
    } catch { }
    return ""
}

if ($DryRun) {
    Write-SetupPackage -Reason "-DryRun specified; GitHub API upload skipped."
    Write-Host "[DRY_RUN] Local keystore verified and setup package written to: $setupPkgPath"
    exit 0
}

$ghCmd = Get-Command gh -ErrorAction SilentlyContinue
if (-not $ghCmd) {
    Write-SetupPackage -Reason "GitHub CLI (gh) is not installed on this machine."
    Write-Warning "GitHub CLI (gh) not found - secrets were NOT uploaded."
    Write-Host "Protected setup package written to: $setupPkgPath"
    exit 0
}

& gh auth status *> $null
if ($LASTEXITCODE -ne 0) {
    Write-SetupPackage -Reason "GitHub CLI (gh) is not authenticated."
    Write-Warning "GitHub CLI is not authenticated - secrets were NOT uploaded."
    Write-Host "Run 'gh auth login', then re-run this script."
    Write-Host "Protected setup package written to: $setupPkgPath"
    exit 0
}

$targetRepo = Resolve-GitHubRepo
if ([string]::IsNullOrWhiteSpace($targetRepo)) {
    Write-SetupPackage -Reason "Could not detect GitHub repository slug (owner/repo)."
    Write-Warning "Could not detect GitHub repository - secrets were NOT uploaded."
    Write-Host "Re-run with: -Repo <owner/repo>"
    Write-Host "Protected setup package written to: $setupPkgPath"
    exit 0
}

Write-Host "[*] Configuring 4 encrypted GitHub Actions secrets on '$targetRepo' (values hidden)..."
$keystoreBase64 | & gh secret set ANDROID_KEYSTORE_BASE64   --repo $targetRepo --app actions
if ($LASTEXITCODE -ne 0) { throw "Failed to set ANDROID_KEYSTORE_BASE64." }
$storePassword  | & gh secret set ANDROID_KEYSTORE_PASSWORD --repo $targetRepo --app actions
if ($LASTEXITCODE -ne 0) { throw "Failed to set ANDROID_KEYSTORE_PASSWORD." }
$keyAlias       | & gh secret set ANDROID_KEY_ALIAS         --repo $targetRepo --app actions
if ($LASTEXITCODE -ne 0) { throw "Failed to set ANDROID_KEY_ALIAS." }
$keyPassword    | & gh secret set ANDROID_KEY_PASSWORD      --repo $targetRepo --app actions
if ($LASTEXITCODE -ne 0) { throw "Failed to set ANDROID_KEY_PASSWORD." }

Write-Host "[*] Verifying secret names exist on GitHub..."
$secretNames = & gh secret list --repo $targetRepo --app actions --json name --jq '.[].name'
$required = @(
    "ANDROID_KEYSTORE_BASE64",
    "ANDROID_KEYSTORE_PASSWORD",
    "ANDROID_KEY_ALIAS",
    "ANDROID_KEY_PASSWORD"
)
$missing = @()
foreach ($name in $required) {
    if ($secretNames -contains $name) {
        Write-Host "  [CONFIRMED] $name"
    } else {
        Write-Host "  [MISSING]   $name" -ForegroundColor Red
        $missing += $name
    }
}
if ($missing.Count -gt 0) {
    throw "One or more GitHub secrets could not be verified on '$targetRepo': $($missing -join ', ')"
}

Write-Host ""
Write-Host "SUCCESS: Permanent keystore is backed up and all 4 GitHub Actions secrets are verified on '$targetRepo'."
Write-Host "Next step: Push to 'main' - GitHub Actions will automatically build, sign, validate, and publish your release APK."
