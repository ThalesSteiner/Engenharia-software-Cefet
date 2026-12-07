@echo off
rem Compila Model, DAO (banco), Controller e View para a pasta bin\
cd /d "%~dp0"
if exist bin rmdir /s /q bin
javac -encoding UTF-8 -cp "lib/*" -d bin src\model\*.java src\dao\*.java src\controller\*.java src\view\*.java
if errorlevel 1 exit /b 1
echo Compilado em bin\
