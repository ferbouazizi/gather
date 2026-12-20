@echo off
title Stop the GATHER server
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-gather.ps1"
echo.
pause
