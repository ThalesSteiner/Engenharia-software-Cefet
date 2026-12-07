@echo off
cd /d "%~dp0"
call "%~dp0compilar.bat"
if errorlevel 1 exit /b 1
java -cp "bin;lib/*" view.Reserva
