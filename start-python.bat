@echo off
cd /d "%~dp0"
where py >nul 2>nul
if errorlevel 1 goto usepython
py -3 python\risk_service.py
if errorlevel 1 pause
exit /b
:usepython
python python\risk_service.py
if errorlevel 1 pause
