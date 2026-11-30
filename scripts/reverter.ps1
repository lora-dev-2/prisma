# Desfaz a instalação da Prisma: volta o Início e o protetor de tela de antes e desinstala a Prisma.
# Uso: powershell -File scripts\reverter.ps1 -Aparelho 192.168.0.10
param([Parameter(Mandatory = $true)] [string]$Aparelho)
. "$PSScriptRoot\comum.ps1"
$dev = Dev $Aparelho
Connect-Tv $dev
$state = StateFile $dev
& "$PSScriptRoot\trocar-inicio.ps1" -Aparelho $Aparelho -Para Antiga
$agora = HomeNow $dev
if ($agora -like "$PKG*" -or $agora -like '*FallbackHome') {
    Write-Host "PAROU: a tela antiga nao voltou (Inicio = $agora). A Prisma NAO foi desinstalada, para a TV nao ficar sem Inicio."
    Write-Host 'Reative a tela inicial de fabrica (ex.: adb shell pm enable com.google.android.tvlauncher) e rode de novo.'
    exit 1
}

$saver = 'com.google.android.backdrop/com.google.android.backdrop.Backdrop'
if (Test-Path $state) {
    $line = Get-Content $state | Where-Object { $_ -like 'saver=*' } | Select-Object -First 1
    if ($line -and $line.Substring(6) -and $line.Substring(6) -notlike "$PKG*" -and $line.Substring(6) -ne 'null') { $saver = $line.Substring(6) }
}
Sh $dev 'pm enable com.google.android.backdrop' | Out-Null
Sh $dev "settings put secure screensaver_components $saver" | Out-Null

# tira o serviço de teclas da lista de acessibilidade (mantém os outros)
$cur = (Sh $dev 'settings get secure enabled_accessibility_services').Trim()
if ($cur -and $cur -ne 'null') {
    $rest = ($cur -split ':' | Where-Object { $_ -notlike "$PKG/*" }) -join ':'
    if ($rest) { Sh $dev "settings put secure enabled_accessibility_services '$rest'" | Out-Null }
    else { Sh $dev 'settings delete secure enabled_accessibility_services' | Out-Null }
}

adb -s $dev uninstall $PKG
Write-Host "Pronto. Inicio: $(HomeNow $dev)"
