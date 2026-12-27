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
    V2         GameTests on a dedicated test server (`gradlew runGameTestServer`): required tests must pass; optional
               tests named r5_* are regression tests for findings fixed in R5 and are expected to fail until then
               ("R5-PENDING"); any other failure is unexpected
    S-boundary tools/audit_classes.py on the clone's compiled classes
    V3         the RELEASE jar on two real Forge dedicated servers (Forge installed once from maven.minecraftforge.net
               into verification\cache; -ForgeVersion picks the version), each with the verification harness mod
    V4         the development client starts and reaches the title screen
    V10        scripted client (harness) against both servers, then a new singleplayer world: login/respawn/dimension
               syncs, thread probes for the 5 client-bound packets, /reload propagation, packet floods and a disconnect
               during one, two different server material sets; server logs scanned for exceptions
               V3/V10 need -AcceptMinecraftEula: the test servers' eula.txt says eula=true, which accepts the
               Minecraft EULA (https://aka.ms/MinecraftEULA). Without it they are skipped. The client opens a game
               window for a few minutes; leave it alone until it closes itself.
               Isolation: servers live in verification\<stamp>\server-a|b (own worlds, configs, ports 25611/25612,
               checked free first), the client in the temporary clone (run\harness-client, its own options, saves
               and logs; nothing under %APPDATA%\.minecraft or any launcher instance is read or written). Every
               process started is stopped at the end, also after a failure; logs and crash reports are kept.
  Later milestones add integrations (V5) and datapacks (D-*).

  Usage (from the repository folder; commit first: V1 builds the committed state):
    powershell -ExecutionPolicy Bypass -File tools\verify\verify-mfr.ps1 [-JavaHome <JDK 17>] [-KeepClone]
      [-AcceptMinecraftEula] [-ForgeVersion 47.3.0]
#>
param(
  [string] $JavaHome = (Join-Path $PSScriptRoot '..\..\..\jdk-17-dev'),
  [switch] $KeepClone,
  [switch] $AcceptMinecraftEula,
  [string] $ForgeVersion = '47.3.0'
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

function Write-Utf8([string] $path, [string] $text) {
  New-Item -ItemType Directory -Force -Path (Split-Path $path) | Out-Null
  [IO.File]::WriteAllText($path, $text)   # UTF-8 without BOM: Minecraft, Gson and NightConfig read it as is
}
function Stop-Tree($proc) {
  if ($proc -and -not $proc.HasExited) { & taskkill.exe /T /F /PID $proc.Id 2>&1 | Out-Null }
}
# classifies [mfr-net] lines like V2: FAIL = unexpected, R5-PENDING = expected (approved finding), R5-PENDING-PASSES = WARN
function Get-NetVerdict([string[]] $lines) {
  [pscustomobject]@{
    Pass = @($lines | Where-Object { $_ -match '\[mfr-net\] PASS ' })
    Fail = @($lines | Where-Object { $_ -match '\[mfr-net\] FAIL ' })
    Pending = @($lines | Where-Object { $_ -match '\[mfr-net\] R5-PENDING ' })
    PendingPass = @($lines | Where-Object { $_ -match '\[mfr-net\] R5-PENDING-PASSES ' })
  }
}
# Exception blocks in a server log. Expected (approved finding R4-03, handlers off the server thread) only when all of
# these hold: the exception is one a data race produces (ConcurrentModificationException or an index-out-of-bounds
# exception), the log line that reported it comes from a Netty IO thread, and the stack passes through the handle()
# method of one of the three client-to-server handlers. Anything else, including other exceptions from the same
# handlers, is unexpected.
function Get-LogExceptions([string] $logPath) {
  $expected = New-Object System.Collections.Generic.List[string]; $unexpected = New-Object System.Collections.Generic.List[string]
  if (-not (Test-Path $logPath)) { return [pscustomobject]@{ Expected = @(); Unexpected = @("missing $logPath") } }
  $lines = @(Get-Content $logPath)
  for ($i = 0; $i -lt $lines.Count; $i++) {
    $line = $lines[$i]
    $isTrace = $line -match '^(Caused by: )?([\w$]+\.)+\w*(Exception|Error)\b'
    $isReport = $line -match 'Exception in server tick loop|Error executing task|Failed to handle packet|Encountered an unexpected exception'
    if (-not ($isTrace -or $isReport)) { continue }
    if ($isTrace -and $line.StartsWith('Caused by')) { continue }   # part of the block already counted
    $header = ''
    for ($j = $i; $j -ge [Math]::Max(0, $i - 3); $j--) { if ($lines[$j].StartsWith('[')) { $header = $lines[$j]; break } }
    $end = [Math]::Min($i + 60, $lines.Count - 1); $k = $i + 1
    while ($k -le $end -and ($lines[$k] -match '^\s+at |^\s+\.\.\.|^Caused by|^\s*$')) { $k++ }
    $block = ($lines[$i..([Math]::Max($i, $k - 1))] -join "`n")
    $raceType = $line -match '\b(java\.util\.ConcurrentModificationException|java\.lang\.(Array)?IndexOutOfBoundsException)\b'
    $nettyThread = $header -match '\[Netty (Epoll )?Server IO #\d+/'
    $handlerFrame = $block -match 'at minefantasy\.mfr\.network\.(DodgePacket|RemoveOffhandPacket|ResearchPurchasePacket)\.handle\('
    if ($raceType -and $nettyThread -and $handlerFrame) { $expected.Add($line.Trim()) } else { $unexpected.Add($line.Trim()) }
    $i = [Math]::Max($i, $k - 1)
  }
  [pscustomobject]@{ Expected = @($expected); Unexpected = @($unexpected) }
}
# every process this run started, stopped in the main finally block whatever happened
$script:spawned = New-Object System.Collections.Generic.List[object]
function Test-PortFree([int] $port) {
  try { $l = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, $port); $l.Start(); $l.Stop(); return $true } catch { return $false }
}
function Invoke-Multiplayer($relJar) {
  $java = Join-Path $JavaHome 'bin\java.exe'
  $env:JAVA_HOME = $JavaHome
  try {
    # the harness mod for the servers (reobfuscated like a release; never published)
    $rc = Invoke-Logged 'cmd.exe' '/c gradlew.bat --no-daemon --console=plain harnessJar' $clone 'V10-harness-build.log'
    $harnessJar = Get-ChildItem (Join-Path $clone 'build\harness') -Filter '*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($rc -ne 0 -or -not $harnessJar) { foreach ($id in 'V3', 'V4', 'V10') { Add-Result $id 'FAIL' "harness jar not built (gradle exit $rc; V10-harness-build.log)" }; return }

    # Forge dedicated server, installed once per version into verification\cache
    $mcForge = "1.20.1-$ForgeVersion"
    $cache = Join-Path $repo "verification\cache\forge-$mcForge-server"
    $argsFile = "libraries\net\minecraftforge\forge\$mcForge\win_args.txt"
    if (-not (Test-Path (Join-Path $cache $argsFile))) {
      New-Item -ItemType Directory -Force -Path $cache | Out-Null
      $installer = Join-Path $cache "forge-$mcForge-installer.jar"
      Write-Log "downloading the Forge $mcForge installer (once; kept in verification\cache)"
      Invoke-WebRequest -UseBasicParsing -Uri "https://maven.minecraftforge.net/net/minecraftforge/forge/$mcForge/forge-$mcForge-installer.jar" -OutFile $installer
      $rc = Invoke-Logged $java "-jar `"$installer`" --installServer `"$cache`"" $cache 'V3-forge-install.log'
    }
    if (-not (Test-Path (Join-Path $cache $argsFile))) { Add-Result 'V3' 'FAIL' "Forge $mcForge server install failed (V3-forge-install.log)"; Add-Result 'V4' 'SKIP' 'no servers'; Add-Result 'V10' 'SKIP' 'no servers'; return }

    $metalJson = Get-Content (Join-Path $clone 'src\main\resources\assets\minefantasyreforged\materials\minefantasyreforged\metal_types.json') -Raw | ConvertFrom-Json
    $defs = @(
      @{ Id = 'a'; Port = 25611; Steel = 7.25; Disable = $null },
      @{ Id = 'b'; Port = 25612; Steel = 3.5; Disable = 'bronze' })
    $busy = @($defs | Where-Object { -not (Test-PortFree $_.Port) } | ForEach-Object { $_.Port })
    if ($busy.Count -gt 0) { foreach ($id in 'V3', 'V4', 'V10') { Add-Result $id 'FAIL' "test ports in use: $($busy -join ', ') (another server running?)" }; return }
    $procs = @{}
    foreach ($d in $defs) {
      $dir = Join-Path $out "server-$($d.Id)"
      New-Item -ItemType Directory -Force -Path (Join-Path $dir 'mods') | Out-Null
      # the installed libraries are shared through a directory junction (no copy, no admin rights needed)
      New-Item -ItemType Junction -Path (Join-Path $dir 'libraries') -Target (Join-Path $cache 'libraries') | Out-Null
      Copy-Item $relJar.FullName (Join-Path $dir 'mods')
      Copy-Item $harnessJar.FullName (Join-Path $dir 'mods')
      Write-Utf8 (Join-Path $dir 'eula.txt') "eula=true`n"
      Write-Utf8 (Join-Path $dir 'server.properties') ("server-port=$($d.Port)`nonline-mode=false`nenforce-secure-profile=false`nlevel-name=world`n" +
        "spawn-protection=0`nview-distance=6`nsimulation-distance=6`ndifficulty=peaceful`nspawn-monsters=false`nmax-players=4`n" +
        "motd=MFR verification server $($d.Id)`nsync-chunk-writes=false`n")
      # material set: steel's hardness overridden (config folder source, read before the jar's own definitions)
      $steel = $metalJson.metal_material | Where-Object { $_.name -eq 'steel' } | Select-Object -First 1
      $steel.properties.hardness = $d.Steel
      $override = [ordered]@{ mod = 'minefantasyreforged'; metal_material = @($steel) }
      Write-Utf8 (Join-Path $dir 'config\minefantasyreforged\custom\materials\minefantasyreforged\metal_types.json') ($override | ConvertTo-Json -Depth 10)
      if ($d.Disable) { Write-Utf8 (Join-Path $dir 'config\minefantasyreforged-common.toml') "[materials]`n`tdisabled = [`"$($d.Disable)`"]`n" }
      if ($d.Id -eq 'a') {
        $pack = Join-Path $dir 'world\datapacks\mfr_harness_reload'
        Write-Utf8 (Join-Path $pack 'pack.mcmeta') '{"pack": {"pack_format": 15, "description": "MFR verification: reload probe"}}'
        Write-Utf8 (Join-Path $pack 'data\mfr_harness\minefantasyreforged\forge_fuels\kelp.json') '{"ingredient": {"item": "minecraft:dried_kelp_block"}, "duration": 123, "temperature": 456, "lights": false}'
        Write-Utf8 (Join-Path $pack 'data\mfr_harness\minefantasyreforged\armour_weights\turtle.json') '{"entries": [{"item": "minecraft:turtle_helmet", "weight": 9.0, "class": "heavy"}]}'
      }
      $jvm = "-Xmx2G -Dmfr.harness.role=server -Dmfr.harness.server=$($d.Id) `"-Dmfr.harness.out=$(Join-Path $dir 'harness-results.txt')`" `"@$argsFile`" nogui"
      $procs[$d.Id] = Start-Process -FilePath $java -ArgumentList $jvm -WorkingDirectory $dir -PassThru -NoNewWindow `
        -RedirectStandardOutput (Join-Path $dir 'stdout.log') -RedirectStandardError (Join-Path $dir 'stderr.log')
      $script:spawned.Add($procs[$d.Id])
    }
    Write-Log 'waiting for both release-jar servers'
    $deadline = (Get-Date).AddMinutes(6); $ready = @{}
    while ((Get-Date) -lt $deadline -and $ready.Count -lt $defs.Count) {
      Start-Sleep -Seconds 3
      foreach ($d in $defs) {
        $log = Join-Path $out "server-$($d.Id)\logs\latest.log"
        if (-not $ready.ContainsKey($d.Id) -and (Test-Path $log) -and (Select-String -Path $log -Pattern 'Done \(' -Quiet)) { $ready[$d.Id] = $true }
        if ($procs[$d.Id].HasExited -and -not $ready.ContainsKey($d.Id)) { $deadline = Get-Date }
      }
    }
    $v3Problems = @()
    foreach ($d in $defs) {
      $log = Join-Path $out "server-$($d.Id)\logs\latest.log"
      if (-not $ready.ContainsKey($d.Id)) { $v3Problems += "server $($d.Id) did not start (server-$($d.Id)\logs, stdout.log)" }
      elseif (Select-String -Path $log -Pattern 'Missing or unsupported mandatory dependencies|ModLoadingException|Failed to load' -Quiet) { $v3Problems += "server $($d.Id): mod loading errors in latest.log" }
    }
    if ($v3Problems.Count -gt 0) {
      Add-Result 'V3' 'FAIL' ($v3Problems -join '; ')
      foreach ($p in $procs.Values) { Stop-Tree $p }
      Add-Result 'V4' 'SKIP' 'servers not running'; Add-Result 'V10' 'SKIP' 'servers not running'; return
    }
    Add-Result 'V3' 'PASS' "release jar $($relJar.Name) loaded on two Forge $mcForge dedicated servers"

    # the scripted development client
    $clientResults = Join-Path $out 'V10-client-results.txt'
    Write-Utf8 (Join-Path $clone 'run\harness-client\options.txt') "onboardAccessibility:false`npauseOnLostFocus:false`ntutorialStep:none`njoinedFirstServer:true`nskipMultiplayerWarning:true`nrenderDistance:6`n"
    Write-Log 'starting the scripted client (a game window opens; leave it alone until it closes)'
    $clientArgs = "/c gradlew.bat --no-daemon --console=plain runClient `"-PmfrHarnessOut=$clientResults`" -PmfrHarnessServers=localhost:25611,localhost:25612 -Pdev_farmersdelight= -Pdev_lso= -Pdev_bettercombat="
    $client = Start-Process -FilePath 'cmd.exe' -ArgumentList $clientArgs -WorkingDirectory $clone -PassThru -NoNewWindow `
      -RedirectStandardOutput (Join-Path $out 'V10-client.log') -RedirectStandardError (Join-Path $out 'V10-client.log.err')
    $script:spawned.Add($client)
    if (-not $client.WaitForExit(30 * 60 * 1000)) { Write-Log 'client still running after 30 minutes: stopping it' 'Yellow'; Stop-Tree $client }
    foreach ($id in $procs.Keys) { if (-not $procs[$id].WaitForExit(90 * 1000)) { Stop-Tree $procs[$id] } }
    # keep the client's own logs and crash reports (the clone is deleted at the end)
    foreach ($sub in 'logs', 'crash-reports') {
      $src = Join-Path $clone "run\harness-client\$sub"
      if (Test-Path $src) { Copy-Item -Recurse -Force $src (Join-Path $out "client-$sub") }
    }

    $lines = @()
    foreach ($f in @($clientResults, (Join-Path $out 'server-a\harness-results.txt'), (Join-Path $out 'server-b\harness-results.txt'))) {
      if (Test-Path $f) { $lines += @(Get-Content $f) }
    }
    $lines | Set-Content -Path (Join-Path $out 'V10-results.txt') -Encoding UTF8
    $v = Get-NetVerdict $lines
    $started = @($v.Pass | Where-Object { $_ -match ' client-start ' }).Count -gt 0
    Add-Result 'V4' $(if ($started) { 'PASS' } else { 'FAIL' }) $(if ($started) { 'development client reached the title screen' } else { 'client never reached the title screen (V10-client.log)' })
    $exA = Get-LogExceptions (Join-Path $out 'server-a\logs\latest.log')
    $exB = Get-LogExceptions (Join-Path $out 'server-b\logs\latest.log')
    $unexpected = @($exA.Unexpected) + @($exB.Unexpected)
    $done = @($lines | Where-Object { $_ -match '\[mfr-net\] DONE' }).Count -gt 0
    $facts['V10 checks passed'] = $v.Pass.Count
    $facts['V10 expected failures awaiting R5'] = $v.Pending.Count
    $facts['V10 R5 checks that now pass'] = $v.PendingPass.Count
    $facts['V10 server exceptions matching R4-03 (race type, Netty thread, handler frame; expected until R5)'] = @($exA.Expected).Count + @($exB.Expected).Count
    if (-not $done -or $v.Fail.Count -gt 0 -or $unexpected.Count -gt 0) {
      $why = @()
      if (-not $done) { $why += 'scenario did not finish' }
      if ($v.Fail.Count -gt 0) { $why += "$($v.Fail.Count) failed check(s)" }
      if ($unexpected.Count -gt 0) { $why += "$($unexpected.Count) unexpected server exception(s), first: $($unexpected[0])" }
      Add-Result 'V10' 'FAIL' (($why -join '; ') + ' (V10-results.txt, server-a/b\logs)')
    } else {
      $note = if ($v.PendingPass.Count -gt 0) { "; $($v.PendingPass.Count) R5 check(s) now pass: make them required" } else { '' }
      Add-Result 'V10' $(if ($v.PendingPass.Count -gt 0) { 'WARN' } else { 'PASS' }) "$($v.Pass.Count) passed, $($v.Pending.Count) expected failures awaiting R5$note"
    }
  } finally {
    $env:JAVA_HOME = $oldJavaHome
  }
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

  # ------------------------------------------------------------ V2 GameTests (dedicated test server, development build)
  $env:JAVA_HOME = $JavaHome
  Write-Log 'running the GameTest server'
  $rc = Invoke-Logged 'cmd.exe' '/c gradlew.bat --no-daemon --console=plain runGameTestServer' $clone 'V2-gametest.log'
  $env:JAVA_HOME = $oldJavaHome
  $gtLog = @(Get-Content (Join-Path $out 'V2-gametest.log')) + @(Get-Content (Join-Path $out 'V2-gametest.log.err') -ErrorAction SilentlyContinue)
  $passes = @($gtLog | Where-Object { $_ -match '\[mfr-gt\] PASS ' })
  $fails = @($gtLog | Where-Object { $_ -match '\[mfr-gt\] FAIL ' })
  $pendingFail = @($gtLog | Where-Object { $_ -match '\(optional\) .* failed\. .*R5-PENDING' })
  $pendingPass = @($gtLog | Where-Object { $_ -match '\[mfr-gt\] R5-PENDING-PASSES ' })
  $requiredFailed = @($gtLog | Where-Object { $_ -match ' failed! ' -and $_ -notmatch '\(optional\)' })
  $optionalOther = @($gtLog | Where-Object { $_ -match '\(optional\) .* failed\. ' -and $_ -notmatch 'R5-PENDING' })
  $summary = @($gtLog | Where-Object { $_ -match 'required tests (passed|failed)' }) | Select-Object -Last 1
  $gtLog | Where-Object { $_ -match '\[mfr-gt\]|failed!|\(optional\)|GAME TESTS COMPLETE|required tests|optional tests' } | Set-Content -Path (Join-Path $out 'V2-gametest-results.txt') -Encoding UTF8
  $facts['GameTests passed (marked)'] = $passes.Count
  $facts['GameTests awaiting R5 (expected failures)'] = $pendingFail.Count
  $facts['GameTests awaiting R5 that now pass'] = $pendingPass.Count
  if (-not $summary) { Add-Result 'V2' 'FAIL' "no GameTest summary in the log (gradle exit $rc; V2-gametest.log)" }
  elseif ($requiredFailed.Count -gt 0 -or $optionalOther.Count -gt 0) {
    Add-Result 'V2' 'FAIL' "$($summary.Trim()); unexpected: $($requiredFailed.Count) required, $($optionalOther.Count) optional (V2-gametest-results.txt)"
  } else {
    $note = if ($pendingPass.Count -gt 0) { "; $($pendingPass.Count) R5 test(s) now pass: make them required" } else { '' }
    Add-Result 'V2' $(if ($pendingPass.Count -gt 0) { 'WARN' } else { 'PASS' }) "$($summary.Trim()); $($passes.Count) passed, $($pendingFail.Count) expected failures awaiting R5$note"
  }

  # ------------------------------------------------------------ V3 / V4 / V10 release-jar servers and the scripted client
  $relJar = Get-ChildItem -Path $rel -Filter '*.jar' -ErrorAction SilentlyContinue | Where-Object { $_.Name -notmatch 'sources' } | Select-Object -First 1
  if (-not $AcceptMinecraftEula) {
    foreach ($id in 'V3', 'V4', 'V10') { Add-Result $id 'SKIP' 'run with -AcceptMinecraftEula to include the server and client checks' }
  } elseif (-not $relJar) {
    foreach ($id in 'V3', 'V4', 'V10') { Add-Result $id 'SKIP' 'no release jar from V1' }
  } else {
    Invoke-Multiplayer $relJar
  }

  # ------------------------------------------------------------ S-boundary
  if ($pyExe) {
    $classes = Join-Path $clone 'build\classes\java\main'
    $rc = Invoke-Logged $pyExe "-B `"$(Join-Path $repo 'tools\audit_classes.py')`" `"$classes`"" $repo 'S-boundary.log'
    Add-Result 'S-boundary' $(if ($rc -eq 0) { 'PASS' } else { 'FAIL' }) (Get-LastLine 'S-boundary.log')
  }
} catch {
  if ($_.Exception.Message -ne 'stop') { Add-Result 'ERROR' 'FAIL' $_.Exception.Message }
} finally {
  # no test process may outlive the run: the ones started here, then any Java process whose command line names this
  # run's folders (the client JVM Gradle starts, the server JVMs). Gradle itself runs with --no-daemon.
  foreach ($p in $script:spawned) { Stop-Tree $p }
  try {
    Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
      Where-Object { $_.CommandLine -and ($_.CommandLine -like "*mfr-verify-$stamp*" -or $_.CommandLine -like "*verification\$stamp*") } |
      ForEach-Object { Write-Log "stopping leftover test process $($_.ProcessId)" 'Yellow'; & taskkill.exe /T /F /PID $_.ProcessId 2>&1 | Out-Null }
  } catch { Write-Log "could not check for leftover processes: $($_.Exception.Message)" 'Yellow' }
  if (-not $KeepClone -and (Test-Path $clone)) { try { Remove-Item -Recurse -Force $clone } catch { Write-Log "could not delete $clone" 'Yellow' } }
  $failed = @($results | Where-Object { $_.Status -eq 'FAIL' }).Count -gt 0
  $md = @("# Verification $stamp", '', "Overall: **$(if ($failed) { 'FAIL' } else { 'PASS' })**.", '', '| Check | Result | Detail |', '|---|---|---|')
  foreach ($r in $results) { $md += "| $($r.Id) | $($r.Status) | $($r.Detail -replace '\|', '/') |" }
  $md += ''; $md += '## Facts'; foreach ($k in $facts.Keys) { $md += "- ${k}: $($facts[$k])" }
  Set-Content -Path (Join-Path $out 'summary.md') -Value $md -Encoding UTF8
  Write-Log "summary: $(Join-Path $out 'summary.md')" 'Cyan'
}
if ($failed) { exit 1 } else { exit 0 }
