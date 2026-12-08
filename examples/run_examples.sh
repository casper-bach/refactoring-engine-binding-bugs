#!/usr/bin/env bash
# Compiles and runs the before/after version of each example and prints both outputs.
# Where an example also has a correct/ version (what a correct refactoring would give),
# that is run too; it prints the same as before/.
# Each program is the code from the bug report plus, where needed, a minimal main()
# and print statements so that the change in behaviour is visible (see README.md).
# Requires JDK 11+.
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
for ex in */; do
  ex=${ex%/}
  printf '%-42s' "$ex"
  for v in before after correct; do
    [ -d "$ex/$v" ] || continue
    src=$(ls "$ex/$v"/*.java)
    out="$tmp/$ex/$v"; mkdir -p "$out"
    javac -nowarn -d "$out" $src 2>&1 | { grep -v -E "^(Picked up|Note:)" || true; }
    file=$(grep -l 'static void main' $src | head -1 || true)
    if [ -z "$file" ]; then
      res="(compiles; no main)"
    else
      main=$(basename "$file" .java)
      pkg=$(sed -n 's/^package \([A-Za-z0-9_.]*\);.*/\1/p' "$file" | head -1)
      [ -n "$pkg" ] && main="$pkg.$main"
      res=$(java -Djava.awt.headless=true -Xss512k -cp "$out" "$main" 2>&1 | grep -v "^Picked up" | tr '\n' ' ')
    fi
    printf '%s: %-26s' "$v" "$res"
  done
  echo
done
