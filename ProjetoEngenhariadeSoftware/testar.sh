#!/bin/sh
# Linux/macOS: compila e roda os testes unitarios (JUnit 5).
cd "$(dirname "$0")" || exit 1
rm -rf bin bin-test
javac -encoding UTF-8 -cp "lib/*" -d bin src/model/*.java src/dao/*.java src/controller/*.java src/view/*.java || exit 1
javac -encoding UTF-8 -cp "bin:lib/*" -d bin-test test/dao/*.java test/controller/*.java || exit 1
java -jar lib/junit-platform-console-standalone-1.11.3.jar execute -cp "bin:bin-test:lib/sqlite-jdbc-3.47.1.0.jar:lib/postgresql-42.7.4.jar" --scan-classpath --disable-banner --details=tree
