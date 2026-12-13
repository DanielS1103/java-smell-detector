# Arma el .zip de entrega: SmellLens_<usuario1>_<usuario2>_<usuario3>.zip
# Uso:  powershell -ExecutionPolicy Bypass -File scripts\empaquetar.ps1 usuario1 usuario2 usuario3
# Requiere haber corrido antes scripts\build.ps1 (para tener el .jar y el .vsix).
param(
    [Parameter(Mandatory = $true, Position = 0, ValueFromRemainingArguments = $true)]
    [string[]] $Usuarios
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$nombre = 'SmellLens_' + ($Usuarios -join '_')
$staging = Join-Path ([System.IO.Path]::GetTempPath()) $nombre
$zip = Join-Path $root "$nombre.zip"

$jar = Join-Path $root 'analyzer/target/analyzer.jar'
$vsix = Join-Path $root 'extension/smelllens-0.1.0.vsix'
foreach ($req in @($jar, $vsix)) {
    if (-not (Test-Path $req)) { throw "Falta $req. Corre primero scripts\build.ps1" }
}

if (Test-Path $staging) { Remove-Item -Recurse -Force $staging }
New-Item -ItemType Directory -Force $staging | Out-Null

# Fuentes (sin carpetas generadas ni dependencias)
$excluir = @('target', 'node_modules', 'out', 'server', '.git')
function Copy-Fuentes([string] $origen, [string] $destino) {
    New-Item -ItemType Directory -Force $destino | Out-Null
    foreach ($item in Get-ChildItem -Force $origen) {
        if ($excluir -contains $item.Name -or $item.Extension -eq '.vsix') { continue }
        if ($item.PSIsContainer) {
            Copy-Fuentes $item.FullName (Join-Path $destino $item.Name)
        } else {
            Copy-Item $item.FullName $destino
        }
    }
}
Copy-Fuentes (Join-Path $root 'analyzer') (Join-Path $staging 'analyzer')
Copy-Fuentes (Join-Path $root 'extension') (Join-Path $staging 'extension')
foreach ($dir in @('ejemplos', 'docs', 'presentacion', 'scripts')) {
    Copy-Fuentes (Join-Path $root $dir) (Join-Path $staging $dir)
}

# Gramática (también a la vista en la raíz), binarios y documentación
New-Item -ItemType Directory -Force (Join-Path $staging 'gramatica') | Out-Null
Copy-Item (Join-Path $root 'analyzer/src/main/antlr4/co/edu/unal/smelllens/parser/*.g4') (Join-Path $staging 'gramatica')
New-Item -ItemType Directory -Force (Join-Path $staging 'binarios') | Out-Null
Copy-Item $jar (Join-Path $staging 'binarios/analyzer.jar')
Copy-Item $vsix (Join-Path $staging 'binarios')
Copy-Item (Join-Path $root 'README.txt') $staging

if (Test-Path $zip) { Remove-Item -Force $zip }
Compress-Archive -Path (Join-Path $staging '*') -DestinationPath $zip
Remove-Item -Recurse -Force $staging
Write-Host "Creado: $zip" -ForegroundColor Green
