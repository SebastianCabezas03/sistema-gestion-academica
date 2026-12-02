
@echo off
title EduControl - Backend

cd /d "%~dp0"

echo ======================================
echo       EDUCONTROL - BACKEND
echo ======================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar-backend.ps1"

echo.
echo El proceso del backend ha finalizado.
pause
