#!/usr/bin/env bash
# Checks the scan of the conectar-repos skill with clones made up in a temporary folder.
set -euo pipefail
scan=$(cd "$(dirname "$0")/.." && pwd)/.claude/skills/conectar-repos/scan.sh
tmp=$(cd "$(mktemp -d)" && pwd -P)
trap 'rm -rf "$tmp"' EXIT
export CASEBASE_REPOS="$tmp/config/repos.tsv"
clone() { git init -q "$1"; git -C "$1" remote add "${3:-origin}" "$2"; }
has() { grep -qxF "$(printf '%s\t%s\t%s' "$1" "$2" "$3")" "$CASEBASE_REPOS" || { echo "missing: $*"; cat "$CASEBASE_REPOS"; exit 1; }; }
count() { [ "$(grep -c . "$CASEBASE_REPOS")" = "$1" ] || { echo "expected $1 lines"; cat "$CASEBASE_REPOS"; exit 1; }; }

clone "$tmp/a/shop" https://user:s3cr3t@github.com/acme/shop.git
clone "$tmp/a/with space" git@github.com:acme/billing.git
clone "$tmp/a/deep/group/api" ssh://git@gitlab.example:2222/team/backend/api.git
clone "$tmp/a/fork" https://github.com/ana/tool
git -C "$tmp/a/fork" remote add upstream https://github.com/acme/tool/
clone "$tmp/a/shop/node_modules/lib" https://github.com/acme/lib.git
git init -q "$tmp/a/no-remote"
clone "$tmp/a/local" /srv/git/thing.git
clone "$tmp/ab" https://github.com/acme/other.git

bash "$scan" "$tmp/a" "$tmp/ab" > /dev/null
has acme/shop "$tmp/a/shop" github.com
has acme/billing "$tmp/a/with space" github.com
has team/backend/api "$tmp/a/deep/group/api" gitlab.example
has ana/tool "$tmp/a/fork" github.com
has acme/tool "$tmp/a/fork" github.com
has acme/other "$tmp/ab" github.com
count 6
! grep -q s3cr3t "$CASEBASE_REPOS" || { echo "a token was saved"; exit 1; }

rm -rf "$tmp/a/shop"
bash "$scan" "$tmp/a" > /dev/null
has acme/other "$tmp/ab" github.com
count 5

clone "$tmp/ab2" https://github.com/Acme/Other.git
bash "$scan" "$tmp/ab2" | grep -qi "more than one clone.*acme/other"
if bash "$scan" "$tmp/missing" 2> /dev/null; then echo "accepted a missing folder"; exit 1; fi
count 6
echo "ok"
