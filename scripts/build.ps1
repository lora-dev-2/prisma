# Monta o APK da Prisma sem Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Uso: powershell -File scripts\build.ps1 [-Variant Prisma] [-VersionCode 1] [-VersionName 0.1]
param(
    [ValidateSet('Prisma')] [string]$Variant = 'Prisma',
    [int]$VersionCode = 1,
    [string]$VersionName = '0.1'
)
# 'Continue': no PowerShell 5.1, qualquer texto em stderr de um programa vira erro com 'Stop'.
# Os erros reais são pegos pelo código de saída em Run().
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$sdk  = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$bt   = Join-Path $sdk 'build-tools\35.0.0'
$jar  = Join-Path $sdk 'platforms\android-34\android.jar'
foreach ($p in $bt, $jar) { if (-not (Test-Path $p)) { throw "Falta no SDK: $p" } }
# jar.exe e keytool.exe ficam na pasta do JDK, que nem sempre está no PATH
$javaHome = (java -XshowSettings:properties -version 2>&1 | Select-String 'java.home' |
    ForEach-Object { ($_ -split '=', 2)[1].Trim() } | Select-Object -First 1)
$env:Path = "$javaHome\bin;$env:Path"

$out = Join-Path $root 'out'
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force "$out\gen", "$out\classes", "$out\dex" | Out-Null

function Run($exe, [string[]]$a) {
    & $exe @a
    if ($LASTEXITCODE -ne 0) { throw "Falhou: $exe $($a -join ' ')" }
}

# 1) Recursos
Run "$bt\aapt2.exe" @('compile', '--dir', "$root\res", '-o', "$out\res.zip")
Run "$bt\aapt2.exe" @('link', '-o', "$out\base.apk", '-I', $jar,
    '--manifest', "$root\AndroidManifest.xml", '--java', "$out\gen",
    '--min-sdk-version', '26', '--target-sdk-version', '34',
    '--version-code', "$VersionCode", '--version-name', $VersionName,
    "$out\res.zip")

# 2) Java -> .class (só src/, nunca test/)
$sources = @(Get-ChildItem -Recurse -Filter *.java "$root\src", "$out\gen" | ForEach-Object { $_.FullName })
$argfile = "$out\sources.txt"
[IO.File]::WriteAllLines($argfile, ($sources | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }))
Run 'javac' @('-source', '8', '-target', '8', '-Xlint:-options', '-encoding', 'UTF-8',
    '-bootclasspath', "$jar;$bt\core-lambda-stubs.jar", '-d', "$out\classes", "@$argfile")

# 3) .class -> classes.dex
Push-Location "$out\classes"; Run 'jar' @('cf', "$out\classes.jar", '.'); Pop-Location
Run 'java' @('-cp', "$bt\lib\d8.jar", 'com.android.tools.r8.D8', '--release', '--min-api', '26',
    '--lib', $jar, '--output', "$out\dex", "$out\classes.jar")

# 4) Junta o dex ao APK sem mexer na compressão dos outros arquivos
Copy-Item "$out\base.apk" "$out\unsigned.apk"
Push-Location "$out\dex"; Run "$bt\aapt.exe" @('add', "$out\unsigned.apk", 'classes.dex') | Out-Null; Pop-Location

# 5) Alinha e assina (chave local, fora do git)
Run "$bt\zipalign.exe" @('-f', '-p', '4', "$out\unsigned.apk", "$out\aligned.apk")
$ks = Join-Path $root 'prisma.keystore'
if (-not (Test-Path $ks)) {
    Run 'keytool' @('-genkeypair', '-keystore', $ks, '-alias', 'prisma', '-keyalg', 'RSA', '-keysize', '2048',
        '-validity', '10000', '-storepass', 'prisma', '-keypass', 'prisma', '-dname', 'CN=Prisma')
}
$apk = Join-Path $out 'prisma.apk'
Run 'java' @('-jar', "$bt\lib\apksigner.jar", 'sign', '--ks', $ks, '--ks-pass', 'pass:prisma',
    '--key-pass', 'pass:prisma', '--out', $apk, "$out\aligned.apk")

$kb = [math]::Round((Get-Item $apk).Length / 1KB, 1)
Write-Host "OK: $apk ($kb KB)"
