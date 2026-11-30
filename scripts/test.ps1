# Roda os testes da lógica pura (src/.../core) no PC, com JUnit 4. Não precisa de aparelho.
# Uso: powershell -File scripts\test.ps1
$ErrorActionPreference = 'Continue'
$root  = Split-Path -Parent $PSScriptRoot
$tools = Join-Path $root 'tools'
New-Item -ItemType Directory -Force $tools | Out-Null

# Bibliotecas só de teste (nunca entram no APK), baixadas uma vez do Maven Central
$libs = @{
    'junit-4.13.2.jar'       = 'https://repo1.maven.org/maven2/junit/junit/4.13.2/junit-4.13.2.jar'
    'hamcrest-core-1.3.jar'  = 'https://repo1.maven.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar'
    'json-20240303.jar'      = 'https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar'
}
foreach ($k in $libs.Keys) {
    $p = Join-Path $tools $k
    if (-not (Test-Path $p)) { Invoke-WebRequest $libs[$k] -OutFile $p -UseBasicParsing }
}
$cp = ($libs.Keys | ForEach-Object { Join-Path $tools $_ }) -join ';'

$out = Join-Path $root 'out\test'
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force $out | Out-Null

$core  = @(Get-ChildItem -Recurse -Filter *.java (Join-Path $root 'src\app\prisma\tv\core') -ErrorAction SilentlyContinue)
$tests = @(Get-ChildItem -Recurse -Filter *Test.java (Join-Path $root 'test'))
$all = @($core + $tests | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' })
[IO.File]::WriteAllLines("$out\sources.txt", $all)

& javac -encoding UTF-8 -cp $cp -d $out "@$out\sources.txt"
if ($LASTEXITCODE -ne 0) { Write-Host 'FALHA: nao compilou'; exit 1 }

$res = Join-Path $root 'test\resources'
if (Test-Path $res) { Copy-Item -Recurse "$res\*" $out }

$classes = $tests | ForEach-Object {
    $rel = $_.FullName.Substring((Join-Path $root 'test').Length + 1)
    ($rel -replace '\.java$', '') -replace '\\', '.'
}
& java -cp "$out;$cp" org.junit.runner.JUnitCore @classes
exit $LASTEXITCODE
