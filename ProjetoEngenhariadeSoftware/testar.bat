@echo off
rem Compila e roda os testes unitarios (JUnit 5). Cada teste usa um banco temporario.
cd /d "%~dp0"
call "%~dp0compilar.bat"
if errorlevel 1 exit /b 1
if exist bin-test rmdir /s /q bin-test
javac -encoding UTF-8 -cp "bin;lib/*" -d bin-test test\dao\*.java test\controller\*.java
if errorlevel 1 exit /b 1
java -jar lib\junit-platform-console-standalone-1.11.3.jar execute -cp "bin;bin-test;lib\sqlite-jdbc-3.47.1.0.jar;lib\postgresql-42.7.4.jar" --scan-classpath --disable-banner --details=tree
