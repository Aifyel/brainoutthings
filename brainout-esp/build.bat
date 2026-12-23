@echo off
rem Build brainout-esp.jar. Requires JDK 9+.
rem Finds JDK via JAVA_HOME, then PATH, then standard install dirs.
setlocal

set "JAVAC="
set "JAR="

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC=%JAVA_HOME%\bin\javac.exe"
        set "JAR=%JAVA_HOME%\bin\jar.exe"
        goto :found
    )
)

where javac >nul 2>&1 && (
    set "JAVAC=javac"
    set "JAR=jar"
    goto :found
)

for /d %%D in (
    "C:\Program Files\Java\*"
    "C:\Program Files\Eclipse Adoptium\*"
    "C:\Program Files\Amazon Corretto\*"
    "C:\Program Files\Microsoft OpenJDK\*"
    "C:\Program Files\Azul\*"
    "C:\Program Files\BellSoft\*"
    "C:\Program Files\JabRef\*"
    "C:\ProgramData\Oracle\Java\javapath\*"
) do (
    if exist "%%D\bin\javac.exe" (
        set "JAVAC=%%D\bin\javac.exe"
        set "JAR=%%D\bin\jar.exe"
        goto :found
    )
)

echo ERROR: JDK not found.
echo Set JAVA_HOME to the JDK folder (e.g. %%JAVA_HOME%%) or add its bin to PATH.
echo.
pause
exit /b 1

:found
echo Using: %JAVAC%

cd /d "%~dp0"
if not exist out mkdir out
echo Compiling...
"%JAVAC%" --add-modules jdk.attach -encoding UTF-8 -d out src\brainout\esp\*.java
if errorlevel 1 goto :fail

echo Packaging...
(
echo Premain-Class: brainout.esp.Agent
echo Agent-Class: brainout.esp.Agent
echo Main-Class: brainout.esp.QuickRun
echo Can-Redefine-Classes: true
echo Can-Retransform-Classes: true
) > out\manifest.txt
"%JAR%" cfm brainout-esp.jar out\manifest.txt -C out .
echo Done: brainout-esp.jar
echo.
echo You can now run Run.vbs (or Run.bat).
pause
goto :eof
:fail
echo.
echo BUILD FAILED.
echo JDK command output is above.
echo.
pause
