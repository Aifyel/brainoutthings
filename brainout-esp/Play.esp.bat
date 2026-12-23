@echo off
rem Launch the game with ESP loaded via -javaagent (full JDK).
rem Place this file next to Play.bat in the game directory.
cd /d "%~dp0" || exit /b 1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Play.esp.ps1" %*
