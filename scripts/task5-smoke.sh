#!/usr/bin/env sh
# Dependency-free coupon unit smoke. Full checkout uses Maven and real isolated PostgreSQL IT.
set -eu
cd "$(dirname "$0")/.."
output=$(mktemp -d)
trap 'rm -rf "$output"' EXIT HUP INT TERM
compile() {
  if command -v javac >/dev/null 2>&1;then javac --release 17 "$@"
  else
    echo "Using compiler module (source/target 17; not full JDK 17 API compatibility validation)" >&2
    java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 "$@"
  fi
}
compile -sourcepath src/main/java -d "$output" src/test/java/com/fashionstore/smoke/Task5Smoke.java
java -cp "$output" com.fashionstore.smoke.Task5Smoke
