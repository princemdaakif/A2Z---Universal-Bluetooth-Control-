#!/usr/bin/env bash
# Compatibility entrypoint delegating to the fully automated setup_signing.sh script.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec bash "${SCRIPT_DIR}/setup_signing.sh" "$@"
