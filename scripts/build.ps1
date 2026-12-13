# Compila todo el proyecto SmellLens (Windows / PowerShell):
#   1. Analizador Java (mvn package, corre las pruebas JUnit) -> analyzer/target/analyzer.jar
#   2. Regenera ejemplos/salida/*.json con el jar real
#   3. Compila la extensión de VS Code y la empaqueta -> extension/smelllens-0.1.0.vsix
# Uso:  powershell -ExecutionPolicy Bypass -File scripts\build.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    Write-Host '== 1/3 Analizador (Maven, con pruebas)' -ForegroundColor Cyan
    mvn -q -B -f analyzer/pom.xml package
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación o las pruebas del analizador' }
    New-Item -ItemType Directory -Force extension/server | Out-Null
    Copy-Item analyzer/target/analyzer.jar extension/server/analyzer.jar -Force

    Write-Host '== 2/3 Ejemplos de salida' -ForegroundColor Cyan
    New-Item -ItemType Directory -Force ejemplos/salida | Out-Null
    foreach ($f in Get-ChildItem ejemplos/entrada -Filter *.java) {
        $out = "ejemplos/salida/$($f.BaseName).json"
        # cmd /c redirige los bytes tal cual (UTF-8) sin que PowerShell los recodifique.
        cmd /c "java -jar analyzer\target\analyzer.jar ejemplos/entrada/$($f.Name) --pretty > $out"
        if ($LASTEXITCODE -ne 0) { throw "Falló el análisis de $($f.Name)" }
        Write-Host "   $out"
    }

    Write-Host '== 3/3 Extensión de VS Code' -ForegroundColor Cyan
    Push-Location extension
    try {
        npm ci --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { throw 'Falló npm ci' }
        npm run compile
        if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación de TypeScript' }
        npx vsce package --allow-missing-repository
        if ($LASTEXITCODE -ne 0) { throw 'Falló vsce package' }
    } finally {
        Pop-Location
    }
    Write-Host 'Listo: analyzer/target/analyzer.jar y extension/smelllens-0.1.0.vsix' -ForegroundColor Green
} finally {
    Pop-Location
}
