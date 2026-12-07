#!/usr/bin/env bash
# Compiles the kit and your code into out/. Java 21.
set -euo pipefail
cd "$(dirname "$0")"
../../gradlew -q -p ../.. :lab3:student-java:compileJava
echo "built into $(pwd)/build/classes/java/main"
