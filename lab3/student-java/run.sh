#!/usr/bin/env bash
# Stage 2 harness. The mock must be running (./run-mock.sh). Build first (./build.sh).
#   ./run.sh --impl lab3.StudentAggregator --rate 25 --opt pool=200
#   ./run.sh --impl lab3.VirtualStudentAggregator --sweep 25,50,100 --seconds 10
# Extra classpath (e.g. your own build dir): CP=path ./run.sh ...
set -euo pipefail
cd "$(dirname "$0")"
exec java -Xmx2g -cp build/classes/java/main lab3.Harness --data ../data "$@"
