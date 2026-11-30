# Confere a Prisma no aparelho: Início, reserva, memória, serviços, tempo de abertura, tamanho do APK.
# Uso: powershell -File scripts\verificar.ps1 -Aparelho 192.168.0.10 [-LimiteMB 45]
param(
    [Parameter(Mandatory = $true)] [string]$Aparelho,
    [int]$LimiteMB = 45
)
. "$PSScriptRoot\comum.ps1"
$dev = Dev $Aparelho
Connect-Tv $dev
$fails = 0
function Check($ok, $msg) { if ($ok) { Write-Host "OK     $msg" } else { Write-Host "FALHA  $msg"; $script:fails++ } }

$apk = Join-Path (Split-Path -Parent $PSScriptRoot) 'out\prisma.apk'
if (Test-Path $apk) { $kb = [math]::Round((Get-Item $apk).Length / 1KB); Check ($kb -le 1024) "APK $kb KB (limite 1024 KB)" }

$inicio = HomeNow $dev
Check ($inicio -eq $HOME_ACT) "Inicio padrao = $inicio"

$homes = Sh $dev 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME' | Where-Object { $_ -match '/' } | ForEach-Object { $_.Trim() }
$others = @($homes | Where-Object { $_ -ne $HOME_ACT -and $_ -notlike '*FallbackHome' })
if ($others.Count -ge 1) { Write-Host "OK     Tela inicial de reserva na TV: $($others -join ', ')" }
else { Write-Host 'AVISO  Sem tela inicial de reserva na TV (so a tela preta do sistema). Para voltar: scripts\trocar-inicio.ps1 -Para Antiga' }

# tempo para abrir com o botão Home
$w = Sh $dev "am start -W -a android.intent.action.MAIN -c android.intent.category.HOME"
$total = ($w | Where-Object { $_ -match 'WaitTime' }) -replace '\D', ''
if ($total) { Check ([int]$total -le 1000) "Abrir pelo Home: $total ms (limite 1000 ms)" }

# navega um pouco e mede a memória
foreach ($k in 'DPAD_RIGHT', 'DPAD_RIGHT', 'DPAD_LEFT', 'DPAD_UP', 'DPAD_DOWN') { Sh $dev "input keyevent KEYCODE_$k" | Out-Null; Start-Sleep -Milliseconds 300 }
Start-Sleep -Seconds 2
$mem = Sh $dev "dumpsys meminfo $PKG" | Where-Object { $_ -cmatch '^\s+TOTAL\s+\d' } | Select-Object -First 1
$pssKb = if ($mem -match 'TOTAL\s+(\d+)') { [int]$Matches[1] } elseif ($mem -match 'TOTAL PSS:\s+(\d+)') { [int]$Matches[1] } else { 0 }
$pssMb = [math]::Round($pssKb / 1024, 1)
Check ($pssKb -gt 0 -and $pssMb -le $LimiteMB) "Memoria (PSS) da Prisma: $pssMb MB (limite $LimiteMB MB)"

$svc = Sh $dev "dumpsys activity services $PKG" | Where-Object { $_ -match 'ServiceRecord' }
$extra = $svc | Where-Object { $_ -notmatch 'PrismaKeys|NowPlaying|PrismaDream' }
Check (-not $extra) "Nenhum servico inesperado (ativos: $(@($svc).Count); so os que o usuario ligou)"

if ($fails -eq 0) { Write-Host 'Tudo certo.' } else { Write-Host "$fails verificacao(oes) falharam."; exit 1 }
