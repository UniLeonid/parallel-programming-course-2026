#!/usr/bin/env bash
../gradlew -q -p .. :lab3:student-java:compileJava
cd student-java
mkdir -p ../results/stage2

run() {
  echo $1
  java -Xmx2g -cp build/classes/java/main lab3.Harness --data ../data --impl lab3.$2 --sweep 25,50,75,100,150,200,300 "${@:3}" > ../results/stage2/$1.txt
}

run blocking-200 StudentAggregator --opt pool=200
run blocking-400 StudentAggregator --opt pool=400
run virtual VirtualStudentAggregator

mkdir -p out/limits-x2
cp ../data/schedule.bin ../data/searches.txt out/limits-x2
cp ../data/airlines-x2.conf out/limits-x2/airlines.conf
java -Xmx3g -cp mock/out lab3mock.Mock --airlines out/limits-x2/airlines.conf --port 7701 &
mock=$!
sleep 5
run virtual-limits-x2 VirtualStudentAggregator --data out/limits-x2 --port 7701 --sweep 200,300,400
kill $mock
