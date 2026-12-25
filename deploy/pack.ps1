# Build jar + web static into deploy/dist
$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
if (-not $Root) { $Root = (Resolve-Path "$PSScriptRoot\..").Path }
$Dist = Join-Path $Root "deploy\dist"
$Web = Join-Path $Root "web"
$Server = Join-Path $Root "server"

if (-not $env:JAVA_HOME -or -not (Test-Path $env:JAVA_HOME)) {
  $guess = "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
  if (Test-Path $guess) { $env:JAVA_HOME = $guess }
}
$jdk21 = "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
if (Test-Path $jdk21) { $env:JAVA_HOME = $jdk21 }
if ($env:JAVA_HOME) {
  $env:Path = "$env:JAVA_HOME\bin;" + $env:Path
}
Write-Host "==> JAVA_HOME=$env:JAVA_HOME"
& java -version

Write-Host "==> build web"
Set-Location $Web
if (-not (Test-Path "node_modules")) { npm install }
npm run build
$static = Join-Path $Server "src\main\resources\static"
if (Test-Path $static) { Remove-Item $static -Recurse -Force }
New-Item -ItemType Directory -Path $static | Out-Null
Copy-Item -Path (Join-Path $Web "dist\*") -Destination $static -Recurse -Force

Write-Host "==> build server jar"
Set-Location $Server
$parentTools = Join-Path (Split-Path $Root -Parent) "license-saas\.tools\apache-maven-3.9.6\bin\mvn.cmd"
$mvn = @(
  $parentTools,
  (Join-Path $Root ".tools\apache-maven-3.9.6\bin\mvn.cmd"),
  "mvn.cmd",
  "mvn"
) | Where-Object { $_ -eq "mvn" -or $_ -eq "mvn.cmd" -or (Test-Path $_) } | Select-Object -First 1
& $mvn -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "mvn package failed" }

Write-Host "==> assemble dist"
if (Test-Path $Dist) { Remove-Item $Dist -Recurse -Force }
New-Item -ItemType Directory -Path $Dist | Out-Null
Copy-Item (Join-Path $Server "target\tech-blog-server-1.0.0.jar") $Dist
$envFile = Join-Path $Root ".env"
if (-not (Test-Path $envFile)) { $envFile = Join-Path $Root "deploy\.env.example" }
Copy-Item $envFile (Join-Path $Dist ".env")
Copy-Item (Join-Path $Root "deploy\start.sh") $Dist
Copy-Item (Join-Path $Root "deploy\gen-logs.sh") $Dist
Write-Host "OK -> $Dist"
Get-ChildItem $Dist
