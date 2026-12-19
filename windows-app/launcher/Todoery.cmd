@echo off
title Todoery
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Start-Todoery.ps1"
if errorlevel 1 (
  echo.
  echo Failed to start Todoery. Check your internet connection for first-time setup.
  pause
)
