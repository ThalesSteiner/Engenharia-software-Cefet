@echo off
rem Compila e abre o sistema. O banco locadora.db e criado nesta pasta na primeira execucao.
cd /d "%~dp0"
call "%~dp0compilar.bat"
if errorlevel 1 exit /b 1
java -cp "bin;lib/*" view.Reserva
