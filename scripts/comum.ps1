# Funções comuns dos scripts da Prisma (carregado com ". $PSScriptRoot\comum.ps1").
$ErrorActionPreference = 'Continue'
$env:Path = [Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' + [Environment]::GetEnvironmentVariable('Path', 'User')

$PKG = 'app.prisma.tv'
$HOME_ACT = 'app.prisma.tv/.HomeActivity'
# Telas iniciais de fábrica que ganham da Prisma enquanto estiverem ativas (prioridade de sistema)
$STOCK_LAUNCHERS = @('com.google.android.tvlauncher', 'com.google.android.apps.tv.launcherx', 'com.google.android.leanbacklauncher')

function Dev([string]$ip) { if ($ip -match ':') { $ip } else { "${ip}:5555" } }

function Connect-Tv([string]$dev) {
    adb connect $dev | Out-Null
    $s = (adb -s $dev get-state 2>$null)
    if ($s -ne 'device') { Write-Host "Nao conectou em $dev (ligue a TV e a depuracao, e aceite 'Permitir depuracao')."; exit 1 }
}

function Sh([string]$dev, [string]$cmd) { (adb -s $dev shell $cmd 2>$null) }

function HomeNow([string]$dev) {
    (Sh $dev 'cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME' | Select-Object -Last 1).Trim()
}

function StateFile([string]$dev) { Join-Path $PSScriptRoot ("estado-" + ($dev -replace '[:.]', '_') + ".txt") }
