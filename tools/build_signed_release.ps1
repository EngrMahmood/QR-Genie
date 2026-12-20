# Builds the signed release AAB. Passwords are typed at the prompt and never saved to disk.
param(
    [string]$KeyStore = "$env:USERPROFILE\OneDrive\Android Soft\QR Genie\new\QR"
)

$root = Split-Path $PSScriptRoot -Parent
# SHA1 of the upload certificate that signed 1.0.9
$expectedSha1 = '14:E3:1A:A9:6F:37:9E:11:68:00:B7:21:43:33:51:D8:D2:4B:43:79'

if (-not (Test-Path -LiteralPath $KeyStore)) { Write-Host "Key file not found: $KeyStore"; exit 1 }
Write-Host "Key file: $KeyStore"

$alias = Read-Host 'Key alias'
$storePass = Read-Host 'Key store password' -AsSecureString
$keyPass = Read-Host 'Key password (press Enter if same as key store)' -AsSecureString
if ($keyPass.Length -eq 0) { $keyPass = $storePass }

New-Item -ItemType Directory -Force 'D:\tmp_uds' | Out-Null
$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=D:\tmp_uds'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

try {
    $env:KEYSTORE_FILE = $KeyStore
    $env:KEY_ALIAS = $alias
    $env:KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new('', $storePass).Password
    $env:KEY_PASSWORD = [System.Net.NetworkCredential]::new('', $keyPass).Password
    Push-Location $root
    & .\gradlew.bat :app:bundleRelease --no-daemon --console=plain
    $buildExit = $LASTEXITCODE
    Pop-Location
} finally {
    Remove-Item Env:KEYSTORE_FILE, Env:KEY_ALIAS, Env:KEYSTORE_PASSWORD, Env:KEY_PASSWORD -ErrorAction SilentlyContinue
}
if ($buildExit -ne 0) { Write-Host 'BUILD FAILED'; exit $buildExit }

$aab = Join-Path $root 'app\build\outputs\bundle\release\app-release.aab'
$cert = & keytool -printcert -jarfile $aab | Out-String
if (-not $cert.Contains($expectedSha1)) {
    Write-Host 'WRONG KEY: this bundle is not signed with the 1.0.9 upload certificate. Do not upload it.'
    exit 1
}
$out = Join-Path $root 'app\release\app-release_1.0.12.aab'
Copy-Item -LiteralPath $aab -Destination $out -Force
Write-Host "SIGNED AND VERIFIED: $out"
