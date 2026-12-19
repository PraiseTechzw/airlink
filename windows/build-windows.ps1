param(
  [string]$Jar = "..\linux-desktop\dist\airlink-desktop.jar",
  [switch]$Msi
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$jarPath = Resolve-Path (Join-Path $root $Jar)
$dist = Join-Path $root "dist"
New-Item -ItemType Directory -Force -Path $dist | Out-Null
Copy-Item $jarPath (Join-Path $dist "airlink-desktop.jar") -Force

$jpackage = "jpackage"
if ($env:JAVA_HOME) {
  $candidate = Join-Path $env:JAVA_HOME "bin\jpackage.exe"
  if (Test-Path $candidate) { $jpackage = $candidate }
}

$common = @(
  "--name", "AirLink",
  "--input", $dist,
  "--main-jar", "airlink-desktop.jar",
  "--main-class", "AirLinkDesktopGuiKt",
  "--dest", $dist,
  "--app-version", "1.0.0",
  "--vendor", "AirLink Project",
  "--description", "Offline encrypted file and folder sharing",
  "--copyright", "Copyright (c) 2026 AirLink Project"
)

Write-Host "Building AirLink.exe with jpackage..."
& $jpackage @common --type exe --win-menu --win-shortcut
if ($LASTEXITCODE -ne 0) { throw "jpackage exe build failed" }

if ($Msi) {
  Write-Host "Building AirLink.msi with jpackage..."
  & $jpackage @common --type msi --win-menu --win-shortcut
  if ($LASTEXITCODE -ne 0) { throw "jpackage msi build failed" }
}

Write-Host "Done. Output is in $dist"
