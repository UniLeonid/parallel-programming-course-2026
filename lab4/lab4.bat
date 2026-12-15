@echo off
set PYTHONIOENCODING=utf-8
call ..\gradlew.bat -q -p .. :lab4:student-java:compileJava || exit /b 1
if not exist results mkdir results
python harness.py --cmd java -cp student-java\build\classes\java\main Main > results\check.txt || exit /b 1
python bench.py || exit /b 1
python plot.py
