#!/usr/bin/env pwsh
# Build script for Xbox Launcher - Windows PowerShell version
# Needs Java 17 and Android SDK (platform 34, build-tools 34.0.0)
# Usage: ./build.ps1  or  ./build.ps1 -AppsFile my-apps.txt

param(
    [string]$AppsFile = "apps.txt"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

# Find Java 17
$javaHome = $env:JAVA_HOME
if (-not $javaHome) {
    $candidates = @(
        "C:\Program Files\Eclipse Adoptium\jdk-17.*",
        "C:\Program Files\Java\jdk-17.*",
        "C:\Program Files\Microsoft\jdk-17.*",
        "$env:USERPROFILE\.jdks\ms-17.*",
        "/opt/homebrew/opt/openjdk@17",
        "/usr/lib/jvm/java-17-openjdk-amd64"
    )
    foreach ($c in $candidates) {
        $matches = Get-ChildItem $c -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($matches) { $javaHome = $matches.FullName; break }
    }
}
if (-not $javaHome) {
    Write-Error "Java 17 not found. Set JAVA_HOME or install Eclipse Temurin / Microsoft Build of OpenJDK 17."
    exit 1
}
Write-Host "Using JAVA_HOME: $javaHome"
$env:PATH = "$javaHome\bin;$env:PATH"

# Find Android SDK
$sdk = $env:ANDROID_HOME ?? $env:ANDROID_SDK_ROOT
if (-not $sdk) {
    $candidates = @(
        "$env:LOCALAPPDATA\Android\Sdk",
        "$env:USERPROFILE\AppData\Local\Android\Sdk",
        "$env:USERPROFILE\Android\Sdk",
        "/opt/homebrew/share/android-commandlinetools",
        "$env:HOME\Library\Android\sdk",
        "$env:HOME\Android\Sdk"
    )
    foreach ($c in $candidates) {
        if (Test-Path "$c\platforms\android-34\android.jar") { $sdk = $c; break }
    }
}
if (-not $sdk) {
    Write-Error "Android SDK not found. Set ANDROID_HOME, and install platforms;android-34 and build-tools;34.0.0 via sdkmanager."
    exit 1
}
Write-Host "Using Android SDK: $sdk"

$bt = "$sdk\build-tools\34.0.0"
$jar = "$sdk\platforms\android-34\android.jar"
if (-not (Test-Path $jar) -or -not (Test-Path $bt)) {
    Write-Error "Android SDK incomplete. Need platforms;android-34 and build-tools;34.0.0"
    exit 1
}

# Clean and create output dirs
Remove-Item -Recurse -Force out -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force out\classes, out\dex, out\gen\com\xbox\launcher | Out-Null

# Generate Apps.java from apps.txt
Write-Host "Generating Apps.java from $AppsFile..."
$appsContent = @"
package com.xbox.launcher;
final class Apps { static final String[] LIST = {
"@
$lines = Get-Content $AppsFile | Where-Object { $_ -and -not $_.TrimStart().StartsWith("#") }
foreach ($line in $lines) {
    $pkg = $line.Trim()
    if ($pkg) { $appsContent += "    `"$pkg`"," + "`n" }
}
$appsContent += @"
}; }
"@
$appsContent | Set-Content -Encoding UTF8 out\gen\com\xbox\launcher\Apps.java

# Compile resources
Write-Host "Compiling resources..."
& "$bt\aapt2.exe" compile --dir res -o out\res.zip

# Link resources
Write-Host "Linking resources..."
& "$bt\aapt2.exe" link -o out\base.apk -I $jar --manifest AndroidManifest.xml --min-sdk-version 21 --target-sdk-version 34 out\res.zip

# Compile Java
Write-Host "Compiling Java..."
$javaFiles = (Get-ChildItem -Recurse src, out\gen -Filter "*.java" | ForEach-Object { $_.FullName }) -join " "
& "$javaHome\bin\javac.exe" -nowarn -Xlint:-options -encoding UTF-8 -source 1.8 -target 1.8 `
    -bootclasspath "$jar;$bt\core-lambda-stubs.jar" -d out\classes $javaFiles

# Convert to dex
Write-Host "Converting to DEX..."
$classFiles = (Get-ChildItem -Recurse out\classes -Filter "*.class" | ForEach-Object { $_.FullName }) -join " "
& "$bt\d8.bat" --min-api 21 --release --lib $jar --output out\dex $classFiles

# Package APK
Write-Host "Packaging APK..."
Copy-Item out\base.apk out\unsigned.apk -Force
$dexFiles = Get-ChildItem out\dex -Filter "*.dex" | ForEach-Object { $_.FullName }
& "powershell.exe" -Command "cd out\dex; & '7z.exe' a -tzip ..\unsigned.apk *.dex" 2>$null
# Fallback: use .NET compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.IO.Compression.ZipFile]::Open(out\unsigned.apk, 'Update').CreateEntryFromFile((Get-ChildItem out\dex\classes.dex).FullName, "classes.dex") | Out-Null

# Align
Write-Host "Aligning APK..."
& "$bt\zipalign.exe" -f 4 out\unsigned.apk out\aligned.apk

# Sign
$ks = "key.jks"
$pass = "xboxlauncher123"
if (-not (Test-Path $ks)) {
    Write-Host "Generating keystore..."
    & "$javaHome\bin\keytool.exe" -genkeypair -keystore $ks -storepass $pass -keypass $pass -alias xboxlauncher `
        -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Xbox Launcher" >$null 2>&1
}
Write-Host "Signing APK..."
& "$bt\apksigner.bat" sign --ks $ks --ks-pass "pass:$pass" --out out\xbox-launcher.apk out\aligned.apk

Write-Host "`n✅ Built out/xbox-launcher.apk"
Write-Host "Install with: adb install -r out/xbox-launcher.apk"