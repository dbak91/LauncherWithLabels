[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$signing = Join-Path $root 'release-signing'
$keystore = Join-Path $signing 'launcherwithlabels-release.p12'
$passwordFile = Join-Path $signing 'password.dpapi'
if (!(Test-Path $keystore) -or !(Test-Path $passwordFile)) {
    throw 'Signing files are missing. Run Initialize-ReleaseSigning.ps1 first.'
}
$secure = ConvertTo-SecureString ((Get-Content -LiteralPath $passwordFile -Raw).Trim())
$pointer = [IntPtr]::Zero
$previous = $env:LAUNCHERWITHLABELS_SIGNING_PASSWORD
$output = Join-Path $root 'artifacts\android-arm64'
try {
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    $env:LAUNCHERWITHLABELS_SIGNING_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    Push-Location $root
    & .\gradlew.bat :app:assembleFossRelease --no-daemon
    Pop-Location
    if ($LASTEXITCODE -ne 0) { throw 'Gradle assembleFossRelease failed.' }

    $apk = Get-ChildItem (Join-Path $root 'app\build\outputs\apk\foss\release') -Filter '*-foss-release.apk' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (!$apk) { throw 'Expected signed FOSS release APK is missing.' }
    New-Item -ItemType Directory -Path $output -Force | Out-Null
    $destination = Join-Path $output 'LauncherWithLabels-Signed.apk'
    Copy-Item -LiteralPath $apk.FullName -Destination $destination -Force
    $hash = (Get-FileHash $destination -Algorithm SHA256).Hash
    "$hash  LauncherWithLabels-Signed.apk" | Set-Content (Join-Path $output 'LauncherWithLabels-Signed.apk.sha256') -Encoding ASCII
    $sizeMb = [Math]::Round((Get-Item $destination).Length / 1MB, 2)
    Write-Output "Sideload APK: $destination ($sizeMb MB)"
    Write-Output "SHA256: $hash"
} finally {
    $env:LAUNCHERWITHLABELS_SIGNING_PASSWORD = $previous
    if ($pointer -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
    $secure.Dispose()
}
