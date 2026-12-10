@echo off
cd /d "%~dp0"
where mvn >nul 2>nul
if errorlevel 1 (
  echo Maven is not on PATH. Open this folder in IntelliJ IDEA using pom.xml.
  echo Run EquipmentMonitorApplication.java or use the Maven tool window.
  pause
  exit /b 1
)
call mvn spring-boot:run
if errorlevel 1 pause
