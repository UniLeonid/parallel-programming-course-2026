#!/usr/bin/env bash
set -e
../gradlew -q -p .. :lab4:student-java:compileJava
mkdir -p results
python3 harness.py --cmd java -cp student-java/build/classes/java/main Main > results/check.txt
python3 bench.py
python3 plot.py
