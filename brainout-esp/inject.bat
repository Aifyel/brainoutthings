@echo off
rem Внедрение чита в уже запущенный клиент BrainOut (без правки Play.cmd).
rem Нужен JDK 9+ (в PATH javac/java). Подставь свой PID из tasklist / Диспетчера задач.
setlocal
cd /d "%~dp0"
if "%1"=="" (
  echo Список запущенных JVM:
  java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector
  echo.
  echo Использование: inject.bat ^<PID^> [путь_к_config.properties]
  goto :eof
)
java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.Injector %1 %2
