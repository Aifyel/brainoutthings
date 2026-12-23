@echo off
rem Manual attach by PID (for debugging only).
setlocal
cd /d "%~dp0"
if "%1"=="" (
  echo Running JVMs (find the BrainOut client):
  java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector
  echo.
  echo Usage: inject.bat ^<PID^> [config.properties]
  pause
  goto :eof
)
java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector %1 %2
