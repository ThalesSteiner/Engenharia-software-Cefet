#!/bin/sh
# Linux/macOS: compila e abre o sistema.
cd "$(dirname "$0")" || exit 1
rm -rf bin && javac -encoding UTF-8 -cp "lib/*" -d bin src/model/*.java src/dao/*.java src/controller/*.java src/view/*.java || exit 1
java -cp "bin:lib/*" view.Reserva
