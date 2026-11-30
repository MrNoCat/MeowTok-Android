# MeowTok Android APK Repacker for Windows (by @m3owmeres)
# Usage: .\build\repack.ps1 -TikTokApk "C:\path\to\TikTok.apk"
param(
    [Parameter(Mandatory = $true)][string]$TikTokApk,
    [string]$ModuleApk = "app\build\outputs\apk\release\app-release.apk"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path "dist" | Out-Null

if (-not (Test-Path $ModuleApk)) {
    Write-Host "Building MeowTok module APK..."
    gradle assembleRelease
}

$jar = Join-Path $env:TEMP "lspatch-cli.jar"
if (-not (Test-Path $jar)) {
    Write-Host "Downloading latest LSPatch CLI..."
    $rel = Invoke-RestMethod "https://api.github.com/repos/JingMatrix/LSPatch/releases/latest"
    $asset = $rel.assets | Where-Object { $_.name -like "*.jar" } | Select-Object -First 1
    Invoke-WebRequest -Uri $asset.browser_download_url -OutFile $jar
}

Write-Host "Patching $TikTokApk with $ModuleApk..."
java -jar $jar $TikTokApk -m $ModuleApk -o "dist" -f --v2

$patched = Get-ChildItem "dist\*-lspatched.apk" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$final = "dist\MeowTok-1.0.0.apk"
Move-Item -Force $patched.FullName $final
Write-Host "Done! Standalone patched APK: $final"
