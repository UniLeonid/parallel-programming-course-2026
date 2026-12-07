@echo off
call ..\gradlew.bat -q -p .. :lab3:student-java:compileJava
cd student-java
mkdir ..\results\stage2
call :run blocking-200 StudentAggregator --opt "pool=200"
call :run blocking-400 StudentAggregator --opt "pool=400"
call :run virtual VirtualStudentAggregator

mkdir out\limits-x2
copy /y ..\data\schedule.bin out\limits-x2 > nul
copy /y ..\data\searches.txt out\limits-x2 > nul
copy /y ..\data\airlines-x2.conf out\limits-x2\airlines.conf > nul
start "mock-x2" java -Xmx3g -cp mock\out lab3mock.Mock --airlines out\limits-x2\airlines.conf --port 7701
ping -n 6 127.0.0.1 > nul
call :run virtual-limits-x2 VirtualStudentAggregator --data out\limits-x2 --port 7701 --sweep "200,300,400"
taskkill /fi "windowtitle eq mock-x2" > nul
exit /b

:run
echo %1
java -Xmx2g -cp build\classes\java\main lab3.Harness --data ..\data --impl lab3.%2 --sweep 25,50,75,100,150,200,300 %3 %4 %5 %6 %7 %8 > ..\results\stage2\%1.txt
exit /b
