#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
output=$(mktemp -d)
trap 'rm -rf "$output"' EXIT HUP INT TERM
compile(){
  if command -v javac >/dev/null 2>&1;then javac --release 17 "$@"
  else
    echo "Using compiler module (source/target 17; not full JDK 17 API compatibility validation)" >&2
    java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 "$@"
  fi
}
compile -sourcepath src/main/java -d "$output" \
 src/main/java/com/fashionstore/service/AuthService.java \
 src/main/java/com/fashionstore/service/StaffService.java \
 src/main/java/com/fashionstore/service/CustomerService.java \
 src/main/java/com/fashionstore/service/AddressService.java \
 src/main/java/com/fashionstore/service/SessionSecurity.java \
 src/test/java/com/fashionstore/smoke/Task4Smoke.java
java -cp "$output" com.fashionstore.smoke.Task4Smoke
