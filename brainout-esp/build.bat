@echo off
rem Сборка brainout-esp.jar. Нужен JDK 9+ (не JRE!), в PATH должен быть javac.
setlocal
cd /d "%~dp0"
if not exist out mkdir out
echo Compiling...
javac --add-modules jdk.attach -d out src\brainout\esp\*.java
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
copy /Y config.properties brainout-esp.jar.config.properties >nul
echo Done: brainout-esp.jar
goto :eof
:fail
echo Build failed.
exit /b 1
