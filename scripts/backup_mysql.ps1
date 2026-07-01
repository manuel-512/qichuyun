param(
    [string]$ContainerName = "qichuyun-mysql",
    [string]$Database = "ry-vue",
    [string]$RootPassword = "woainqymm615438",
    [string]$BackupDir = "",
    [int]$KeepDays = 30
)

$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($BackupDir)) {
    $BackupDir = Join-Path $PSScriptRoot "..\backup\mysql"
}

$BackupDir = [System.IO.Path]::GetFullPath($BackupDir)
if (-not (Test-Path $BackupDir)) {
    New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
}

$timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$backupFile = Join-Path $BackupDir ("{0}_{1}.sql" -f $Database, $timestamp)

Write-Host "[1/4] Checking container status..."
docker ps --filter "name=$ContainerName" --format "{{.Names}}" | Select-String -Pattern "^$ContainerName$" | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "Running container not found: $ContainerName"
}

Write-Host "[2/4] Exporting database: $Database"
$dumpCmd = "mysqldump -uroot -p$RootPassword --single-transaction --routines --triggers --events --hex-blob --default-character-set=utf8mb4 $Database"
$execCmd = 'docker exec {0} sh -c "{1}" > "{2}"' -f $ContainerName, $dumpCmd, $backupFile
cmd /c $execCmd
if ($LASTEXITCODE -ne 0) {
    throw "Backup failed: mysqldump returned non-zero exit code."
}

$fileInfo = Get-Item $backupFile
if ($fileInfo.Length -le 0) {
    throw "Backup file is empty: $backupFile"
}

Write-Host "[3/4] Generating checksum..."
$hash = Get-FileHash -Path $backupFile -Algorithm SHA256
$hashLine = "{0}  {1}" -f $hash.Hash.ToLower(), $fileInfo.Name
Set-Content -Path ($backupFile + ".sha256") -Value $hashLine -Encoding UTF8

Write-Host "[4/4] Cleaning old backups (keep $KeepDays days)..."
$expire = (Get-Date).AddDays(-1 * $KeepDays)
Get-ChildItem -Path $BackupDir -Filter "${Database}_*.sql" -File |
    Where-Object { $_.LastWriteTime -lt $expire } |
    ForEach-Object {
        $sha = $_.FullName + ".sha256"
        Remove-Item -Path $_.FullName -Force -ErrorAction SilentlyContinue
        if (Test-Path $sha) { Remove-Item -Path $sha -Force -ErrorAction SilentlyContinue }
    }

Write-Host "Backup completed: $backupFile"
Write-Host "File size: $([Math]::Round($fileInfo.Length / 1KB, 2)) KB"
