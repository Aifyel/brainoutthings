@echo off
rem ============================================================
rem  ESP installer for the game folder
rem
rem  1. Builds brainout-esp.jar from esp\src (in place)
rem  2. Copies it next to Play.esp.bat in the game folder
rem  3. Copies config.properties
rem
rem  Place this file and the esp\ folder INSIDE the game folder
rem  next to Play.bat, then run this file.
rem ============================================================

cd /d "%~dp0" || exit /b 1

if not exist "esp\src" (
    echo esp\ folder not found next to this installer.
    echo Copy Install.bat AND the esp\ folder into the game folder, then run Install.bat from there.
    pause
    exit /b 1
)

echo [1/3] Building brainout-esp.jar...
call "esp\build.bat"
if not exist "esp\brainout-esp.jar" (
    echo.
    echo Build failed. See the output above.
    pause
    exit /b 1
)

echo [2/3] Installing ESP into the game folder...
copy /Y "esp\brainout-esp.jar" "brainout-esp.jar" >nul
copy /Y "esp\config.properties" "config.properties" >nul
copy /Y "esp\Play.esp.bat" "Play.esp.bat" >nul
copy /Y "esp\Play.esp.ps1" "Play.esp.ps1" >nul

echo [3/3] Done.
echo.
echo Run Play.esp.bat to start the game with ESP (NOT the friend's Play.bat).
echo The esp\ folder is kept in place - it is the build source.
pause
