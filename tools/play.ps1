# Put Feed My Fly on screen with one command, on Windows.
#
#   pwsh -NoProfile -ExecutionPolicy Bypass -File tools\play.ps1        (PowerShell 7)
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools\play.ps1  (Windows PowerShell)
#
# -NoProfile matters: a prompt theme or a profile that sets
# $PSNativeCommandUseErrorActionPreference changes how this script sees adb.
#
# It uses a plugged-in phone if there is one, otherwise it sets up a throwaway
# Android emulator (no Android Studio needed) and installs the latest published
# APK into it.
#
# Everything it downloads goes under %LOCALAPPDATA%\FeedMyFly, so deleting that
# folder undoes the whole thing.

#Requires -Version 5.1
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

# PowerShell 7.4 and newer turn a non-zero exit code from a native program into a
# thrown error when ErrorActionPreference is Stop. adb, sdkmanager and avdmanager
# all exit non-zero in situations this script handles itself, so turn that off and
# keep checking exit codes by hand.
if (Test-Path variable:PSNativeCommandUseErrorActionPreference) {
    $PSNativeCommandUseErrorActionPreference = $false
}

$Repo    = 'EliseyRotar/FeedMyFly'
$ApkName = 'app-sideload-release.apk'
$AvdName = 'feedmyfly'
$ApiLevel = 34
$Abi = 'x86_64'

$HomeDir = if ($env:FEEDMYFLY_HOME) { $env:FEEDMYFLY_HOME } else { Join-Path $env:LOCALAPPDATA 'FeedMyFly' }
$Sdk     = if ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $HomeDir 'android-sdk' }

function Say  { param([string]$m) Write-Host "`n==> $m" -ForegroundColor Cyan }
function Die  { param([string]$m) Write-Host "`nx $m" -ForegroundColor Red; exit 1 }

# ---------------------------------------------------------------- prerequisites

$javaOk = $false
if (Get-Command java -ErrorAction SilentlyContinue) {
    # Ask for the property rather than parsing "java -version": JAVA_TOOL_OPTIONS
    # makes the JVM print noise above it.
    $props = (& java -XshowSettings:properties -version 2>&1) | Out-String
    if ($props -match 'java\.specification\.version = (\d+)') {
        $javaOk = [int]$Matches[1] -ge 17
    }
}
if (-not $javaOk) {
    Die @"
Java 17 or newer is needed for the Android tools. Install it with either of:

  winget install EclipseAdoptium.Temurin.17.JDK
  choco install temurin17jdk

then open a NEW terminal (so PATH is picked up) and run this script again.
"@
}

New-Item -ItemType Directory -Force -Path $HomeDir | Out-Null

# ------------------------------------------------------------- the SDK itself

$CmdlineBin = Join-Path $Sdk 'cmdline-tools\latest\bin'
$SdkManager = Join-Path $CmdlineBin 'sdkmanager.bat'
$AvdManager = Join-Path $CmdlineBin 'avdmanager.bat'

if (-not (Test-Path $SdkManager)) {
    Say "Installing the Android command-line tools into $Sdk"
    $zip = Join-Path $HomeDir 'cmdline-tools.zip'
    $url = 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip'
    Invoke-WebRequest -Uri $url -OutFile $zip -UseBasicParsing
    $toolsRoot = Join-Path $Sdk 'cmdline-tools'
    New-Item -ItemType Directory -Force -Path $toolsRoot | Out-Null
    Remove-Item -Recurse -Force (Join-Path $toolsRoot 'latest'), (Join-Path $toolsRoot 'cmdline-tools') -ErrorAction SilentlyContinue
    Expand-Archive -Path $zip -DestinationPath $toolsRoot -Force
    Move-Item (Join-Path $toolsRoot 'cmdline-tools') (Join-Path $toolsRoot 'latest')
    Remove-Item $zip -Force
}

$env:ANDROID_SDK_ROOT = $Sdk
$env:ANDROID_HOME     = $Sdk
$Adb   = Join-Path $Sdk 'platform-tools\adb.exe'
$Image = "system-images;android-$ApiLevel;google_apis_playstore;$Abi"

if (-not (Test-Path $Adb)) {
    Say 'Installing platform-tools (this is the one-off download)'
    & $SdkManager --licenses 2>&1 | Out-Null
    & $SdkManager --install 'platform-tools' | Out-Null
}

# --------------------------------------------------------------- get the APK

Say 'Fetching the latest Feed My Fly release'
$Apk = Join-Path $HomeDir $ApkName
try {
    Invoke-WebRequest -Uri "https://github.com/$Repo/releases/latest/download/$ApkName" -OutFile $Apk -UseBasicParsing
} catch {
    Die @"
No published release to download yet.

  Someone with push access creates one with a single tag:

      git tag v2.1.0 && git push origin v2.1.0

  GitHub Actions then builds the APK and attaches it, together with the
  update.json this app reads to keep itself current. It takes a few minutes.
  Watch it at https://github.com/$Repo/actions

  Then run this script again.
"@
}

# A download that landed on an error page would be a few hundred bytes.
$size = (Get-Item $Apk).Length
if ($size -lt 1000000) { Die "The downloaded file is only $size bytes, so it is not the APK." }
Say ("Got {0} MB" -f [math]::Round($size / 1MB))

# ------------------------------------------------- a phone, or else an emulator

& $Adb start-server 2>&1 | Out-Null
$device = (& $Adb devices) |
    Select-Object -Skip 1 |
    Where-Object { $_ -match '^\S+\s+device\s*$' } |
    Select-Object -First 1

if ($device) {
    Say "Using the device already connected ($(($device -split '\s+')[0]))"
} else {
    Say 'No phone plugged in, so bringing up the emulator'

    $Emulator = Join-Path $Sdk 'emulator\emulator.exe'
    if (-not (Test-Path $Emulator)) {
        Say "Installing the emulator and an Android $ApiLevel image (~1.5 GB, once)"
        & $SdkManager --licenses 2>&1 | Out-Null
        & $SdkManager --install 'emulator' "platforms;android-$ApiLevel" $Image
    }

    $avds = & $AvdManager list avd 2>&1 | Out-String
    if ($avds -notmatch "Name: $AvdName") {
        Say "Creating the '$AvdName' virtual phone"
        'no' | & $AvdManager create avd --name $AvdName --package $Image --device 'pixel_6' --force
    }

    # On an AMD processor the emulator needs the Windows Hypervisor Platform, or
    # else Google's own driver. Without one it either refuses to start or crawls,
    # and the error it prints on its own is not much help.
    $accel = (& $Emulator -accel-check 2>&1) | Out-String
    if ($LASTEXITCODE -ne 0) {
        Write-Host $accel
        Die @"
The emulator has no hardware acceleration, so it would be unusably slow.

On an AMD processor, turn on the Windows Hypervisor Platform. In an
Administrator PowerShell:

    Enable-WindowsOptionalFeature -Online -FeatureName HypervisorPlatform -All
    Enable-WindowsOptionalFeature -Online -FeatureName VirtualMachinePlatform -All

Reboot, then run this script again. If virtualisation ("SVM Mode" on AMD) is
switched off in your BIOS, turn it on there too.

If you would rather not enable Hyper-V, install Google's driver instead:

    & "$SdkManager" --install "extras;google;Android_Emulator_Hypervisor_Driver"

and then run the silent_install.bat it puts under
$Sdk\extras\google\Android_Emulator_Hypervisor_Driver as Administrator.

Simplest of all: plug an Android phone in over USB with USB debugging on,
and run this script again. It will use the phone and skip the emulator.
"@
    }
    Say "Acceleration: $($accel.Trim())"

    Say 'Starting the emulator (first boot takes a minute or two)'
    Start-Process -FilePath $Emulator `
        -ArgumentList '-avd', $AvdName, '-no-snapshot-save', '-no-boot-anim' `
        -RedirectStandardOutput (Join-Path $HomeDir 'emulator.log') `
        -RedirectStandardError  (Join-Path $HomeDir 'emulator.err.log') `
        -WindowStyle Minimized

    Say 'Waiting for Android to finish booting'
    & $Adb wait-for-device
    $booted = $false
    foreach ($i in 1..180) {
        $p = (& $Adb shell getprop sys.boot_completed 2>$null) -replace '\s', ''
        if ($p -eq '1') { $booted = $true; break }
        Start-Sleep -Seconds 2
    }
    if (-not $booted) { Die "The emulator did not finish booting. See $HomeDir\emulator.log" }
}

# ------------------------------------------------------------ install and run

Say 'Installing Feed My Fly'
$log = (& $Adb install -r $Apk 2>&1) | Out-String
Write-Host $log
if ($log -notmatch 'Success') {
    if ($log -match 'INSTALL_FAILED_UPDATE_INCOMPATIBLE') {
        # A copy built from a different key is already there, so it has to go first.
        # The fly inside it goes with it; there is no way to keep it across keys.
        Say 'An older copy was signed with a different key. Removing it and retrying.'
        & $Adb uninstall com.feedmyfly 2>&1 | Out-Null
        $log = (& $Adb install $Apk 2>&1) | Out-String
        if ($log -notmatch 'Success') { Die "Install failed:`n$log" }
    } else {
        Die "Install failed:`n$log"
    }
}

Say 'Letting the app install its own updates from now on'
& $Adb shell appops set com.feedmyfly REQUEST_INSTALL_PACKAGES allow 2>&1 | Out-Null

Say 'Starting it'
& $Adb shell am start -n com.feedmyfly/.MainActivity | Out-Null

Write-Host @"

  Feed My Fly is running.

  From here on it updates itself: every time you open it, it looks at
  https://github.com/$Repo/releases/latest and offers you anything newer.

  Run this script again only if you ever uninstall it.
"@
