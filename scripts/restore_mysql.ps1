param(
    [Parameter(Mandatory = $true)]
    [string]$BackupFile,
    [string]$ContainerName = "qichuyun-mysql",
    [string]$Database = "ry-vue",
    [string]$RootPassword = "woainqymm615438",
    [switch]$CreateDatabase
)

$ErrorActionPreference = "Stop"

$BackupFile = [System.IO.Path]::GetFullPath($BackupFile)
if (-not (Test-Path $BackupFile)) {
    throw "Backup file not found: $BackupFile"
}

Write-Host "[1/3] Checking container status..."
docker ps --filter "name=$ContainerName" --format "{{.Names}}" | Select-String -Pattern "^$ContainerName$" | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "Running container not found: $ContainerName"
}

if ($CreateDatabase) {
    Write-Host "[2/3] Creating database if needed: $Database"
    docker exec $ContainerName mysql -uroot -p$RootPassword -e "CREATE DATABASE IF NOT EXISTS \`$Database\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
    if ($LASTEXITCODE -ne 0) {
        throw "Create database failed: $Database"
    }
}

Write-Host "[3/3] Importing backup: $BackupFile -> $Database"
$importCmd = 'docker exec -i {0} mysql -uroot -p{1} {2} < "{3}"' -f $ContainerName, $RootPassword, $Database, $BackupFile
cmd /c $importCmd
if ($LASTEXITCODE -ne 0) {
    throw "Import failed. Check SQL file and target database status."
}

Write-Host "Restore completed."
