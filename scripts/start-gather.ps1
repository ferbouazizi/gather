# Starts the GATHER server (Apache + MariaDB from XAMPP) and checks that it answers.
# Right-click > Run with PowerShell, or:  powershell -ExecutionPolicy Bypass -File scripts\start-gather.ps1
#   -Emulator : also starts the Android emulator
param([switch]$Emulator, [string]$Xampp = 'C:\xampp')
$ErrorActionPreference = 'Stop'

function Get-Owner([int]$port) {
    $c = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($c) { (Get-Process -Id $c.OwningProcess).ProcessName }
}

function Start-Server([int]$port, [string]$name, [string]$exe, [string[]]$arguments, [string]$folder) {
    $owner = Get-Owner $port
    if ($owner -eq $name) { "$name is already running (port $port)."; return }
    if ($owner) { throw "Port $port is used by '$owner'. Close that program, then start GATHER again." }
    Start-Process -FilePath $exe -ArgumentList $arguments -WorkingDirectory $folder -WindowStyle Hidden
    foreach ($i in 1..60) { if (Get-Owner $port) { "$name started (port $port)."; return }; Start-Sleep -Milliseconds 500 }
    throw "$name did not start. Look at the log files in $Xampp."
}

Start-Server 3306 'mysqld' "$Xampp\mysql\bin\mysqld.exe" @("--defaults-file=$Xampp\mysql\bin\my.ini", '--standalone') $Xampp
Start-Server 80 'httpd' "$Xampp\apache\bin\httpd.exe" @('-d', "$Xampp\apache") $Xampp

try {
    $r = Invoke-RestMethod 'http://127.0.0.1/gather/api/health.php' -TimeoutSec 20
    if ($r.success -eq 1) { 'GATHER server is ready:  http://127.0.0.1/gather/api/health.php' }
} catch {
    Write-Warning "The server started but GATHER does not answer. Run scripts\setup-database.ps1 once. ($($_.Exception.Message))"
}

if ($Emulator) {
    Start-Process "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -ArgumentList '-avd', 'gather' -WindowStyle Hidden
    'Emulator starting...'
}
