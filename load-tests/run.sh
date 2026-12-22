#!/bin/bash
# Runs a script with k6 in a container: load-tests/run.sh search [-e MODE=VECTOR] [-e VUS=10]
set -euo pipefail
script=$1; shift
cd "$(dirname "$0")/.."
docker run --rm --network host -v "$PWD:/repo:ro" -w /repo/load-tests -e CASEBASE_API_KEY grafana/k6:2.4.0 run --quiet "$@" "$script.js"
