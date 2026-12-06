#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build/classes
javac --release 17 -encoding UTF-8 -Xlint:all -Werror \
    -d build/classes src/uvm/*.java
