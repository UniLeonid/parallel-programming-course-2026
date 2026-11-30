@echo off
call ..\gradlew.bat -q -p .. :lab3:student-java:compileJava
cd student-java
mkdir ..\results\stage1
> ..\results\stage1\P.txt echo 12

call :run "1,2,6,11" naive
call :run "1,2,6,11" static 1
call :run "1,2,6,11" static 2
call :run "1,2,6,11" static 4
call :run "1,2,6,11" static 8
call :run "1,2,6,11" static 12
call :run "1,2,6,11" static 24
call :run "1,2,6,11" forkjoin 1 1
call :run "1,2,6,11" forkjoin 2 1
call :run "1,2,6,11" forkjoin 4 1
call :run "1,2,6,11" forkjoin 8 1
call :run "1,2,6,11" forkjoin 12 1
call :run "1,2,6,11" forkjoin 24 1

call :run 6 forkjoin 12 2
call :run 6 forkjoin 12 4
call :run 6 forkjoin 12 8
call :run 6 forkjoin 12 16
call :run 6 forkjoin 12 32
call :run 6 forkjoin 12 64
exit /b

:run
set name=%2
if not "%3"=="" set name=%2-%3
if not "%4"=="" set name=%2-%3-%4
echo %name%
java -Xmx4g -cp build\classes\java\main lab3.stage1.Main %1 %2 %3 %4 > ..\results\stage1\%name%.txt 2> ..\results\stage1\%name%.counts.txt
exit /b
