@echo off
rem One-click launcher (console version) -- find BrainOut and inject the agent.
cd /d "%~dp0"
if not exist brainout-esp.jar (
    echo brainout-esp.jar not found - building first...
    call build.bat
    if not exist brainout-esp.jar (
        echo.
        echo Build failed. See the output above.
        pause
        exit /b 1
    )
)
java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.QuickRun config.properties
