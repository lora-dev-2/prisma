# Verificação completa: monta o APK e roda os testes do PC. Sai com erro se algum falhar.
$ErrorActionPreference = 'Continue'
$here = $PSScriptRoot
$b = & powershell -NoProfile -ExecutionPolicy Bypass -File "$here\build.ps1" *>&1 | ForEach-Object { "$_" }
$okBuild = ($b | Select-String '^OK: ') -ne $null
$t = & powershell -NoProfile -ExecutionPolicy Bypass -File "$here\test.ps1" *>&1 | ForEach-Object { "$_" }
$okTest = ($t | Select-String '^OK \(') -ne $null
if ($okBuild) { ($b | Select-String '^OK: ').Line } else { $b | Select-Object -Last 25; 'BUILD: FALHA' }
if ($okTest) { ($t | Select-String '^OK \(').Line } else { $t | Select-Object -Last 25; 'TESTES: FALHA' }
if ($okBuild -and $okTest) { exit 0 } else { exit 1 }
