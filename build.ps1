$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjectRoot

$Archive = Join-Path $ProjectRoot 'nexus-client-source-0.3.0.zip'
if (-not (Test-Path $Archive)) { throw "Source archive not found: $Archive" }

$SourceRoot = Join-Path $ProjectRoot '.nexus-build-src'
if (Test-Path $SourceRoot) { Remove-Item $SourceRoot -Recurse -Force }
New-Item -ItemType Directory -Force $SourceRoot | Out-Null
Expand-Archive -LiteralPath $Archive -DestinationPath $SourceRoot -Force

$LocalGradle = Join-Path $HOME 'Desktop\gradle-9.9.4\bin\gradle.bat'
if (Test-Path $LocalGradle) {
    $GradleCommand = $LocalGradle
} else {
    $Gradle = Get-Command gradle -ErrorAction SilentlyContinue
    if (-not $Gradle) { throw 'Gradle 9.9.4 was not found. Place it at Desktop\gradle-9.9.4 or add Gradle to PATH.' }
    $GradleCommand = $Gradle.Source
}

& $GradleCommand --no-daemon -p $SourceRoot clean build
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }

$Jar = Get-ChildItem (Join-Path $SourceRoot 'build\libs') -Filter 'nexus-client-*.jar' |
    Where-Object { $_.Name -notmatch 'sources|dev' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if (-not $Jar) { throw 'Build finished, but the remapped mod JAR was not found.' }

$Dist = Join-Path $ProjectRoot 'dist'
New-Item -ItemType Directory -Force $Dist | Out-Null
$Destination = Join-Path $Dist $Jar.Name
Copy-Item -LiteralPath $Jar.FullName -Destination $Destination -Force
Write-Host "NEXUS build completed: $Destination" -ForegroundColor Green
