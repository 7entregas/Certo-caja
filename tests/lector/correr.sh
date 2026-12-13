#!/usr/bin/env bash
# Corre la prueba de lectura de Yape sin Android: compila Parser.kt junto con la prueba.
# Necesita kotlinc (Kotlin 1.9.24, la misma versión que la app). Uso: bash tests/lector/correr.sh
set -euo pipefail
raiz="$(cd "$(dirname "$0")/../.." && pwd)"
salida="$(mktemp -d)"
kotlinc \
  "$raiz/lector/app/src/main/java/pe/sieteentregas/certo/lector/Parser.kt" \
  "$raiz/tests/lector/PruebaParser.kt" \
  -include-runtime -d "$salida/prueba.jar" 2>&1 | grep -v '^warning' || true
java -Dstdout.encoding=UTF-8 -jar "$salida/prueba.jar"
