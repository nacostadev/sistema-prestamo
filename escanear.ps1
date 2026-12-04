<#
    Analisis estatico completo del proyecto.

      1. Compila el codigo y ejecuta las pruebas (Ant + JUnit).
      2. Mide la cobertura con JaCoCo.
      3. Envia el analisis a SonarQube.

    Uso:
        $env:SONAR_TOKEN = 'sqp_tu_token'
        .\escanear.ps1
#>

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Split-Path -Parent $MyInvocation.MyCommand.Path)

# --- Herramientas -----------------------------------------------------------
$jdk         = 'C:\Program Files\Apache NetBeans\jdk'
$ant         = 'C:\Program Files\Apache NetBeans\extide\ant\bin\ant.bat'
$scanner     = 'C:\sonar-scanner\bin\sonar-scanner.bat'
$java        = Join-Path $jdk 'bin\java.exe'
$jacocoAgent = 'tools\jacoco\jacocoagent.jar'
$jacocoCli   = 'tools\jacoco\jacococli.jar'

foreach ($ruta in @($java, $ant, $scanner, $jacocoAgent, $jacocoCli)) {
    if (-not (Test-Path -LiteralPath $ruta)) {
        throw "No se encontro la herramienta: $ruta"
    }
}
if (-not $env:SONAR_TOKEN) {
    throw 'Defina la variable SONAR_TOKEN antes de ejecutar el script.'
}

$env:JAVA_HOME = $jdk

$suites = @(
    'sistemaprestamo.modelo.ClienteTest',
    'sistemaprestamo.modelo.PrestamoTest',
    'sistemaprestamo.modelo.CronogramaTest',
    'sistemaprestamo.modelo.UsuarioTest',
    'sistemaprestamo.modelo.ItemCatalogoTest'
)
$librerias = (Get-ChildItem lib\*.jar | ForEach-Object { $_.FullName }) -join ';'

# --- 1. Compilacion y pruebas ----------------------------------------------
Write-Host "`n[1/3] Compilando y ejecutando pruebas..." -ForegroundColor Cyan
& $ant clean compile test
if ($LASTEXITCODE -ne 0) {
    throw 'La compilacion o las pruebas fallaron. No se genera el analisis.'
}

# --- 2. Cobertura con JaCoCo ------------------------------------------------
Write-Host "`n[2/3] Midiendo cobertura..." -ForegroundColor Cyan
New-Item -ItemType Directory -Force build\jacoco | Out-Null

& $java "-javaagent:$jacocoAgent=destfile=build\jacoco\jacoco.exec" `
    -cp "$librerias;build\classes;build\test\classes" `
    org.junit.runner.JUnitCore @suites | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw 'Las pruebas fallaron durante la medicion de cobertura.'
}

& $java -jar $jacocoCli report build\jacoco\jacoco.exec `
    --classfiles build\classes `
    --sourcefiles src `
    --xml build\jacoco\jacoco.xml `
    --html build\jacoco\html `
    --name SistemaPrestamo `
    --encoding UTF-8 | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw 'No se pudo generar el informe de cobertura.'
}

# --- 3. Analisis en SonarQube ----------------------------------------------
Write-Host "`n[3/3] Enviando el analisis a SonarQube..." -ForegroundColor Cyan
& $scanner
if ($LASTEXITCODE -ne 0) {
    throw 'El escaner de SonarQube termino con error.'
}

# --- Resumen ----------------------------------------------------------------
[xml]$informe = Get-Content build\jacoco\jacoco.xml -Encoding UTF8

function Porcentaje($tipo) {
    $contador = $informe.report.counter | Where-Object { $_.type -eq $tipo }
    if (-not $contador) { return 'n/a' }
    $total = [int]$contador.covered + [int]$contador.missed
    if ($total -eq 0) { return 'n/a' }
    return ('{0:N1}%' -f (100 * [int]$contador.covered / $total))
}

Write-Host "`nCobertura del codigo instrumentado" -ForegroundColor Green
Write-Host ("  Lineas: {0}   Ramas: {1}" -f (Porcentaje 'LINE'), (Porcentaje 'BRANCH'))
Write-Host  "  Detalle local: build\jacoco\html\index.html"
Write-Host  "  Tablero:       http://localhost:9000/dashboard?id=sistemas-prestamos`n"
