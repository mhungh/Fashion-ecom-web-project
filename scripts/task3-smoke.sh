#!/usr/bin/env sh
# Dependency-free compile + smoke for catalog, cart and inventory Java core (no DB).
set -eu
cd "$(dirname "$0")/.."
output=$(mktemp -d)
trap 'rm -rf "$output"' EXIT HUP INT TERM
compile() {
  if command -v javac >/dev/null 2>&1; then
    javac --release 17 "$@"
  else
    echo "Using compiler module (source/target 17; not full JDK 17 API compatibility validation)" >&2
    java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 "$@"
  fi
}
compile -sourcepath src/main/java -d "$output" \
  src/main/java/com/fashionstore/service/CatalogService.java \
  src/main/java/com/fashionstore/service/CategoryService.java \
  src/main/java/com/fashionstore/service/ProductService.java \
  src/main/java/com/fashionstore/service/InventoryService.java \
  src/test/java/com/fashionstore/smoke/Task3Smoke.java
java -cp "$output" com.fashionstore.smoke.Task3Smoke
