<#
  MineFantasy Reforged verification script: one run per milestone checkpoint; results in
  verification\<stamp>\summary.md (git-ignored) with every log next to it. Nothing is pushed or published.

  Checks (docs/TEST_MATRIX.md IDs)
    V0-jdk     JAVA_HOME = a JDK 17; no org.gradle.java.home in gradle.properties
    S-*        offline checks: tools/check_assets.py, audit_integration.py, preflight.py; inventory regenerated and
               compared with the committed audit/inventory/port.csv
    V1         fresh clone of the COMMITTED HEAD in %TEMP%, `gradlew clean build releaseArtifacts`
               (build runs verifyReleaseJar and licenseHeaderCheck)
    R-release  build/release has the jar, the sources jar, SHA256SUMS and SHA512SUMS
    R-repro    `gradlew clean releaseArtifacts` a second time: both SHA256SUMS identical (reproducible archives)
    S-boundary tools/audit_classes.py on the clone's compiled classes
  Later milestones add GameTests (V2), dedicated server (V3), client (V4), integrations (V5) and datapacks (D-*).

  Usage (from the repository folder; commit first: V1 builds the committed state):
    powershell -ExecutionPolicy Bypass -File tools\verify\verify-mfr.ps1 [-JavaHome <JDK 17>] [-KeepClone]
#>
param(
  [string] $JavaHome = (Join-Path $PSScriptRoot '..\..\..\jdk-17-dev'),
  [switch] $KeepClone
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$out = Join-Path $repo "verification\$stamp"
New-Item -ItemType Directory -Force -Path $out | Out-Null
$results = New-Object System.Collections.Generic.List[object]
$facts = [ordered]@{}

function Write-Log([string] $text, [string] $color = 'Gray') {
  Write-Host $text -ForegroundColor $color
  Add-Content -Path (Join-Path $out 'console.log') -Value $text -Encoding UTF8
}
function Add-Result([string] $id, [string] $status, [string] $detail) {
  $results.Add([pscustomobject]@{ Id = $id; Status = $status; Detail = $detail })
  $c = 'Green'; if ($status -eq 'FAIL') { $c = 'Red' } elseif ($status -ne 'PASS') { $c = 'Yellow' }
  Write-Log "[$id] $status - $detail" $c
}
# runs a program with stdout/stderr redirected to files; returns the exit code
function Invoke-Logged([string] $exe, [string] $argLine, [string] $workDir, [string] $logName) {
  $log = Join-Path $out $logName
  $p = Start-Process -FilePath $exe -ArgumentList $argLine -WorkingDirectory $workDir -NoNewWindow -Wait -PassThru `
    -RedirectStandardOutput $log -RedirectStandardError "$log.err"
  return $p.ExitCode
}
function Get-LastLine([string] $logName) {
  $log = Join-Path $out $logName
  if (Test-Path $log) { $l = @(Get-Content $log | Where-Object { $_.Trim() }); if ($l.Count) { return $l[-1] } }
  return ''
}

$gitExe = (Get-Command git -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
$pyExe = (Get-Command python -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
$clone = Join-Path ([IO.Path]::GetTempPath()) "mfr-verify-$stamp"
try {
  Write-Log "MineFantasy Reforged verification $stamp" 'Cyan'
  if (-not $gitExe) { throw 'git is not on PATH' }
  $head = (& $gitExe -C $repo rev-parse HEAD).Trim()
  $dirty = @(& $gitExe -C $repo status --porcelain)
  $facts['HEAD'] = $head
  $facts['uncommitted changes (not covered by V1)'] = $dirty.Count

  # ------------------------------------------------------------ V0-jdk
  if (-not (Test-Path (Join-Path $JavaHome 'bin\java.exe'))) { Add-Result 'V0-jdk' 'FAIL' "no JDK at $JavaHome"; throw 'stop' }
  $JavaHome = (Resolve-Path $JavaHome).Path
  Invoke-Logged (Join-Path $JavaHome 'bin\java.exe') '-version' $repo 'java-version.txt' | Out-Null
  $ver = Get-Content (Join-Path $out 'java-version.txt.err') -Raw
  $pinned = Select-String -Path (Join-Path $repo 'gradle.properties') -Pattern '^\s*org\.gradle\.java\.home' -Quiet
  if ($ver -notmatch 'version "17\.' -or $pinned) { Add-Result 'V0-jdk' 'FAIL' "JDK: $(($ver -split "`n")[0].Trim()); org.gradle.java.home set: $pinned"; throw 'stop' }
  $facts['JDK'] = ($ver -split "`n")[0].Trim()
  Add-Result 'V0-jdk' 'PASS' "$($facts['JDK']); gradle.properties sets no JDK"

  # ------------------------------------------------------------ offline checks
  if (-not $pyExe) { Add-Result 'S-offline' 'FAIL' 'python is not on PATH' }
  else {
    foreach ($t in @(@('S-assets', 'tools\check_assets.py'), @('S-integration', 'tools\audit_integration.py'), @('S-preflight', 'tools\preflight.py'))) {
      $rc = Invoke-Logged $pyExe "-B `"$(Join-Path $repo $t[1])`"" $repo "$($t[0]).log"
      Add-Result $t[0] $(if ($rc -eq 0) { 'PASS' } else { 'FAIL' }) (Get-LastLine "$($t[0]).log")
    }
    $before = Get-FileHash -Algorithm SHA256 (Join-Path $repo 'audit\inventory\port.csv') -ErrorAction SilentlyContinue
    $rc = Invoke-Logged $pyExe "-B `"$(Join-Path $repo 'tools\inventory.py')`"" $repo 'S-inventory.log'
    $after = Get-FileHash -Algorithm SHA256 (Join-Path $repo 'audit\inventory\port.csv') -ErrorAction SilentlyContinue
    $same = ($before -and $after -and $before.Hash -eq $after.Hash)
    Add-Result 'S-inventory' $(if ($rc -ne 0) { 'FAIL' } elseif ($same) { 'PASS' } else { 'WARN' }) "$(Get-LastLine 'S-inventory.log')$(if (-not $same) { ' (port.csv changed: review and commit it)' })"
  }

  # ------------------------------------------------------------ V1 clean build of the committed HEAD
  $rc = Invoke-Logged $gitExe "clone -q --no-hardlinks `"$repo`" `"$clone`"" $repo 'clone.txt'
  if ($rc -ne 0) { Add-Result 'V1' 'FAIL' 'clone failed'; throw 'stop' }
  $oldJavaHome = $env:JAVA_HOME
  $env:JAVA_HOME = $JavaHome
  Write-Log "building $($head.Substring(0, 10)) in $clone"
  $rc = Invoke-Logged 'cmd.exe' '/c gradlew.bat --no-daemon --console=plain clean build releaseArtifacts' $clone 'V1-build.log'
  $env:JAVA_HOME = $oldJavaHome
  $verifyLine = @(Select-String -Path (Join-Path $out 'V1-build.log') -Pattern '\[mfr\] verifyReleaseJar: OK' | Select-Object -First 1)
  $headerLine = @(Select-String -Path (Join-Path $out 'V1-build.log') -Pattern '\[mfr\] licenseHeaderCheck: OK' | Select-Object -First 1)
  if ($rc -ne 0) { Add-Result 'V1' 'FAIL' "gradle exit $rc (V1-build.log, V1-build.log.err)"; throw 'stop' }
  Add-Result 'V1' 'PASS' "clean build of $($head.Substring(0, 10)); verifyReleaseJar: $(if ($verifyLine) { 'OK' } else { 'not reported' }); licenseHeaderCheck: $(if ($headerLine) { 'OK' } else { 'not reported' })"

  # ------------------------------------------------------------ R-release
  $rel = Join-Path $clone 'build\release'
  $files = @(Get-ChildItem -Path $rel -File -ErrorAction SilentlyContinue | ForEach-Object { $_.Name })
  $jar = @($files | Where-Object { $_ -match '\.jar$' -and $_ -notmatch '-sources\.jar$' })
  $src = @($files | Where-Object { $_ -match '-sources\.jar$' })
  $ok = ($jar.Count -eq 1 -and $src.Count -eq 1 -and ($files -contains 'SHA256SUMS') -and ($files -contains 'SHA512SUMS'))
  if ($ok) {
    $sums1 = Get-Content (Join-Path $rel 'SHA256SUMS') -Raw
    $actual = (Get-FileHash -Algorithm SHA256 (Join-Path $rel $jar[0])).Hash.ToLowerInvariant()
    if ($sums1 -notmatch [regex]::Escape($actual)) { $ok = $false }
    Copy-Item (Join-Path $rel '*') $out
    $facts['release jar'] = $jar[0]
    $facts['release jar sha256'] = $actual
  }
  Add-Result 'R-release' $(if ($ok) { 'PASS' } else { 'FAIL' }) "build/release: $($files -join ', ')"

  # ------------------------------------------------------------ R-repro
  if ($ok) {
    $env:JAVA_HOME = $JavaHome
    $rc = Invoke-Logged 'cmd.exe' '/c gradlew.bat --no-daemon --console=plain clean releaseArtifacts' $clone 'R-repro-build.log'
    $env:JAVA_HOME = $oldJavaHome
    $sums2 = if (Test-Path (Join-Path $rel 'SHA256SUMS')) { Get-Content (Join-Path $rel 'SHA256SUMS') -Raw } else { '' }
    Set-Content -Path (Join-Path $out 'SHA256SUMS.second-build') -Value $sums2 -Encoding ASCII
    Add-Result 'R-repro' $(if ($rc -eq 0 -and $sums1 -eq $sums2) { 'PASS' } else { 'FAIL' }) $(if ($rc -ne 0) { "second build: gradle exit $rc" } elseif ($sums1 -eq $sums2) { 'two clean builds produced identical SHA-256 sums' } else { 'the two builds differ (SHA256SUMS vs SHA256SUMS.second-build)' })
  } else { Add-Result 'R-repro' 'SKIP' 'no release files from V1' }

  # ------------------------------------------------------------ S-boundary
  if ($pyExe) {
    $classes = Join-Path $clone 'build\classes\java\main'
    $rc = Invoke-Logged $pyExe "-B `"$(Join-Path $repo 'tools\audit_classes.py')`" `"$classes`"" $repo 'S-boundary.log'
    Add-Result 'S-boundary' $(if ($rc -eq 0) { 'PASS' } else { 'FAIL' }) (Get-LastLine 'S-boundary.log')
  }
} catch {
  if ($_.Exception.Message -ne 'stop') { Add-Result 'ERROR' 'FAIL' $_.Exception.Message }
} finally {
  if (-not $KeepClone -and (Test-Path $clone)) { try { Remove-Item -Recurse -Force $clone } catch { Write-Log "could not delete $clone" 'Yellow' } }
  $failed = @($results | Where-Object { $_.Status -eq 'FAIL' }).Count -gt 0
  $md = @("# Verification $stamp", '', "Overall: **$(if ($failed) { 'FAIL' } else { 'PASS' })**.", '', '| Check | Result | Detail |', '|---|---|---|')
  foreach ($r in $results) { $md += "| $($r.Id) | $($r.Status) | $($r.Detail -replace '\|', '/') |" }
  $md += ''; $md += '## Facts'; foreach ($k in $facts.Keys) { $md += "- ${k}: $($facts[$k])" }
  Set-Content -Path (Join-Path $out 'summary.md') -Value $md -Encoding UTF8
  Write-Log "summary: $(Join-Path $out 'summary.md')" 'Cyan'
}
if ($failed) { exit 1 } else { exit 0 }
