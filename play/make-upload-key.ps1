# Creates the Google Play upload key for MY-JOURNAL Android and writes keystore.properties.
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File play\make-upload-key.ps1
# Keep upload-key.jks and the password somewhere safe (a password manager plus a backup copy).
# Both files are gitignored, so they never go to GitHub.

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$jks = Join-Path $root 'upload-key.jks'
$props = Join-Path $root 'keystore.properties'

if (Test-Path $jks) { Write-Host "upload-key.jks already exists. Delete it first if you really want a new key."; exit 1 }

$keytool = $null
if ($env:JAVA_HOME) { $keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe' }
if (-not $keytool -or -not (Test-Path $keytool)) {
    $candidates = @(
        "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe",
        (Join-Path $root '..\BulkSms\.tools\jdk-17.0.20+8\bin\keytool.exe')
    )
    $keytool = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
}
if (-not $keytool) { $keytool = (Get-Command keytool -ErrorAction SilentlyContinue).Source }
if (-not $keytool) { Write-Host "keytool not found. Install JDK 17 or Android Studio, or set JAVA_HOME."; exit 1 }

$sec = Read-Host 'Choose a password for the upload key (at least 8 characters)' -AsSecureString
$sec2 = Read-Host 'Type it again' -AsSecureString
$pw = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
$pw2 = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec2))
if ($pw -ne $pw2) { Write-Host 'Passwords do not match.'; exit 1 }
if ($pw.Length -lt 8) { Write-Host 'Use at least 8 characters.'; exit 1 }
if ($pw -match '[\\\r\n]') { Write-Host 'Please avoid backslashes in the password.'; exit 1 }

$name = Read-Host 'Your name or developer name (goes in the certificate)'
if (-not $name) { $name = 'MY-JOURNAL Android' }

& $keytool -genkeypair -v -keystore $jks -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 10000 `
    -storepass $pw -keypass $pw -dname "CN=$name"
if ($LASTEXITCODE -ne 0) { Write-Host 'keytool failed.'; exit 1 }

@"
storeFile=upload-key.jks
storePassword=$pw
keyAlias=upload
keyPassword=$pw
"@ | Set-Content -Path $props -Encoding ASCII

Write-Host ''
Write-Host "Done. Created $jks and keystore.properties."
Write-Host 'Back up upload-key.jks and remember the password. Then build with: .\gradlew.bat bundleRelease'
