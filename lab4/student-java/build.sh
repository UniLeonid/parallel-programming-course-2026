#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
../../gradlew -q -p ../.. :lab4:student-java:compileJava
