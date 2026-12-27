#!/usr/bin/env sh
# Dependency-free smoke checks; requires JDK 17+; never connects to a database.
set -eu
cd "$(dirname "$0")/.."
output=$(mktemp -d)
trap 'rm -rf "$output"' EXIT HUP INT TERM
compile() {
  if command -v javac >/dev/null 2>&1; then
    javac --release 17 "$@"
  else
    echo "Using compiler module (source/target 17; not a full JDK 17 API compatibility check)" >&2
    java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 "$@"
  fi
}
compile -d "$output" \
  src/main/java/com/fashionstore/config/AppConfig.java \
  src/main/java/com/fashionstore/exception/DataAccessException.java \
  src/main/java/com/fashionstore/util/ConnectionPool.java \
  src/main/java/com/fashionstore/util/TransactionManager.java \
  src/main/java/com/fashionstore/util/PasswordUtil.java \
  src/test/java/com/fashionstore/smoke/Task2Smoke.java
java -cp "$output" com.fashionstore.smoke.Task2Smoke
