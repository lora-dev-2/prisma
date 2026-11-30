# Gera res/font/ com a Inter recortada (só latim + símbolos usados), para o APK continuar leve.
# Requer: tools\inter (Inter-4.1.zip de github.com/rsms/inter) e "python -m pip install fonttools".
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$src = Join-Path $root 'tools\inter\extras\ttf'
$dst = Join-Path $root 'res\font'
New-Item -ItemType Directory -Force $dst | Out-Null
# Básico latino, Latin-1 (acentos do português), ° · • … – — ’ “ ”
$uni = 'U+0020-007E,U+00A0-00FF,U+2013,U+2014,U+2019,U+201C,U+201D,U+2022,U+2026'
$map = @{ 'Inter-ExtraLight.ttf' = 'inter_extralight.ttf'; 'Inter-Medium.ttf' = 'inter_medium.ttf';
          'Inter-Bold.ttf' = 'inter_bold.ttf'; 'Inter-ExtraBold.ttf' = 'inter_extrabold.ttf' }
foreach ($k in $map.Keys) {
    & python -m fontTools.subset (Join-Path $src $k) "--unicodes=$uni" '--layout-features=kern,liga,calt,tnum,cv11' `
        '--name-IDs=*' '--no-hinting' "--output-file=$(Join-Path $dst $map[$k])"
    if ($LASTEXITCODE -ne 0) { Write-Host "FALHA: $k"; exit 1 }
}
Get-ChildItem $dst | ForEach-Object { "{0}  {1} KB" -f $_.Name, [math]::Round($_.Length / 1KB, 1) }
