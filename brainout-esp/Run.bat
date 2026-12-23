@echo off
rem Запуск без ручного указания PID (с консолью — для отладки)
cd /d "%~dp0"
if not exist brainout-esp.jar (
    echo brainout-esp.jar не найден. Сначала запусти build.bat
    echo.
    pause
    exit /b 1
)
java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.QuickRun config.properties
