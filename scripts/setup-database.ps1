# Creates the GATHER databases, a limited MariaDB account and the demo data.
# Safe to run again: existing tables and data are kept.
#   -Reset : DELETES all data of the "gather" database, then recreates the demo (asks first).
param([switch]$Reset, [string]$Xampp = 'C:\xampp')
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$mysql = "$Xampp\mysql\bin\mysql.exe"
$config = "$root\backend\config.local.php"
$schema = "$root\database\schema.sql".Replace('\', '/')

function Invoke-Sql([string]$sql, [string]$database = '') {
    $arguments = @('-u', 'root', '--default-character-set=utf8mb4', '-N', '-B', '-e', $sql)
    if ($database) { $arguments += $database }
    $out = & $mysql $arguments
    if ($LASTEXITCODE -ne 0) { throw 'MariaDB refused the command. Is it started (scripts\start-gather.ps1)?' }
    return $out
}

if ($Reset) {
    $answer = Read-Host 'This DELETES every account and organization of the "gather" database. Type RESET to continue'
    if ($answer -cne 'RESET') { 'Nothing changed.'; exit }
    Invoke-Sql 'DROP DATABASE IF EXISTS gather'
}

Invoke-Sql 'CREATE DATABASE IF NOT EXISTS gather CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci'

if (-not (Test-Path $config)) {
    # Random password, known only by this computer.
    $bytes = New-Object byte[] 24
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $password = -join ($bytes | ForEach-Object { $_.ToString('x2') })
    $text = (Get-Content "$root\backend\config.example.php" -Raw).Replace('CHANGE_ME', $password)
    [IO.File]::WriteAllText($config, $text)
    Invoke-Sql "CREATE OR REPLACE USER 'gather_app'@'localhost' IDENTIFIED BY '$password'; CREATE OR REPLACE USER 'gather_app'@'127.0.0.1' IDENTIFIED BY '$password'"
}
foreach ($h in 'localhost', '127.0.0.1') {
    # The application can read and write rows, but cannot change or drop tables.
    Invoke-Sql "GRANT SELECT, INSERT, UPDATE, DELETE ON gather.* TO 'gather_app'@'$h'; GRANT ALL ON gather_test.* TO 'gather_app'@'$h'"
}

$tables = Invoke-Sql "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'gather'"
if ([int]$tables -eq 0) { Invoke-Sql "source $schema" 'gather'; 'Tables created.' }
else {
    # A database created by an older version receives the missing columns and tables. Nothing is deleted.
    foreach ($m in Get-ChildItem "$root\database\migrations\*.sql" | Sort-Object Name) {
        Invoke-Sql "source $($m.FullName.Replace('\', '/'))" 'gather'
    }
}

& "$Xampp\php\php.exe" "$root\database\seed.php"
exit $LASTEXITCODE
