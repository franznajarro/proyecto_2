# Respaldo de la base de datos en Windows (equivalente a scripts/backup_db.sh). Requiere mysqldump en el PATH.
# Uso:  powershell -ExecutionPolicy Bypass -File backup_db.ps1 -Password "tu_clave"
param(
  [string]$Database  = "proyecto_2_db",
  [string]$User      = "root",
  [string]$Password  = $env:DB_PASSWORD,
  [string]$BackupDir = "$PSScriptRoot\..\..\backups",
  [int]$RetentionDays = 14
)
$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$sello   = Get-Date -Format "yyyyMMdd_HHmmss"
$destino = Join-Path $BackupDir "${Database}_$sello.sql"
$env:MYSQL_PWD = $Password
try {
  & mysqldump -u $User --single-transaction --routines --triggers --no-tablespaces $Database | Out-File -Encoding utf8 $destino
  if ($LASTEXITCODE -ne 0) { throw "mysqldump devolvió código $LASTEXITCODE" }
  Compress-Archive -Path $destino -DestinationPath "$destino.zip" -Force
  Remove-Item $destino
  Write-Output "$(Get-Date -Format s) INFO Respaldo creado: $destino.zip"
  Get-ChildItem $BackupDir -Filter "${Database}_*.zip" |
    Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-$RetentionDays) } | Remove-Item -Force
} catch {
  if (Test-Path $destino) { Remove-Item $destino -Force }
  Write-Error "$(Get-Date -Format s) ERROR El respaldo falló: $_"
  exit 1
} finally { Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue }
