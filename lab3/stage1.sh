#!/usr/bin/env bash
../gradlew -q -p .. :lab3:student-java:compileJava
cd student-java
mkdir -p ../results/stage1
echo 12 > ../results/stage1/P.txt

run() {
  name=$(IFS=-; echo "${*:2}")
  echo $name
  java -Xmx4g -cp build/classes/java/main lab3.stage1.Main "$@" > ../results/stage1/$name.txt 2> ../results/stage1/$name.counts.txt
}

run 1,2,6,11 naive
run 1,2,6,11 static 1
run 1,2,6,11 static 2
run 1,2,6,11 static 4
run 1,2,6,11 static 8
run 1,2,6,11 static 12
run 1,2,6,11 static 24
run 1,2,6,11 forkjoin 1 1
run 1,2,6,11 forkjoin 2 1
run 1,2,6,11 forkjoin 4 1
run 1,2,6,11 forkjoin 8 1
run 1,2,6,11 forkjoin 12 1
run 1,2,6,11 forkjoin 24 1

run 6 forkjoin 12 2
run 6 forkjoin 12 4
run 6 forkjoin 12 8
run 6 forkjoin 12 16
run 6 forkjoin 12 32
run 6 forkjoin 12 64
