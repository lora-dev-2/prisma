# Mede a fluidez da Prisma no aparelho (quadros por animação), com o controle simulado pelo ADB.
# Falha (código 1) se a dock ou a Central de Controle passarem do limite.
# Uso: powershell -File scripts\medir-fluidez.ps1 -Aparelho 192.168.0.10 [-LimiteMs 20]
param(
    [Parameter(Mandatory = $true)] [string]$Aparelho,
    [int]$LimiteMs = 20
)
. "$PSScriptRoot\comum.ps1"
$dev = Dev $Aparelho
Connect-Tv $dev
$fails = 0

function Key([string]$k) { adb -s $dev shell input keyevent $k | Out-Null }

function Measure-Frames([string]$name, [scriptblock]$act) {
    Sh $dev "dumpsys gfxinfo $PKG reset" | Out-Null
    & $act
    $out = Sh $dev "dumpsys gfxinfo $PKG"
    $total = [int](($out | Select-String 'Total frames rendered: (\d+)').Matches[0].Groups[1].Value)
    $jank = ($out | Select-String 'Janky frames: \d+ \(([\d.,]+)%\)').Matches[0].Groups[1].Value
    $p50 = [int](($out | Select-String '50th percentile: (\d+)ms').Matches[0].Groups[1].Value)
    $p90 = [int](($out | Select-String '90th percentile: (\d+)ms').Matches[0].Groups[1].Value)
    $ok = $p50 -le $LimiteMs
    $tag = if ($ok) { 'OK   ' } else { 'FALHA' }
    Write-Host ("{0}  {1}: {2} quadros, mediana {3} ms, 90% ate {4} ms, {5}% atrasados (limite mediana {6} ms)" -f $tag, $name, $total, $p50, $p90, $jank, $LimiteMs)
    if (-not $ok) { $script:fails++ }
}

Key KEYCODE_HOME
Start-Sleep 2
Measure-Frames 'Dock (8 movimentos)' {
    foreach ($i in 1..4) { Key KEYCODE_DPAD_RIGHT; Start-Sleep -Milliseconds 500 }
    foreach ($i in 1..4) { Key KEYCODE_DPAD_LEFT; Start-Sleep -Milliseconds 500 }
}
Key KEYCODE_DPAD_UP
Start-Sleep -Milliseconds 600
Measure-Frames 'Central abrindo e fechando (3x)' {
    foreach ($i in 1..3) {
        Key KEYCODE_DPAD_CENTER; Start-Sleep -Milliseconds 900
        Key KEYCODE_BACK; Start-Sleep -Milliseconds 900
    }
}
Key KEYCODE_DPAD_DOWN

if ($fails -eq 0) { Write-Host 'Fluidez dentro do limite.' } else { Write-Host "$fails medida(s) acima do limite."; exit 1 }
