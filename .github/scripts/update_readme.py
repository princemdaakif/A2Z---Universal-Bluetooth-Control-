#!/usr/bin/env python3
"""
Automatically updates delimited auto-managed blocks in README.md using real
GitHub Actions environment metadata (GITHUB_REPOSITORY) and Gradle version info.
Manually written sections outside the marker comments are never overwritten.
"""

from __future__ import annotations

import argparse
import datetime
import os
import re
import sys
from pathlib import Path


def read_gradle_versions(gradle_props_path: Path) -> tuple[str, str]:
    version_code = "1"
    version_name = "1.0.0"
    if not gradle_props_path.exists():
        return version_code, version_name
    for raw_line in gradle_props_path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if line.startswith("appVersionCode="):
            version_code = line.split("=", 1)[1].strip() or version_code
        elif line.startswith("appVersionName="):
            version_name = line.split("=", 1)[1].strip() or version_name
    return version_code, version_name


def replace_block(content: str, marker: str, body: str) -> str:
    start = f"<!-- {marker}:START -->"
    end = f"<!-- {marker}:END -->"
    pattern = re.compile(rf"{re.escape(start)}.*?{re.escape(end)}", re.DOTALL)
    replacement = f"{start}\n{body.rstrip()}\n{end}"
    if pattern.search(content):
        return pattern.sub(replacement, content, count=1)
    return content


def build_badges_block(repo: str, version_name: str, release_tag: str | None) -> str:
    if not repo:
        return (
            "![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024--37)-00F0FF?style=for-the-badge&logo=android&logoColor=white)\n"
            f"![Version](https://img.shields.io/badge/Version-v{version_name}-B026FF?style=for-the-badge)\n"
            "![License](https://img.shields.io/badge/License-MIT-00FF9C?style=for-the-badge)\n"
            "\n"
            "> Live GitHub Actions, Latest Release, and APK download badges are populated automatically on the first push to `main` using the actual repository slug."
        )

    encoded_repo = repo
    tag_label = release_tag or f"v{version_name}"
    return "\n".join(
        [
            f"[![Android CI Build](https://github.com/{encoded_repo}/actions/workflows/android-build.yml/badge.svg)](https://github.com/{encoded_repo}/actions/workflows/android-build.yml)",
            f"[![Auto Release](https://github.com/{encoded_repo}/actions/workflows/auto-release.yml/badge.svg)](https://github.com/{encoded_repo}/actions/workflows/auto-release.yml)",
            f"[![Latest Release](https://img.shields.io/github/v/release/{encoded_repo}?color=00F0FF&style=for-the-badge&label=Latest%20Release)](https://github.com/{encoded_repo}/releases/latest)",
            f"[![Latest APK Version](https://img.shields.io/badge/APK-{tag_label}-B026FF?style=for-the-badge&logo=android&logoColor=white)](https://github.com/{encoded_repo}/releases/latest)",
            f"[![License](https://img.shields.io/github/license/{encoded_repo}?color=00FF9C&style=for-the-badge)](https://github.com/{encoded_repo}/blob/main/LICENSE)",
            "![Platform](https://img.shields.io/badge/Android-API%2024--37-00F0FF?style=for-the-badge&logo=android&logoColor=white)",
        ]
    )


def build_download_block(
    repo: str, version_name: str, release_tag: str | None, apk_name: str | None, signed: bool | None
) -> str:
    if not repo:
        return (
            "- **Latest Release Download:** [Download latest ERD CONTROL release](../../releases/latest) *(scroll to **Assets** for `ERD-CONTROL-vX.Y.Z.apk` or `ERD-CONTROL-vX.Y.Z-unsigned.apk`)*\n"
            "- **CI Build Artifacts:** [Open Android CI Build workflow](../../actions/workflows/android-build.yml)\n"
            "\n"
            "1. Every push to `main` runs `.github/workflows/auto-release.yml`, allocates a unique tag (e.g., `v1.0.1`, `v1.0.2`), creates a published GitHub Release, and uploads the APK directly under **Assets**.\n"
            "2. Manual semantic version tags (e.g., `v1.0.0`) and published releases remain supported by `.github/workflows/android-release.yml`.\n"
            "3. Configure all four signing secrets in **Settings → Secrets and variables → Actions** to publish **signed** release APKs; otherwise an explicitly labeled `-unsigned.apk` is attached.\n"
            "\n"
            "_GitHub Actions automatically upgrades these links to full `https://github.com/<owner>/<repo>/releases/...` URLs on every automatic release._"
        )

    releases_url = f"https://github.com/{repo}/releases/latest"
    actions_url = f"https://github.com/{repo}/actions/workflows/android-build.yml"
    latest_version_label = release_tag or f"v{version_name}"
    lines = [
        f"- **Latest Version:** `{latest_version_label}`",
        f"- **Latest Release Link:** [{releases_url}]({releases_url})",
        f"- **Latest CI Build Artifacts:** [{actions_url}]({actions_url})",
    ]
    if release_tag and apk_name:
        asset_url = f"https://github.com/{repo}/releases/download/{release_tag}/{apk_name}"
        sign_badge = "Signed Release" if signed else "Unsigned Release (signing secrets not configured)"
        lines.append(f"- **Direct APK Download ({release_tag} — {sign_badge}):** [{apk_name}]({asset_url})")
    return "\n".join(lines)


def build_info_block(repo: str, version_name: str, version_code: str, date_str: str) -> str:
    if not repo:
        return (
            f"| Metric | Value |\n"
            f"| :--- | :--- |\n"
            f"| Base `versionName` | `{version_name}` |\n"
            f"| Base `versionCode` | `{version_code}` |\n"
            f"| Last Updated | `{date_str}` |\n"
            f"| CI Workflow | `.github/workflows/android-build.yml` |\n"
            f"| Release Workflow | `.github/workflows/android-release.yml` |"
        )
    actions_url = f"https://github.com/{repo}/actions"
    return (
        f"| Metric | Value |\n"
        f"| :--- | :--- |\n"
        f"| Repository | [`{repo}`](https://github.com/{repo}) |\n"
        f"| Base `versionName` | `{version_name}` |\n"
        f"| Base `versionCode` | `{version_code}` |\n"
        f"| Last CI Metadata Sync | `{date_str}` |\n"
        f"| Actions Dashboard | [{actions_url}]({actions_url}) |"
    )


def update_release_history(
    content: str,
    repo: str,
    release_tag: str | None,
    apk_name: str | None,
    signed: bool | None,
    date_str: str,
) -> str:
    if not release_tag or not apk_name:
        return content

    start = "<!-- ERD_RELEASE_HISTORY:START -->"
    end = "<!-- ERD_RELEASE_HISTORY:END -->"
    pattern = re.compile(rf"{re.escape(start)}(.*?){re.escape(end)}", re.DOTALL)
    match = pattern.search(content)
    if not match:
        return content

    existing_body = match.group(1).strip()
    existing_rows = [
        line.strip()
        for line in existing_body.splitlines()
        if line.strip().startswith("|")
        and not line.strip().startswith("| Version")
        and not line.strip().startswith("| :---")
        and "_No published GitHub Releases yet_" not in line
    ]

    # Deduplicate same tag row
    existing_rows = [r for r in existing_rows if f"`{release_tag}`" not in r]

    sign_text = "Signed" if signed else "Unsigned"
    if repo:
        dl = f"[{apk_name}](https://github.com/{repo}/releases/download/{release_tag}/{apk_name})"
    else:
        dl = f"`{apk_name}`"
    new_row = f"| `{release_tag}` | {date_str} | {sign_text} | {dl} |"
    rows = [new_row] + existing_rows

    table = "\n".join(
        [
            "| Version | Date (UTC) | Signing | APK Asset |",
            "| :--- | :--- | :--- | :--- |",
            *rows,
        ]
    )
    return pattern.sub(f"{start}\n{table}\n{end}", content, count=1)


def main() -> int:
    parser = argparse.ArgumentParser(description="Update auto-managed README.md sections")
    parser.add_argument("--readme", default="README.md")
    parser.add_argument("--gradle-props", default="gradle.properties")
    parser.add_argument("--release-tag", default=None)
    parser.add_argument("--apk-name", default=None)
    parser.add_argument("--signed", choices=["true", "false"], default=None)
    args = parser.parse_args()

    readme_path = Path(args.readme)
    if not readme_path.exists():
        print(f"ERROR: {readme_path} does not exist.", file=sys.stderr)
        return 1

    repo = os.environ.get("GITHUB_REPOSITORY", "").strip()
    version_code, version_name = read_gradle_versions(Path(args.gradle_props))
    today = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d")
    signed_bool = None if args.signed is None else (args.signed == "true")

    original = readme_path.read_text(encoding="utf-8")
    updated = original
    updated = replace_block(updated, "ERD_BADGES", build_badges_block(repo, version_name, args.release_tag))
    updated = replace_block(
        updated, "ERD_DOWNLOAD", build_download_block(repo, version_name, args.release_tag, args.apk_name, signed_bool)
    )
    updated = replace_block(updated, "ERD_BUILD_INFO", build_info_block(repo, version_name, version_code, today))
    updated = update_release_history(updated, repo, args.release_tag, args.apk_name, signed_bool, today)

    if updated != original:
        readme_path.write_text(updated, encoding="utf-8")
        print("README.md updated with real repository metadata.")
    else:
        print("README.md already up to date.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
