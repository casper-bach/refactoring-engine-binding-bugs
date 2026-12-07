#!/usr/bin/env bash
# Compiles and runs the before/after version of each example and prints both outputs.
# Each program is the code from the bug report plus, where needed, a minimal main()
# and print statements so that the change in behaviour is visible. Requires JDK 11+.
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
for ex in */; do
  ex=${ex%/}
  printf '%-36s' "$ex"
  for v in before after; do
    src=$(ls "$ex/$v"/*.java)
    main=$(grep -l 'static void main' $src | head -1 | xargs basename | sed 's/\.java$//')
    out="$tmp/$ex/$v"; mkdir -p "$out"
    javac -d "$out" $src 2>&1 | { grep -v "^Picked up" || true; }
    res=$(java -Xss512k -cp "$out" "$main" 2>&1 | grep -v "^Picked up" | tr '\n' ' ')
    printf '%s: %-22s' "$v" "$res"
  done
  echo
done
