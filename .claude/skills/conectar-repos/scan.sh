#!/usr/bin/env bash
# Lists the Git clones of the given folders in ~/.config/casebase/repos.tsv: repository, folder, host.
# Reads only the remotes, never the network. A new scan replaces the lines of the same folder.
set -euo pipefail
[ $# -gt 0 ] || { echo "usage: scan.sh <folder>..." >&2; exit 2; }
file=${CASEBASE_REPOS:-$HOME/.config/casebase/repos.tsv}
tab=$(printf '\t')
mkdir -p "$(dirname "$file")"
touch "$file"
lines=$(mktemp)
trap 'rm -f "$lines" "$lines.new"' EXIT
cp "$file" "$lines"

# On Windows, Claude Code opens C:/x and not /c/x.
absolute() { if command -v cygpath > /dev/null; then cygpath -m "$1"; else printf '%s\n' "$1"; fi; }

for folder in "$@"; do
  [ -d "$folder" ] || { echo "folder not found: $folder" >&2; exit 1; }
  root=$(cd "$folder" && pwd -P)
  ROOT=$(absolute "$root") awk -F '\t' '$2 != ENVIRON["ROOT"] && index($2, ENVIRON["ROOT"] "/") != 1' "$lines" > "$lines.new"
  # A .git that is a file belongs to a worktree or a submodule: only the main clone matters.
  while IFS= read -r -d '' git; do
    clone=${git%/.git}
    { git -C "$clone" config --get-regexp '^remote\..*\.url$' || true; } | while read -r _ url; do
      url=${url%/}
      url=${url%.git}
      case $url in
        file://*) continue ;;
        *://*) rest=${url#*://}; host=${rest%%/*}; name=${rest#*/} ;;
        *:*) host=${url%%:*}; name=${url#*:}; name=${name#/} ;;
        *) continue ;;
      esac
      host=${host##*@}   # an address may carry a user and a token
      case $name in */*) printf '%s\t%s\t%s\n' "$name" "$(absolute "$clone")" "${host%%:*}" ;; esac
    done
  done < <(find "$root" -maxdepth 6 \( -name node_modules -o -name target -o -name vendor \) -prune -o -type d -name .git -prune -print0 2> /dev/null) >> "$lines.new"
  mv "$lines.new" "$lines"
done

sort -u "$lines" > "$lines.new"
cat "$lines.new" > "$file"
echo "$file: $(cut -f2 "$file" | sort -u | grep -c . || true) clones"
cut -f1 "$file" | sort -f | uniq -di | sed "s/^/more than one clone:$tab/"
