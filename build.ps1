# Cromo & Alma - build sem dependencias externas (so o JDK).
# Uso:  ./build.ps1            compila, testa e gera cromo-e-alma.jar
#       ./build.ps1 -SoTestes  compila e testa, sem gerar o jar
#       ./build.ps1 -SemTestes compila e gera o jar sem rodar testes
param([switch]$SemTestes, [switch]$SoTestes)

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

function Find-JdkTool([string]$nome) {
    if ($env:JAVA_HOME) {
        $p = Join-Path $env:JAVA_HOME "bin\$nome.exe"
        if (Test-Path $p) { return $p }
    }
    $c = Get-ChildItem "C:\Program Files\Java\*\bin\$nome.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1
    if ($c) { return $c.FullName }
    $cmd = Get-Command $nome -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw "Nao encontrei '$nome'. Instale um JDK 21 ou mais novo."
}

function Invoke-Tool([string]$exe, [string[]]$argumentos, [string]$etapa) {
    $anterior = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & $exe @argumentos 2>&1 | ForEach-Object { "$_" }
    $codigo = $LASTEXITCODE
    $ErrorActionPreference = $anterior
    if ($codigo -ne 0) {
        Write-Host "FALHOU: $etapa" -ForegroundColor Red
        exit 1
    }
}

function Write-ArgFile([string]$pasta, [string]$arquivo) {
    $fontes = Get-ChildItem $pasta -Recurse -Filter *.java | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' }
    [System.IO.File]::WriteAllLines((Join-Path $PSScriptRoot $arquivo), [string[]]$fontes)
}

$javac = Find-JdkTool 'javac'
$java = Find-JdkTool 'java'
$jar = Find-JdkTool 'jar'

if (Test-Path out) { Remove-Item out -Recurse -Force }
New-Item -ItemType Directory -Force out/classes, out/test | Out-Null

Write-Host "== Compilando" -ForegroundColor Cyan
Write-ArgFile 'src/main/java' 'out/fontes-main.txt'
Invoke-Tool $javac @('--release', '21', '-encoding', 'UTF-8', '-d', 'out/classes', '@out/fontes-main.txt') 'compilacao'
if (Test-Path src/main/resources) {
    Copy-Item -Path 'src/main/resources/*' -Destination 'out/classes' -Recurse -Force
}

if (Test-Path out/classes/cromo/regras/GeradorLivro.class) {
    Write-Host "== Gerando capitulos do livro a partir dos catalogos" -ForegroundColor Cyan
    Invoke-Tool $java @('-cp', 'out/classes', 'cromo.regras.GeradorLivro', 'out/classes/livro') 'gerador do livro'
}

if (-not $SemTestes) {
    Write-Host "== Testes Java" -ForegroundColor Cyan
    Write-ArgFile 'src/test/java' 'out/fontes-test.txt'
    Invoke-Tool $javac @('--release', '21', '-encoding', 'UTF-8', '-cp', 'out/classes', '-d', 'out/test', '@out/fontes-test.txt') 'compilacao dos testes'
    Invoke-Tool $java @('-Dfile.encoding=UTF-8', '-cp', 'out/classes;out/test', 'cromo.TestesMain') 'testes'

    if (Test-Path src/test/js) {
        $node = Get-Command node -ErrorAction SilentlyContinue
        if ($node) {
            Write-Host "== Testes JS" -ForegroundColor Cyan
            Get-ChildItem src/test/js -Filter *.test.mjs | ForEach-Object {
                Invoke-Tool $node.Source @($_.FullName) "teste JS $($_.Name)"
            }
        } else {
            Write-Host "Aviso: node nao encontrado, testes JS pulados." -ForegroundColor Yellow
        }
    }
}

if (-not $SoTestes) {
    Write-Host "== Empacotando cromo-e-alma.jar" -ForegroundColor Cyan
    Invoke-Tool $jar @('--create', '--file', 'cromo-e-alma.jar', '--main-class', 'cromo.Main', '-C', 'out/classes', '.') 'jar'
    Write-Host "Pronto: cromo-e-alma.jar  (rode iniciar.bat)" -ForegroundColor Green
}
