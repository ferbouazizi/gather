# Runs every automated test of GATHER and prints a summary.
#   1. PHP API tests        (needs MariaDB)
#   2. Java unit tests      (no phone needed)
#   3. Tests on the emulator (needs a started emulator; skipped if there is none)
# Only the database "gather_test" is used. The demo data is never touched.
# Note: at the end Android removes the app from the emulator. Install it again with Run in Android Studio.
param([string]$Xampp = 'C:\xampp')
$root = Split-Path $PSScriptRoot
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\android-studio\jbr"
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$php = "$Xampp\php\php.exe"
$result = [ordered]@{}

function Set-Animations([int]$scale) { # off during the tests: they are more reliable
    foreach ($a in 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale') {
        & $adb shell settings put global $a $scale
    }
}

& $php "$root\backend\tests\run_tests.php"
$result['PHP API'] = $LASTEXITCODE -eq 0

Push-Location "$root\android"
& .\gradlew.bat testDebugUnitTest --console=plain -q
$result['Java unit'] = $LASTEXITCODE -eq 0

if ((& $adb devices) -match "device$") {
    # A second server, connected to the test database, for the emulator (10.0.2.2:8099)
    $env:GATHER_DB = 'gather_test'
    $env:PHP_CLI_SERVER_WORKERS = $null
    $server = Start-Process $php -ArgumentList '-S', '127.0.0.1:8099', '-t', "`"$root\backend\public`"" -WindowStyle Hidden -PassThru
    $env:GATHER_DB = $null
    Set-Animations 0
    try {
        & .\gradlew.bat connectedDebugAndroidTest --console=plain -q
        $result['Emulator'] = $LASTEXITCODE -eq 0
    } finally { Stop-Process -Id $server.Id; Set-Animations 1 }
} else { 'No emulator is started: emulator tests skipped.' }
Pop-Location

"`n----- SUMMARY -----"
$result.GetEnumerator() | ForEach-Object { '{0,-12} {1}' -f $_.Key, $(if ($_.Value) { 'PASSED' } else { 'FAILED' }) }
if ($result.Values -contains $false) { exit 1 }
