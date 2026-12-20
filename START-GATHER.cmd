@echo off
title Start GATHER
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-everything.ps1"
echo.
pause
