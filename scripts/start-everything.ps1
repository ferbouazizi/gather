# Starts everything needed to use GATHER: server, database, emulator, then the app.
# Used by START-GATHER.cmd. Safe to run again: what is already running is left alone.
# It never installs, resets or deletes anything.
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$adb = "$sdk\platform-tools\adb.exe"

# Returns the id (for example emulator-5554) of the running "gather" emulator, or nothing.
function Get-GatherEmulator {
    foreach ($line in (& $adb devices)) {
        if ($line -match '^(emulator-\d+)\s+device') {
            $id = $Matches[1]
            if ((& $adb -s $id emu avd name | Select-Object -First 1) -eq 'gather') { return $id }
        }
    }
}

try {
    '[1/3] Server and database'
    & "$PSScriptRoot\start-gather.ps1"

    '[2/3] Android emulator'
    $running = Get-CimInstance Win32_Process -Filter "Name LIKE 'qemu-system%'" | Where-Object { $_.CommandLine -match '-avd\s+"?gather\b' }
    if ($running) {
        'The emulator is already open: not starting a second one.'
    } else {
        Start-Process "$sdk\emulator\emulator.exe" -ArgumentList '-avd', 'gather' -ErrorAction Stop
        'Starting the emulator. This can take a few minutes. If another black window appears, leave it open.'
    }
    $id = $null
    foreach ($i in 1..150) {
        $id = Get-GatherEmulator
        if ($id -and (& $adb -s $id shell getprop sys.boot_completed) -eq '1') { break }
        $id = $null
        Start-Sleep -Seconds 2
    }
    if (-not $id) { throw 'The emulator is not ready after 5 minutes. Close it, then double-click START-GATHER again.' }
    'The emulator is ready.'

    '[3/3] GATHER app'
    # Optional address http://127.0.0.1:8080 (see README); this link is lost when the emulator restarts.
    & $adb -s $id reverse tcp:8080 tcp:80 | Out-Null
    if (-not (& $adb -s $id shell pm list packages com.gather.app | Where-Object { $_ -eq 'package:com.gather.app' })) {
        'GATHER is not installed on the emulator. Double-click OPEN-ANDROID-STUDIO, then press the green Run arrow.'
    } elseif ((& $adb -s $id shell dumpsys activity activities) -match 'ResumedActivity.*com\.gather\.app/') {
        'GATHER is already open on the emulator.'
    } else {
        & $adb -s $id shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n com.gather.app/.ui.WelcomeActivity | Out-Null
        'GATHER is opening on the emulator.'
    }
    ''
    'DONE. Account: feriel@demo.gather.app   Password: Gather2026'
} catch {
    ''
    "PROBLEM: $($_.Exception.Message)"
    exit 1
}
