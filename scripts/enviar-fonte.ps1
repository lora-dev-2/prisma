# Copia uma fonte (.ttf ou .otf) do PC para a Prisma na TV. Depois, em Ajustes da Prisma > Fonte,
# escolha "Personalizada". A fonte NÃO vai dentro do app: fica só no seu aparelho.
# Uso: powershell -File scripts\enviar-fonte.ps1 -Arquivo C:\caminho\MinhaFonte.otf -Aparelho 192.168.0.10
param(
    [Parameter(Mandatory = $true)] [string]$Arquivo,
    [Parameter(Mandatory = $true)] [string]$Aparelho
)
$ErrorActionPreference = 'Continue'
$env:Path = [Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' + [Environment]::GetEnvironmentVariable('Path', 'User')
if (-not (Test-Path $Arquivo)) { Write-Host "Arquivo nao encontrado: $Arquivo"; exit 1 }
$ext = [IO.Path]::GetExtension($Arquivo).ToLower()
if ($ext -ne '.ttf' -and $ext -ne '.otf') { Write-Host 'Use um arquivo .ttf ou .otf'; exit 1 }
$dev = if ($Aparelho -match ':') { $Aparelho } else { "${Aparelho}:5555" }
adb connect $dev | Out-Null
$dir = '/sdcard/Android/data/app.prisma.tv/files'
adb -s $dev shell "mkdir -p $dir; rm -f $dir/fonte.ttf $dir/fonte.otf"
adb -s $dev push $Arquivo "$dir/fonte$ext"
if ($LASTEXITCODE -eq 0) { Write-Host "OK: fonte enviada. Na TV: Ajustes da Prisma > Fonte > Personalizada." } else { exit 1 }
