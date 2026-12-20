@echo off
setlocal
cd /d "%~dp0"
if not exist "offline\planner.jar" (
  echo This is the source package. See README.md to build it, or download the offline release.
  pause
  exit /b 1
)
cd offline
echo Start MySQL first. Use the planner account from the setup instructions.
echo After Java starts, open http://127.0.0.1:8080 and select Try the Goa demo.
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $env:SPRING_PROFILES_ACTIVE='offline'; $env:SERVER_PORT='8080'; $env:SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/travel_planner'; $env:SPRING_DATASOURCE_USERNAME='planner'; $env:SPRING_DATASOURCE_PASSWORD=[Net.NetworkCredential]::new('',(Read-Host 'Local planner MySQL password' -AsSecureString)).Password; $env:JWT_SECRET=[guid]::NewGuid().ToString('N')+[guid]::NewGuid().ToString('N'); java -jar planner.jar"
pause
