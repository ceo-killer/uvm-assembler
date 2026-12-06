#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
sh build.sh
mkdir -p build/test-classes
javac --release 17 -encoding UTF-8 -Xlint:all -Werror \
    -cp build/classes -d build/test-classes tests/uvm/*.java
separator=:
case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*) separator=';' ;;
esac
for source in tests/uvm/*Test.java; do
    name=${source##*/}
    java -cp "build/classes${separator}build/test-classes" "uvm.${name%.java}"
done
