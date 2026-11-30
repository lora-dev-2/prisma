# Instala a Prisma e faz dela o Início da TV.
# Uso: powershell -File scripts\instalar.ps1 -Aparelho 192.168.0.10 [-TocandoAgora] [-Teclas]
#   -TocandoAgora  libera o "tocando agora" (acesso às sessões de mídia)
#   -Teclas        liga o serviço de acessibilidade (botão do controle)
param(
    [Parameter(Mandatory = $true)] [string]$Aparelho,
    [string]$Apk = '',
    [switch]$TocandoAgora,
    [switch]$Teclas
)
. "$PSScriptRoot\comum.ps1"
if (-not $Apk) { $Apk = Join-Path (Split-Path -Parent $PSScriptRoot) 'out\prisma.apk' }
$dev = Dev $Aparelho
Connect-Tv $dev
if (-not (Test-Path $Apk)) { Write-Host "APK nao encontrado: $Apk (rode scripts\build.ps1)"; exit 1 }

Write-Host '1) Instalando a Prisma...'
adb -s $dev install -r $Apk
if ($LASTEXITCODE -ne 0 -or -not (Sh $dev "pm path $PKG")) { Write-Host 'FALHA: a Prisma nao instalou. Nada foi mudado na TV.'; exit 1 }

# Free My TV: precisa estar no modo "Original" antes (senão ele toma o Início de volta ao ligar)
if (Sh $dev "pm list packages io.freemytv") {
    if ((HomeNow $dev) -like 'io.freemytv*') {
        Write-Host '   O Free My TV esta como Inicio. Abra o Free My TV na TV e escolha Inicio > Original.'
        Read-Host '   Depois aperte Enter aqui'
    }
}

# Guarda o estado anterior para poder reverter
# Guarda o estado ANTERIOR à Prisma só na primeira instalação (rodar de novo não apaga o que precisa para reverter)
$state = StateFile $dev
if (-not (Test-Path $state)) {
    $prevHome = HomeNow $dev
    $prevSaver = (Sh $dev 'settings get secure screensaver_components').Trim()
    if ($prevHome -notlike "$PKG*") { "home=$prevHome" | Add-Content $state }
    if ($prevSaver -notlike "$PKG*") { "saver=$prevSaver" | Add-Content $state }
}

Write-Host '2) Desativando as telas iniciais de fabrica (ficam so desativadas)...'
foreach ($p in $STOCK_LAUNCHERS) {
    $enabled = Sh $dev "pm list packages -e $p" | Where-Object { $_ -eq "package:$p" }
    if ($enabled) {
        Sh $dev "pm disable-user --user 0 $p" | Out-Null
        if (-not ((Test-Path $state) -and (Select-String -Path $state -SimpleMatch "disabled=$p" -Quiet))) { "disabled=$p" | Add-Content $state }
        "   $p"
    }
}

Write-Host '3) Prisma como Inicio e como protetor de tela...'
Sh $dev "cmd package set-home-activity $HOME_ACT" | Out-Null
Sh $dev "settings put secure screensaver_components $PKG/.PrismaDream" | Out-Null

if ($TocandoAgora) {
    Write-Host '4) Liberando o "tocando agora"...'
    Sh $dev "pm enable $PKG/$PKG.NowPlaying" | Out-Null
    Sh $dev "cmd notification allow_listener $PKG/$PKG.NowPlaying" | Out-Null
}
if ($Teclas) {
    Write-Host '5) Ligando o servico de teclas (acessibilidade)...'
    $cur = (Sh $dev 'settings get secure enabled_accessibility_services').Trim()
    $me = "$PKG/$PKG.PrismaKeys"
    if ($cur -eq 'null' -or -not $cur) { $new = $me } elseif ($cur -notlike "*$me*") { $new = "$cur`:$me" } else { $new = $cur }
    Sh $dev "settings put secure enabled_accessibility_services '$new'" | Out-Null
    Sh $dev 'settings put secure accessibility_enabled 1' | Out-Null
}

Sh $dev 'input keyevent KEYCODE_HOME' | Out-Null
Start-Sleep -Seconds 2
& "$PSScriptRoot\verificar.ps1" -Aparelho $Aparelho
