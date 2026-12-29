#!/usr/bin/env bash
# Run the error-code checks locally before every push (install: ln -s ../../01-case-management-error-codes/scripts/pre-push.sh .git/hooks/pre-push)
set -euo pipefail
cd "$(dirname "$0")/.."
mvn -q test
