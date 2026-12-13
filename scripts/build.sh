#!/usr/bin/env bash
# Compila todo el proyecto SmellLens (Linux / macOS / Git Bash). Ver scripts/build.ps1.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "== 1/3 Analizador (Maven, con pruebas)"
mvn -q -B -f analyzer/pom.xml package
mkdir -p extension/server
cp analyzer/target/analyzer.jar extension/server/analyzer.jar

echo "== 2/3 Ejemplos de salida"
mkdir -p ejemplos/salida
for f in ejemplos/entrada/*.java; do
  name="$(basename "$f" .java)"
  java -jar analyzer/target/analyzer.jar "$f" --pretty > "ejemplos/salida/$name.json"
  echo "   ejemplos/salida/$name.json"
done

echo "== 3/3 Extensión de VS Code"
(cd extension && npm ci --no-audit --no-fund && npm run compile && npx vsce package --allow-missing-repository)
echo "Listo: analyzer/target/analyzer.jar y extension/smelllens-0.1.0.vsix"
