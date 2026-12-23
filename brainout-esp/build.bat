@echo off
rem Build brainout-esp.jar. Requires JDK 9+ (not just JRE!) in PATH.
setlocal
cd /d "%~dp0"
if not exist out mkdir out
echo Compiling...
javac --add-modules jdk.attach -encoding UTF-8 -d out src\brainout\esp\*.java
if errorlevel 1 goto :fail
echo Packaging...
(
echo Premain-Class: brainout.esp.Agent
echo Agent-Class: brainout.esp.Agent
echo Main-Class: brainout.esp.QuickRun
echo Can-Redefine-Classes: true
echo Can-Retransform-Classes: true
) > out\manifest.txt
jar cfm brainout-esp.jar out\manifest.txt -C out .
echo Done: brainout-esp.jar
echo.
echo You can now run Run.vbs (or Run.bat).
pause
goto :eof
:fail
echo.
echo BUILD FAILED.
echo Make sure JDK 9+ is installed and java/javac are on PATH.
echo.
pause
