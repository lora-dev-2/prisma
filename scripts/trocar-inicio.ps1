# Troca o Início da TV entre a Prisma e a tela antiga (de fábrica), sem desinstalar nada.
# Uso: powershell -File scripts\trocar-inicio.ps1 -Aparelho 192.168.0.10 -Para Antiga|Prisma
param(
    [Parameter(Mandatory = $true)] [string]$Aparelho,
    [Parameter(Mandatory = $true)] [ValidateSet('Prisma', 'Antiga')] [string]$Para
)
. "$PSScriptRoot\comum.ps1"
$dev = Dev $Aparelho
Connect-Tv $dev
$state = StateFile $dev
$disabled = @()
if (Test-Path $state) { $disabled = Get-Content $state | Where-Object { $_ -like 'disabled=*' } | ForEach-Object { $_.Substring(9) } }
if (-not $disabled) { $disabled = @('com.google.android.tvlauncher') }

if ($Para -eq 'Antiga') {
    foreach ($p in $disabled) { Sh $dev "pm enable $p" | Out-Null }
    $old = ($disabled | Select-Object -First 1)
    $act = (Sh $dev "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME $old" | Select-Object -Last 1).Trim()
    if ($act -like "$old/*") { Sh $dev "cmd package set-home-activity $act" | Out-Null }
} else {
    foreach ($p in $disabled) { Sh $dev "pm disable-user --user 0 $p" | Out-Null }
    Sh $dev "cmd package set-home-activity $HOME_ACT" | Out-Null
}
Sh $dev 'input keyevent KEYCODE_HOME' | Out-Null
Write-Host "Inicio agora: $(HomeNow $dev)"
