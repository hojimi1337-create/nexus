$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjectRoot
$LocalGradle = Join-Path $HOME 'Desktop\gradle-9.9.4\bin\gradle.bat'
if (Test-Path $LocalGradle) { $GradleCommand = $LocalGradle }
else {
    $Gradle = Get-Command gradle -ErrorAction SilentlyContinue
    if (-not $Gradle) { throw 'Gradle was not found. Install Gradle or place it at Desktop\gradle-9.9.4.' }
    $GradleCommand = $Gradle.Source
}
& $GradleCommand --no-daemon clean build
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }
$Jar = Get-ChildItem (Join-Path $ProjectRoot 'build\libs') -Filter 'nexus-client-*.jar' | Where-Object { $_.Name -notmatch 'sources|dev' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $Jar) { throw 'Build finished, but the remapped mod JAR was not found.' }
Write-Host "NEXUS build completed: $($Jar.FullName)" -ForegroundColor Green
