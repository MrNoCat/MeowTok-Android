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
    Write-Host "Downloading latest JingMatrix LSPatch CLI (release.jar)..."
    $rel = Invoke-RestMethod "https://api.github.com/repos/JingMatrix/LSPatch/releases/latest"
    $asset = $rel.assets | Where-Object { $_.name -like "*-release.jar" } | Select-Object -First 1
    if (-not $asset) { $asset = $rel.assets | Where-Object { $_.name -like "*.jar" } | Select-Object -First 1 }
    Invoke-WebRequest -Uri $asset.browser_download_url -OutFile $jar
}

Write-Host "Patching $TikTokApk with $ModuleApk..."
$tmp = Join-Path $env:TEMP ("meowtok_patch_" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Force -Path $tmp | Out-Null
java -Xmx4g -jar $jar $TikTokApk -m $ModuleApk -l 2 -o $tmp -f

$patched = Get-ChildItem "$tmp\*.apk" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$final = "dist\MeowTok-1.0.1.apk"
Move-Item -Force $patched.FullName $final
Remove-Item -Recurse -Force $tmp
Write-Host "Done! Standalone patched APK: $final"
