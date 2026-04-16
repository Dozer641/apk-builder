param(
    [switch]$Release
)

$ErrorActionPreference = 'Stop'

function Write-Step($msg) {
    Write-Host "`n=== $msg ===" -ForegroundColor Cyan
}

function Fail($msg) {
    Write-Host "`nERROR: $msg" -ForegroundColor Red
    exit 1
}

$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjectDir

Write-Step "MAX Notify Forwarder APK build"
Write-Host "Project: $ProjectDir"

# 1) Detect Java 17+
Write-Step "Checking Java"
$javaCmd = $null
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin/java.exe'))) {
    $javaCmd = (Join-Path $env:JAVA_HOME 'bin/java.exe')
} else {
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) { $javaCmd = $cmd.Source }
}
if (-not $javaCmd) {
    Fail "Java not found. Install Android Studio or JDK 17+, then run again."
}
$javaVersionOutput = & $javaCmd -version 2>&1 | Out-String
Write-Host $javaVersionOutput

# 2) Detect Android SDK
Write-Step "Checking Android SDK"
$candidateSdkPaths = @(
    $env:ANDROID_SDK_ROOT,
    $env:ANDROID_HOME,
    (Join-Path $env:LOCALAPPDATA 'Android\Sdk'),
    (Join-Path $env:USERPROFILE 'AppData\Local\Android\Sdk')
) | Where-Object { $_ -and $_.Trim() -ne '' } | Select-Object -Unique

$sdkDir = $null
foreach ($path in $candidateSdkPaths) {
    if (Test-Path $path) {
        $sdkDir = $path
        break
    }
}
if (-not $sdkDir) {
    Fail "Android SDK not found. Install Android Studio with Android SDK first."
}
Write-Host "Android SDK: $sdkDir"

# 3) Write local.properties
Write-Step "Writing local.properties"
$escapedSdk = $sdkDir.Replace('\\', '\\\\').Replace(':', '\:')
Set-Content -Path (Join-Path $ProjectDir 'local.properties') -Value "sdk.dir=$escapedSdk" -Encoding ASCII

# 4) Prepare Gradle
Write-Step "Preparing Gradle"
$gradleVersion = '8.9'
$toolsDir = Join-Path $ProjectDir '.tools'
$gradleHome = Join-Path $toolsDir "gradle-$gradleVersion"
$gradleBat = Join-Path $gradleHome 'bin\gradle.bat'
if (-not (Test-Path $gradleBat)) {
    New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null
    $zipPath = Join-Path $toolsDir "gradle-$gradleVersion-bin.zip"
    $url = "https://services.gradle.org/distributions/gradle-$gradleVersion-bin.zip"
    Write-Host "Downloading Gradle $gradleVersion from $url"
    Invoke-WebRequest -Uri $url -OutFile $zipPath
    Write-Host "Extracting Gradle..."
    Expand-Archive -Path $zipPath -DestinationPath $toolsDir -Force
}
if (-not (Test-Path $gradleBat)) {
    Fail "Failed to prepare Gradle."
}

# 5) Build APK
$task = if ($Release) { ':app:assembleRelease' } else { ':app:assembleDebug' }
Write-Step "Running Gradle task $task"
& $gradleBat --no-daemon $task
if ($LASTEXITCODE -ne 0) {
    Fail "Gradle build failed. See output above."
}

# 6) Show output path
Write-Step "Done"
if ($Release) {
    $apkPath = Join-Path $ProjectDir 'app\build\outputs\apk\release\app-release.apk'
} else {
    $apkPath = Join-Path $ProjectDir 'app\build\outputs\apk\debug\app-debug.apk'
}
if (Test-Path $apkPath) {
    Write-Host "APK built successfully:" -ForegroundColor Green
    Write-Host $apkPath -ForegroundColor Green
    explorer.exe /select, $apkPath | Out-Null
} else {
    Write-Host "Build finished, but APK file was not found at expected path:" -ForegroundColor Yellow
    Write-Host $apkPath -ForegroundColor Yellow
}
