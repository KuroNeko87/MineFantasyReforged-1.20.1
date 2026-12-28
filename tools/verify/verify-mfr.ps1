<#
  MineFantasy Reforged verification script: one run per milestone checkpoint; results in
  verification\<stamp>\summary.md (git-ignored) with every log next to it. Nothing is pushed or published.

  Checks (docs/TEST_MATRIX.md IDs)
    V0-jdk     JAVA_HOME = a JDK 17; no org.gradle.java.home in gradle.properties
    S-*        offline checks: tools/check_assets.py, audit_integration.py, preflight.py; inventory regenerated and
               compared with the committed audit/inventory/port.csv
    V1         fresh clone of the COMMITTED HEAD in %TEMP%, `gradlew clean build releaseArtifacts`
               (build runs verifyReleaseJar and licenseHeaderCheck)
    R-release  build/release has the jar, the sources jar, the example datapack zip, SHA256SUMS and SHA512SUMS
    R-repro    `gradlew clean releaseArtifacts` a second time: both SHA256SUMS identical (reproducible archives)
    V2         GameTests on a dedicated test server (`gradlew runGameTestServer`): every test is required and must
               pass (since R5 there are no expected failures; an optional or "R5-PENDING" result is a failure)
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
    P-*        Ponder (RP.4, docs/TEST_MATRIX.md PC-/PF-): P-floor (compat.ponder compiles against the lowest Ponder the
               range accepts, from V1), P-unbundled (PC-12: `-Pbundle_ponder=false` jar passes verifyReleaseJar),
               and with -AcceptMinecraftEula: P-server-bundled (PC-1/PC-7: server A runs the Ponder pinned in
               gradle.properties from MineFantasy's jar), P-scenes (PF-1/2/4: in the client's singleplayer world every
               storyboard is registered, its schematic valid and the scene plays to its end), P-coexist (PC-2/PC-10:
               a third server with Create 6.0.8 next to the release jar loads one Ponder and one Flywheel, both
               inside MineFantasy's ranges), P-server-noponder and P-client-noponder (PC-12: the unbundled jar on a fourth server, and
               a client started without Ponder, run without errors). Ports 25613/25614, checked free first.
    R-bloomery (R7) server A, ordinary overworld: a bloomery under open sky lights and smelts, one with a block above
               refuses to light, one covered while burning goes out.
    R-forge-*  (R7, -ExtraForgeVersions 47.1.32,47.4.32,...) the release jar on further Forge 47 dedicated servers
               (port 25615); a version below the floor of forge_version_range must be refused.
    V5-*       (R8, with -AcceptMinecraftEula) the release jar with the supported optional mods as players install them
               (Farmer's Delight, Legendary Survival Overhaul, Better Combat with its libraries, JEI; versions from the
               dev_* entries of gradle.properties), each alone and all together, one server at a time on port 25616:
               starts without errors, lists exactly those mods, and the harness finds MineFantasy's data inside each
               mod (knife tags and actions, LSO's loaded files, Better Combat's weapon attributes).
    F-version  (R9, -CandidateJar <validated candidate jar>) every entry of the release jar equals the candidate's; the
               version-carrying text entries differ by the version string only.
    J-jei      (R8) in the client's singleplayer world JEI shows every MineFantasy category with as many recipes as the
               game loaded for it (heating and forge fuels: the smithing data), each with its stations.

  Usage (from the repository folder; commit first: V1 builds the committed state):
    powershell -ExecutionPolicy Bypass -File tools\verify\verify-mfr.ps1 [-JavaHome <JDK 17>] [-KeepClone]
      [-AcceptMinecraftEula] [-ForgeVersion 47.3.0]
#>
param(
  [string] $JavaHome = (Join-Path $PSScriptRoot '..\..\..\jdk-17-dev'),
  [switch] $KeepClone,
  [switch] $AcceptMinecraftEula,
  [string] $ForgeVersion = '47.3.0',
  # R7 (D-R4-04/D-R4-11): further Forge 47 versions to start the release jar on (server A setup without the client).
  # A version below the floor of forge_version_range must be refused by Forge's dependency check instead.
  [string[]] $ExtraForgeVersions = @(),
  # R9 (F-version): the validated candidate jar; the release jar built here may differ from it only in version strings
  [string] $CandidateJar = ''
)
$ErrorActionPreference = 'Stop'
# "-ExtraForgeVersions 47.1.32,47.4.32" arrives as one string through powershell -File: split it
$ExtraForgeVersions = @($ExtraForgeVersions | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ })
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
# classifies [mfr-net] lines: PASS, FAIL; since R5 any R5-PENDING line is a failure too (no expected failures remain)
function Get-NetVerdict([string[]] $lines) {
  [pscustomobject]@{
    Pass = @($lines | Where-Object { $_ -match '\[mfr-net\] PASS ' })
    Fail = @($lines | Where-Object { $_ -match '\[mfr-net\] FAIL ' })
    Pending = @($lines | Where-Object { $_ -match '\[mfr-net\] R5-PENDING ' })
    PendingPass = @($lines | Where-Object { $_ -match '\[mfr-net\] R5-PENDING-PASSES ' })
  }
}
# Exception blocks in a server log. Since R5 none is expected: the R4-03 thread race was withdrawn (handlers already run
# on the server thread), so every exception reported in a server log is unexpected.
function Get-LogExceptions([string] $logPath) {
  $unexpected = New-Object System.Collections.Generic.List[string]
  if (-not (Test-Path $logPath)) { return [pscustomobject]@{ Unexpected = @("missing $logPath") } }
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
    if ($header -and $header -ne $line) { $unexpected.Add($header.Trim() + ' | ' + $line.Trim()) } else { $unexpected.Add($line.Trim()) }
    $i = [Math]::Max($i, $k - 1)
  }
  [pscustomobject]@{ Unexpected = @($unexpected) }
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
        # armour weights: an item no other file lists (horse), and an override of a built-in entry from a file with a
        # different id (turtle helmet; the mod's vanilla.json says medium 12): the higher datapack must win (R5-01)
        Write-Utf8 (Join-Path $pack 'data\mfr_harness\minefantasyreforged\armour_weights\horse.json') '{"entries": [{"item": "minecraft:leather_horse_armor", "weight": 9.0, "class": "heavy"}]}'
        Write-Utf8 (Join-Path $pack 'data\mfr_harness\minefantasyreforged\armour_weights\turtle.json') '{"entries": [{"item": "minecraft:turtle_helmet", "weight": 9.0, "class": "heavy"}]}'
        # same-id replacement of the built-in coal forge fuel (Minecraft's own datapack rule)
        Write-Utf8 (Join-Path $pack 'data\minefantasyreforged\minefantasyreforged\forge_fuels\coal.json') '{"ingredient": {"item": "minecraft:coal"}, "duration": 777, "temperature": 888, "lights": false}'
      }
      if ($d.Id -eq 'b') {
        # R6: the distributable example datapack zip from build/release, installed as a world datapack
        $exampleZip = Get-ChildItem -Path $rel -Filter '*-example-datapack.zip' -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($exampleZip) {
          New-Item -ItemType Directory -Force -Path (Join-Path $dir 'world\datapacks') | Out-Null
          Copy-Item $exampleZip.FullName (Join-Path $dir 'world\datapacks')
          $facts['example datapack on server B'] = $exampleZip.Name
        }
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
    $stale = $v.Pending.Count + $v.PendingPass.Count
    # R5-01: server A reports the turtle-helmet conflict at load, with the winner and the reason
    $diag = @(Select-String -Path (Join-Path $out 'server-a\logs\latest.log') -Pattern 'armour_weights: minecraft:turtle_helmet is defined by .* wins: higher-priority datapack' -ErrorAction SilentlyContinue)
    $facts['V10 conflict diagnostics on server A (turtle helmet)'] = $diag.Count
    if (-not $done -or $v.Fail.Count -gt 0 -or $unexpected.Count -gt 0 -or $stale -gt 0 -or $diag.Count -eq 0) {
      $why = @()
      if (-not $done) { $why += 'scenario did not finish' }
      if ($v.Fail.Count -gt 0) { $why += "$($v.Fail.Count) failed check(s)" }
      if ($stale -gt 0) { $why += "$stale check(s) still reported as R5-PENDING" }
      if ($diag.Count -eq 0) { $why += 'no conflict diagnostic for the turtle helmet in server A''s log (R5-01)' }
      if ($unexpected.Count -gt 0) { $why += "$($unexpected.Count) unexpected server exception(s), first: $($unexpected[0])" }
      Add-Result 'V10' 'FAIL' (($why -join '; ') + ' (V10-results.txt, server-a/b\logs)')
    } else {
      Add-Result 'V10' 'PASS' "$($v.Pass.Count) checks passed, no server exceptions"
    }
    # R7: the bloomery on server A, under open sky and under cover (also counted in V10)
    $bloomPass = @($lines | Where-Object { $_ -match '\[mfr-net\] PASS bloomery-sky ' })
    $bloomFail = @($lines | Where-Object { $_ -match '\[mfr-net\] FAIL bloomery-sky' })
    if ($bloomPass.Count -gt 0 -and $bloomFail.Count -eq 0) { Add-Result 'R-bloomery' 'PASS' ($bloomPass[0] -replace '^.*PASS bloomery-sky ', '') }
    elseif ($bloomFail.Count -gt 0) { Add-Result 'R-bloomery' 'FAIL' "$($bloomFail.Count) problem(s), first: $($bloomFail[0] -replace '^.*FAIL bloomery-sky: ', '') (server-a\harness-results.txt)" }
    else { Add-Result 'R-bloomery' 'FAIL' 'server A did not report bloomery-sky (server-a\harness-results.txt)' }
    # R8: JEI in the client's singleplayer world shows every MineFantasy recipe the game loaded (also counted in V10)
    $jeiPass = @($lines | Where-Object { $_ -match '\[mfr-net\] PASS jei-recipes ' })
    $jeiFail = @($lines | Where-Object { $_ -match '\[mfr-net\] FAIL jei-recipes' })
    if ($jeiPass.Count -gt 0 -and $jeiFail.Count -eq 0) { Add-Result 'J-jei' 'PASS' ($jeiPass[0] -replace '^.*PASS jei-recipes ', '') }
    elseif ($jeiFail.Count -gt 0) { Add-Result 'J-jei' 'FAIL' "$($jeiFail.Count) problem(s), first: $($jeiFail[0] -replace '^.*FAIL jei-recipes: ', '') (V10-results.txt)" }
    else { Add-Result 'J-jei' 'FAIL' 'the client did not report jei-recipes (V10-results.txt)' }
  } finally {
    $env:JAVA_HOME = $oldJavaHome
  }
}

# R7 Forge range (D-R4-04/D-R4-11): the release jar with the harness on a dedicated server of each extra Forge version,
# one at a time on port 25615. At or above the floor of forge_version_range: starts, no loading errors or exceptions,
# MineFantasy and its Ponder and Flywheel loaded inside their ranges. Below the floor: Forge refuses it.
function Invoke-ForgeRange($relJar) {
  $java = Join-Path $JavaHome 'bin\java.exe'
  $harnessJar = Get-ChildItem (Join-Path $clone 'build\harness') -Filter '*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
  $forgeRange = ((Select-String -Path (Join-Path $clone 'gradle.properties') -Pattern '^forge_version_range=(.+)$' | Select-Object -First 1).Matches[0].Groups[1].Value).Trim()
  $floor = $(if ($forgeRange -match '^\[([\d.]+),') { [version]$Matches[1] } else { $null })
  $facts['Forge range (gradle.properties)'] = $forgeRange
  $env:JAVA_HOME = $JavaHome
  try {
    foreach ($fv in $ExtraForgeVersions) {
      $id = "R-forge-$fv"
      $below = $floor -and ([version]$fv -lt $floor)
      if (-not $harnessJar) { Add-Result $id 'FAIL' 'no harness jar (see V3)'; continue }
      if (-not (Test-PortFree 25615)) { Add-Result $id 'FAIL' 'port 25615 in use'; continue }
      $mcForge = "1.20.1-$fv"
      $cache = Join-Path $repo "verification\cache\forge-$mcForge-server"
      $argsFile = "libraries\net\minecraftforge\forge\$mcForge\win_args.txt"
      if (-not (Test-Path (Join-Path $cache $argsFile))) {
        New-Item -ItemType Directory -Force -Path $cache | Out-Null
        $installer = Join-Path $cache "forge-$mcForge-installer.jar"
        Write-Log "downloading the Forge $mcForge installer (once; kept in verification\cache)"
        try { Invoke-WebRequest -UseBasicParsing -Uri "https://maven.minecraftforge.net/net/minecraftforge/forge/$mcForge/forge-$mcForge-installer.jar" -OutFile $installer }
        catch { Add-Result $id 'FAIL' "Forge $mcForge installer download failed: $($_.Exception.Message)"; continue }
        $null = Invoke-Logged $java "-jar `"$installer`" --installServer `"$cache`"" $cache "$id-install.log"
      }
      if (-not (Test-Path (Join-Path $cache $argsFile))) { Add-Result $id 'FAIL' "Forge $mcForge server install failed ($id-install.log)"; continue }
      $dir = Join-Path $out "server-forge-$fv"
      New-Item -ItemType Directory -Force -Path (Join-Path $dir 'mods') | Out-Null
      New-Item -ItemType Junction -Path (Join-Path $dir 'libraries') -Target (Join-Path $cache 'libraries') | Out-Null
      Copy-Item $relJar.FullName (Join-Path $dir 'mods')
      Copy-Item $harnessJar.FullName (Join-Path $dir 'mods')
      Write-Utf8 (Join-Path $dir 'eula.txt') "eula=true`n"
      Write-Utf8 (Join-Path $dir 'server.properties') ("server-port=25615`nonline-mode=false`nenforce-secure-profile=false`nlevel-name=world`n" +
        "spawn-protection=0`nview-distance=4`nsimulation-distance=4`ndifficulty=peaceful`nspawn-monsters=false`nmax-players=2`n" +
        "motd=MFR verification Forge $fv`nsync-chunk-writes=false`n")
      $jvm = "-Xmx2G -Dmfr.harness.role=server -Dmfr.harness.server=forge-$fv `"-Dmfr.harness.out=$(Join-Path $dir 'harness-results.txt')`" `"@$argsFile`" nogui"
      Write-Log "starting the release jar on Forge $fv$(if ($below) { ' (below the floor: expected to be refused)' })"
      $proc = Start-Process -FilePath $java -ArgumentList $jvm -WorkingDirectory $dir -PassThru -NoNewWindow `
        -RedirectStandardOutput (Join-Path $dir 'stdout.log') -RedirectStandardError (Join-Path $dir 'stderr.log')
      $script:spawned.Add($proc)
      $log = Join-Path $dir 'logs\latest.log'
      $deadline = (Get-Date).AddMinutes(6); $ready = $false
      while ((Get-Date) -lt $deadline -and -not $proc.HasExited) {
        Start-Sleep -Seconds 3
        if ((Test-Path $log) -and (Select-String -Path $log -Pattern 'Done \(' -Quiet)) { $ready = $true; break }
      }
      if ($ready) { Start-Sleep -Seconds 20 }
      Stop-Tree $proc
      Start-Sleep -Seconds 3
      $refused = (Test-Path $log) -and (Select-String -Path $log -Pattern 'Missing or unsupported mandatory dependencies' -Quiet)
      if ($below) {
        if (-not $ready -and $refused) { Add-Result $id 'PASS' "Forge $fv is below the floor of $forgeRange and refused the jar (missing or unsupported mandatory dependencies)" }
        else { Add-Result $id 'FAIL' "Forge $fv is below the floor of $forgeRange but $(if ($ready) { 'the server started' } else { 'no dependency refusal is logged' }) (server-forge-$fv)" }
        continue
      }
      $mods = Get-ModLines (Join-Path $dir 'harness-results.txt')
      foreach ($k in $mods.Keys) { $facts["Forge $fv $k"] = $mods[$k] }
      $why = @()
      if (-not $ready) { $why += "the server did not start (server-forge-$fv\logs, stdout.log)" }
      else {
        if ($refused -or (Select-String -Path $log -Pattern 'ModLoadingException|Failed to load' -Quiet)) { $why += 'mod loading errors in latest.log' }
        $ex = Get-LogExceptions $log
        if ($ex.Unexpected.Count -gt 0) { $why += "$($ex.Unexpected.Count) server exception(s), first: $($ex.Unexpected[0])" }
        if ("$($mods['minefantasyreforged'])" -in @('', 'absent')) { $why += 'MineFantasy not in the mod list' }
        if (-not (Test-InRange "$($mods['ponder'])" $ponderRange)) { $why += "ponder $($mods['ponder']) outside $ponderRange" }
        if (-not (Test-InRange "$($mods['flywheel'])" $flywheelRange)) { $why += "flywheel $($mods['flywheel']) outside $flywheelRange" }
      }
      if ($why.Count -gt 0) { Add-Result $id 'FAIL' (($why -join '; ') + " (server-forge-$fv)") }
      else { Add-Result $id 'PASS' "release jar on Forge $fv`: started, MineFantasy $($mods['minefantasyreforged'] -replace ' .*$', ''), Ponder $($mods['ponder'] -replace ' .*$', ''), Flywheel $($mods['flywheel'] -replace ' .*$', ''); no errors" }
    }
  } finally {
    $env:JAVA_HOME = $oldJavaHome
  }
}

# V5 (R8): the release jar with the supported optional mods, as players install them (production jars fetched by
# `gradlew fetchOptionalMods` from the dev_* versions in gradle.properties), each alone and all together, one dedicated
# server at a time on port 25616. Each must start without loading errors, exceptions or MineFantasy error lines, list
# exactly the expected optional mods, and pass the harness's compat-* checks (HarnessCompat).
function Invoke-OptionalMods($relJar) {
  $java = Join-Path $JavaHome 'bin\java.exe'
  $harnessJar = Get-ChildItem (Join-Path $clone 'build\harness') -Filter '*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
  $mcForge = "1.20.1-$ForgeVersion"
  $cache = Join-Path $repo "verification\cache\forge-$mcForge-server"
  $argsFile = "libraries\net\minecraftforge\forge\$mcForge\win_args.txt"
  # versions.txt: "<group>:<name>:<version> <file>" per fetched jar
  $fetched = @{}
  $optDir = Join-Path $clone 'build\optional-mods'
  if (Test-Path (Join-Path $optDir 'versions.txt')) {
    foreach ($line in @(Get-Content (Join-Path $optDir 'versions.txt'))) {
      if ($line -match '^[^:]+:([^:]+):(\S+) (.+)$') { $fetched[$Matches[1]] = @{ Version = $Matches[2]; File = (Join-Path $optDir $Matches[3].Trim()) } }
    }
  }
  $jeiName = "jei-1.20.1-forge"
  $sets = [ordered]@{
    'farmersdelight' = @{ Jars = @('farmers-delight'); Mods = @('farmersdelight') }
    'lso'            = @{ Jars = @('legendary-survival-overhaul'); Mods = @('legendarysurvivaloverhaul') }
    'bettercombat'   = @{ Jars = @('better-combat', 'playeranimator', 'cloth-config'); Mods = @('bettercombat') }
    'jei'            = @{ Jars = @($jeiName); Mods = @('jei') }
    'all'            = @{ Jars = @('farmers-delight', 'legendary-survival-overhaul', 'better-combat', 'playeranimator', 'cloth-config', $jeiName); Mods = @('farmersdelight', 'legendarysurvivaloverhaul', 'bettercombat', 'jei') }
  }
  $optionalIds = @('jei', 'farmersdelight', 'legendarysurvivaloverhaul', 'bettercombat')
  foreach ($k in $fetched.Keys) { $facts["optional mod $k"] = $fetched[$k].Version }
  $env:JAVA_HOME = $JavaHome
  try {
    foreach ($name in $sets.Keys) {
      $id = "V5-$name"
      $set = $sets[$name]
      $missing = @($set.Jars | Where-Object { -not $fetched.ContainsKey($_) -or -not (Test-Path $fetched[$_].File) })
      if ($missing.Count -gt 0) { Add-Result $id 'FAIL' "not fetched: $($missing -join ', ') (P-unbundled-build.log, fetchOptionalMods)"; continue }
      if (-not $harnessJar -or -not (Test-Path (Join-Path $cache $argsFile))) { Add-Result $id 'FAIL' 'no harness jar or Forge server install (see V3)'; continue }
      if (-not (Test-PortFree 25616)) { Add-Result $id 'FAIL' 'port 25616 in use'; continue }
      $dir = Join-Path $out "server-v5-$name"
      New-Item -ItemType Directory -Force -Path (Join-Path $dir 'mods') | Out-Null
      New-Item -ItemType Junction -Path (Join-Path $dir 'libraries') -Target (Join-Path $cache 'libraries') | Out-Null
      Copy-Item $relJar.FullName (Join-Path $dir 'mods')
      Copy-Item $harnessJar.FullName (Join-Path $dir 'mods')
      foreach ($j in $set.Jars) { Copy-Item $fetched[$j].File (Join-Path $dir 'mods') }
      Write-Utf8 (Join-Path $dir 'eula.txt') "eula=true`n"
      Write-Utf8 (Join-Path $dir 'server.properties') ("server-port=25616`nonline-mode=false`nenforce-secure-profile=false`nlevel-name=world`n" +
        "spawn-protection=0`nview-distance=4`nsimulation-distance=4`ndifficulty=peaceful`nspawn-monsters=false`nmax-players=2`n" +
        "motd=MFR verification V5 $name`nsync-chunk-writes=false`n")
      $jvm = "-Xmx2G -Dmfr.harness.role=server -Dmfr.harness.server=v5-$name `"-Dmfr.harness.out=$(Join-Path $dir 'harness-results.txt')`" `"@$argsFile`" nogui"
      Write-Log "starting the release jar with $($set.Jars -join ', ')"
      $proc = Start-Process -FilePath $java -ArgumentList $jvm -WorkingDirectory $dir -PassThru -NoNewWindow `
        -RedirectStandardOutput (Join-Path $dir 'stdout.log') -RedirectStandardError (Join-Path $dir 'stderr.log')
      $script:spawned.Add($proc)
      $log = Join-Path $dir 'logs\latest.log'
      $results5 = Join-Path $dir 'harness-results.txt'
      $deadline = (Get-Date).AddMinutes(6); $ready = $false
      while ((Get-Date) -lt $deadline -and -not $proc.HasExited) {
        Start-Sleep -Seconds 3
        if ((Test-Path $log) -and (Select-String -Path $log -Pattern 'Done \(' -Quiet)) { $ready = $true; break }
      }
      if ($ready) {
        # the compat checks run 40 ticks after start; give them up to a minute, then let the server tick a little
        $until = (Get-Date).AddSeconds(60)
        while ((Get-Date) -lt $until -and -not ((Test-Path $results5) -and (Select-String -Path $results5 -Pattern 'compat-bettercombat' -Quiet))) { Start-Sleep -Seconds 2 }
        Start-Sleep -Seconds 10
      }
      Stop-Tree $proc
      Start-Sleep -Seconds 3
      $why = @()
      if (-not $ready) { $why += "the server did not start (server-v5-$name\logs, stdout.log)" }
      else {
        if (Select-String -Path $log -Pattern 'Missing or unsupported mandatory dependencies|ModLoadingException|Failed to load' -Quiet) { $why += 'mod loading errors in latest.log' }
        $ex = Get-LogExceptions $log
        if ($ex.Unexpected.Count -gt 0) { $why += "$($ex.Unexpected.Count) server exception(s), first: $($ex.Unexpected[0])" }
        $errs = @(Select-String -Path $log -Pattern '/ERROR\].*minefantasyreforged|Failed to parse .*minefantasyreforged' -ErrorAction SilentlyContinue)
        if ($errs.Count -gt 0) { $why += "$($errs.Count) error line(s) about MineFantasy, first: $($errs[0].Line.Trim())" }
        $res = @(Get-Content $results5 -ErrorAction SilentlyContinue)
        $mods = Get-ModLines $results5
        if ("$($mods['minefantasyreforged'])" -in @('', 'absent')) { $why += 'MineFantasy not in the mod list' }
        foreach ($m in $optionalIds) {
          $line = @($res | Where-Object { $_ -match "\[mfr-compat\] server \S+ $m installed=(true|false)" }) | Select-Object -First 1
          $installed = $line -and ($line -match 'installed=true')
          if (-not $line) { $why += "no [mfr-compat] line for $m" }
          elseif ($installed -ne ($set.Mods -contains $m)) { $why += "$m installed=$installed, expected $($set.Mods -contains $m)" }
        }
        $fails = @($res | Where-Object { $_ -match '\[mfr-net\] FAIL ' })
        foreach ($f in $fails) { $why += ($f -replace '^.*\[mfr-net\] FAIL ', '') }
        foreach ($c in 'compat-farmersdelight', 'compat-lso', 'compat-bettercombat') {
          if (-not @($res | Where-Object { $_ -match "\[mfr-net\] PASS $c " }).Count -and -not @($fails | Where-Object { $_ -match " $c`:" }).Count) { $why += "no $c result" }
        }
        foreach ($p in @($res | Where-Object { $_ -match '\[mfr-net\] PASS compat-' })) { $facts["V5 $name $($p -replace '^.*PASS (compat-\S+).*$', '$1')"] = ($p -replace '^.*PASS compat-\S+ ', '') }
      }
      $label = ($set.Jars | ForEach-Object { "$_ $($fetched[$_].Version)" }) -join ', '
      if ($why.Count -gt 0) { Add-Result $id 'FAIL' ((($why | Select-Object -First 4) -join '; ') + " (server-v5-$name)") }
      else { Add-Result $id 'PASS' "release jar + $label`: started, integration checks passed, no errors" }
    }
  } finally {
    $env:JAVA_HOME = $oldJavaHome
  }
}

# R9 F-version: every entry of the release jar equals the candidate's, except that the text entries carrying the
# version (META-INF/mods.toml, META-INF/MANIFEST.MF, pack.mcmeta) may differ by the version string only
function Compare-WithCandidate([string] $candidatePath, [string] $finalPath) {
  Add-Type -AssemblyName System.IO.Compression.FileSystem
  $read = {
    param($path)
    $map = @{}
    $z = [IO.Compression.ZipFile]::OpenRead($path)
    try {
      foreach ($e in $z.Entries) {
        if ($e.FullName.EndsWith('/')) { continue }
        $ms = New-Object IO.MemoryStream
        $st = $e.Open(); try { $st.CopyTo($ms) } finally { $st.Dispose() }
        $map[$e.FullName] = $ms.ToArray()
      }
    } finally { $z.Dispose() }
    return $map
  }
  $cand = & $read $candidatePath
  $fin = & $read $finalPath
  $utf8 = New-Object System.Text.UTF8Encoding($false)
  $verOf = { param($bytes) $t = $utf8.GetString($bytes); if ($t -match '(?m)^\s*version\s*=\s*"([^"$]+)"') { $Matches[1] } else { '' } }
  $vc = & $verOf $cand['META-INF/mods.toml']
  $vf = & $verOf $fin['META-INF/mods.toml']
  $diff = New-Object System.Collections.Generic.List[string]
  if (-not $vc -or -not $vf) { $diff.Add('no version in a mods.toml') }
  foreach ($name in $cand.Keys) { if (-not $fin.ContainsKey($name)) { $diff.Add("only in the candidate: $name") } }
  foreach ($name in $fin.Keys) {
    if (-not $cand.ContainsKey($name)) { $diff.Add("only in the release: $name"); continue }
    $a = $cand[$name]; $b = $fin[$name]
    if ($name -in @('META-INF/mods.toml', 'META-INF/MANIFEST.MF', 'pack.mcmeta')) {
      if ($vc -and $utf8.GetString($a).Replace($vc, $vf) -ne $utf8.GetString($b)) { $diff.Add("$name differs beyond the version") }
    } elseif ([Convert]::ToBase64String($a) -ne [Convert]::ToBase64String($b)) { $diff.Add("$name differs") }
  }
  $facts['F-version candidate'] = "$(Split-Path $candidatePath -Leaf) ($vc) sha256 $((Get-FileHash -Algorithm SHA256 $candidatePath).Hash.ToLowerInvariant())"
  if ($diff.Count -gt 0) { Add-Result 'F-version' 'FAIL' "$($diff.Count) difference(s), first: $(($diff | Select-Object -First 3) -join '; ')" }
  else { Add-Result 'F-version' 'PASS' "$($fin.Count) entries; only the version differs from the candidate ($vc -> $vf)" }
}

# [mfr-mods] lines of a server's harness results: "server <id> <mod> <version> <file>" or "server <id> <mod> absent"
function Get-ModLines([string] $resultsPath) {
  $mods = @{}
  if (Test-Path $resultsPath) {
    foreach ($line in @(Get-Content $resultsPath)) {
      if ($line -match '\[mfr-mods\] server \S+ (\S+) (.+)$') { $mods[$Matches[1]] = $Matches[2].Trim() }
    }
  }
  return $mods
}
# "<version> <file>" from a [mfr-mods] line inside a Maven range "[low,high)": numeric parts compared, a qualifier ignored
function Test-InRange([string] $modLine, [string] $range) {
  if (-not $modLine -or $modLine -eq 'absent' -or $range -notmatch '^\[([\d.]+),([\d.]+)\)$') { return $false }
  $low = $Matches[1]; $high = $Matches[2]
  $ver = ($modLine -split ' ')[0] -replace '[-+].*$', ''
  try { $v = [version]$ver; $l = [version]$low; $h = [version]$high } catch { return $false }
  return ($v -ge $l -and $v -lt $h)
}
# Ponder runtime checks (RP.4): server A's mod list, the client's scene probe, then servers C (release jar + Create)
# and D (the unbundled jar alone), then a client started without Ponder
function Invoke-PonderRuntime($relJar, $unbundledJar, $createJar) {
  $java = Join-Path $JavaHome 'bin\java.exe'
  # P-server-bundled (PC-1/PC-7): server A runs MineFantasy's own Ponder, the pinned version
  $modsA = Get-ModLines (Join-Path $out 'server-a\harness-results.txt')
  if ($modsA.Count -eq 0) { Add-Result 'P-server-bundled' 'FAIL' 'no [mfr-mods] lines from server A (did V3 run?)' }
  else {
    $ponderA = "$($modsA['ponder'])"
    $facts['server A ponder'] = $ponderA; $facts['server A flywheel'] = "$($modsA['flywheel'])"
    Add-Result 'P-server-bundled' $(if ($ponderA -like "$ponderPin *") { 'PASS' } else { 'FAIL' }) "server A: ponder $ponderA (pinned $ponderPin), flywheel $($modsA['flywheel'])"
  }
  # P-scenes (PF-1/2/4): the client probe in its singleplayer world (V10-results.txt)
  $v10 = Join-Path $out 'V10-results.txt'
  $scenePass = @(Select-String -Path $v10 -Pattern '\[mfr-net\] PASS ponder-scenes ' -ErrorAction SilentlyContinue)
  $sceneFail = @(Select-String -Path $v10 -Pattern '\[mfr-net\] FAIL ponder-scenes' -ErrorAction SilentlyContinue)
  if ($scenePass.Count -gt 0 -and $sceneFail.Count -eq 0) { Add-Result 'P-scenes' 'PASS' ($scenePass[0].Line -replace '^.*PASS ponder-scenes ', '') }
  elseif ($sceneFail.Count -gt 0) { Add-Result 'P-scenes' 'FAIL' "$($sceneFail.Count) problem(s), first: $($sceneFail[0].Line -replace '^.*FAIL ponder-scenes: ', '') (V10-results.txt)" }
  else { Add-Result 'P-scenes' 'FAIL' 'the client did not report ponder-scenes (V10-results.txt)' }

  $env:JAVA_HOME = $JavaHome
  try {
    $harnessJar = Get-ChildItem (Join-Path $clone 'build\harness') -Filter '*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
    $mcForge = "1.20.1-$ForgeVersion"
    $cache = Join-Path $repo "verification\cache\forge-$mcForge-server"
    $argsFile = "libraries\net\minecraftforge\forge\$mcForge\win_args.txt"
    $defs = @()
    if ($createJar) { $defs += @{ Id = 'c'; Port = 25613; Mods = @($relJar.FullName, $createJar.FullName) } }
    else { Add-Result 'P-coexist' 'FAIL' 'Create 6.0.8 was not fetched into build/ponder-libs (P-unbundled-build.log)' }
    if ($unbundledJar) { $defs += @{ Id = 'd'; Port = 25614; Mods = @($unbundledJar.FullName) } }
    else { Add-Result 'P-server-noponder' 'SKIP' 'no unbundled jar (P-unbundled)' }
    if (-not $harnessJar -or -not (Test-Path (Join-Path $cache $argsFile))) {
      foreach ($d in $defs) { Add-Result $(if ($d.Id -eq 'c') { 'P-coexist' } else { 'P-server-noponder' }) 'FAIL' 'no harness jar or Forge server install (see V3)' }
      $defs = @()
    }
    $busy = @($defs | Where-Object { -not (Test-PortFree $_.Port) } | ForEach-Object { $_.Port })
    if ($busy.Count -gt 0) {
      foreach ($d in $defs) { Add-Result $(if ($d.Id -eq 'c') { 'P-coexist' } else { 'P-server-noponder' }) 'FAIL' "test ports in use: $($busy -join ', ')" }
      $defs = @()
    }
    $procs = @{}
    foreach ($d in $defs) {
      $dir = Join-Path $out "server-$($d.Id)"
      New-Item -ItemType Directory -Force -Path (Join-Path $dir 'mods') | Out-Null
      New-Item -ItemType Junction -Path (Join-Path $dir 'libraries') -Target (Join-Path $cache 'libraries') | Out-Null
      foreach ($m in $d.Mods) { Copy-Item $m (Join-Path $dir 'mods') }
      Copy-Item $harnessJar.FullName (Join-Path $dir 'mods')
      Write-Utf8 (Join-Path $dir 'eula.txt') "eula=true`n"
      Write-Utf8 (Join-Path $dir 'server.properties') ("server-port=$($d.Port)`nonline-mode=false`nenforce-secure-profile=false`nlevel-name=world`n" +
        "spawn-protection=0`nview-distance=4`nsimulation-distance=4`ndifficulty=peaceful`nspawn-monsters=false`nmax-players=2`n" +
        "motd=MFR verification server $($d.Id)`nsync-chunk-writes=false`n")
      $jvm = "-Xmx2G -Dmfr.harness.role=server -Dmfr.harness.server=$($d.Id) `"-Dmfr.harness.out=$(Join-Path $dir 'harness-results.txt')`" `"@$argsFile`" nogui"
      $procs[$d.Id] = Start-Process -FilePath $java -ArgumentList $jvm -WorkingDirectory $dir -PassThru -NoNewWindow `
        -RedirectStandardOutput (Join-Path $dir 'stdout.log') -RedirectStandardError (Join-Path $dir 'stderr.log')
      $script:spawned.Add($procs[$d.Id])
    }
    if ($defs.Count -gt 0) {
      Write-Log 'waiting for the Ponder servers (C: release jar + Create, D: the jar without Ponder)'
      $deadline = (Get-Date).AddMinutes(6); $ready = @{}
      while ((Get-Date) -lt $deadline -and $ready.Count -lt $defs.Count) {
        Start-Sleep -Seconds 3
        foreach ($d in $defs) {
          $log = Join-Path $out "server-$($d.Id)\logs\latest.log"
          if (-not $ready.ContainsKey($d.Id) -and (Test-Path $log) -and (Select-String -Path $log -Pattern 'Done \(' -Quiet)) { $ready[$d.Id] = $true }
        }
        if (@($defs | Where-Object { $procs[$_.Id].HasExited -and -not $ready.ContainsKey($_.Id) }).Count -eq $defs.Count - $ready.Count -and $ready.Count -lt $defs.Count) { break }
      }
      Start-Sleep -Seconds 20   # let them tick for a while
      foreach ($p in $procs.Values) { Stop-Tree $p }
      Start-Sleep -Seconds 3
      foreach ($d in $defs) {
        $id = $(if ($d.Id -eq 'c') { 'P-coexist' } else { 'P-server-noponder' })
        $log = Join-Path $out "server-$($d.Id)\logs\latest.log"
        $mods = Get-ModLines (Join-Path $out "server-$($d.Id)\harness-results.txt")
        foreach ($k in $mods.Keys) { $facts["server $($d.Id.ToUpper()) $k"] = $mods[$k] }
        $why = @()
        if (-not $ready.ContainsKey($d.Id)) { $why += "server $($d.Id) did not start (server-$($d.Id)\logs, stdout.log)" }
        elseif (Select-String -Path $log -Pattern 'Missing or unsupported mandatory dependencies|ModLoadingException|Failed to load' -Quiet) { $why += 'mod loading errors in latest.log' }
        $ex = Get-LogExceptions $log
        if ($ready.ContainsKey($d.Id) -and $ex.Unexpected.Count -gt 0) { $why += "$($ex.Unexpected.Count) server exception(s), first: $($ex.Unexpected[0])" }
        if ($ready.ContainsKey($d.Id)) {
          if ("$($mods['minefantasyreforged'])" -in @('', 'absent')) { $why += 'MineFantasy not in the mod list' }
          if ($d.Id -eq 'c') {
            if ("$($mods['create'])" -in @('', 'absent')) { $why += 'Create not in the mod list' }
            # one Ponder inside MineFantasy's range (ponder_version_range); which copy Forge picks is its choice (RP-01)
            if (-not (Test-InRange "$($mods['ponder'])" $ponderRange)) { $why += "ponder $($mods['ponder']), outside MineFantasy's range $ponderRange" }
            if (-not (Test-InRange "$($mods['flywheel'])" $flywheelRange)) { $why += "flywheel $($mods['flywheel']), outside MineFantasy's range $flywheelRange" }
          } else {
            if ("$($mods['ponder'])" -ne 'absent') { $why += "ponder $($mods['ponder']) loaded on the server without it" }
            if ("$($mods['flywheel'])" -ne 'absent') { $why += "flywheel $($mods['flywheel']) loaded on the server without it" }
          }
        }
        if ($why.Count -gt 0) { Add-Result $id 'FAIL' (($why -join '; ') + " (server-$($d.Id))") }
        elseif ($d.Id -eq 'c') { Add-Result $id 'PASS' "release jar + Create $($mods['create']): one Ponder, $($mods['ponder']); one Flywheel, $($mods['flywheel']); both inside MineFantasy's ranges; no errors" }
        else { Add-Result $id 'PASS' 'the jar without Ponder ran on a dedicated server: no Ponder or Flywheel, no errors' }
      }
    }

    # P-client-noponder (PC-12): the development client built and started without Ponder, title screen only
    $noPonder = Join-Path $out 'P-client-noponder-results.txt'
    Write-Log 'starting a client without Ponder (a game window opens briefly; leave it alone until it closes)'
    $clientArgs = "/c gradlew.bat --no-daemon --console=plain runClient `"-PmfrHarnessOut=$noPonder`" -PmfrHarnessMode=start -Pbundle_ponder=false -Pdev_ponder=false -Pdev_farmersdelight= -Pdev_lso= -Pdev_bettercombat="
    $client = Start-Process -FilePath 'cmd.exe' -ArgumentList $clientArgs -WorkingDirectory $clone -PassThru -NoNewWindow `
      -RedirectStandardOutput (Join-Path $out 'P-client-noponder.log') -RedirectStandardError (Join-Path $out 'P-client-noponder.log.err')
    $script:spawned.Add($client)
    if (-not $client.WaitForExit(15 * 60 * 1000)) { Write-Log 'client without Ponder still running after 15 minutes: stopping it' 'Yellow'; Stop-Tree $client }
    foreach ($sub in 'logs', 'crash-reports') {
      $src = Join-Path $clone "run\harness-client\$sub"
      if (Test-Path $src) { Copy-Item -Recurse -Force $src (Join-Path $out "client-noponder-$sub") }
    }
    $lines = @(if (Test-Path $noPonder) { Get-Content $noPonder } else { @() })
    $started = @($lines | Where-Object { $_ -match '\[mfr-net\] PASS client-start ' }).Count -gt 0
    $absent = @($lines | Where-Object { $_ -match '\[mfr-net\] PASS client-no-ponder ' }).Count -gt 0
    $fails = @($lines | Where-Object { $_ -match '\[mfr-net\] FAIL ' })
    if ($started -and $absent -and $fails.Count -eq 0) { Add-Result 'P-client-noponder' 'PASS' 'client without Ponder reached the title screen; no Ponder, integration inactive' }
    else {
      $why = @()
      if (-not $started) { $why += 'no title screen' }
      if ($fails.Count -gt 0) { $why += "$($fails.Count) failure(s), first: $($fails[0])" }
      elseif (-not $absent) { $why += 'no client-no-ponder result' }
      Add-Result 'P-client-noponder' 'FAIL' (($why -join '; ') + ' (P-client-noponder.log, P-client-noponder-results.txt)')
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
  if ($verifyLine) { $facts['release jar check'] = ($verifyLine[0].Line -replace '^.*\[mfr\] ', '') }
  # P-floor: the build compiled compat.ponder against the lowest Ponder version the declared range accepts
  $floorLine = @(Select-String -Path (Join-Path $out 'V1-build.log') -Pattern '\[mfr\] checkPonderApiFloor: ' | Select-Object -First 1)
  Add-Result 'P-floor' $(if ($floorLine) { 'PASS' } else { 'FAIL' }) $(if ($floorLine) { $floorLine[0].Line -replace '^.*\[mfr\] ', '' } else { 'checkPonderApiFloor not reported in V1-build.log' })
  $ponderPin = ((Select-String -Path (Join-Path $clone 'gradle.properties') -Pattern '^ponder_version=(.+)$' | Select-Object -First 1).Matches[0].Groups[1].Value).Trim()
  $facts['Ponder pinned (gradle.properties)'] = $ponderPin
  $ponderRange = ((Select-String -Path (Join-Path $clone 'gradle.properties') -Pattern '^ponder_version_range=(.+)$' | Select-Object -First 1).Matches[0].Groups[1].Value).Trim()
  $flywheelRange = ((Select-String -Path (Join-Path $clone 'gradle.properties') -Pattern '^flywheel_version_range=(.+)$' | Select-Object -First 1).Matches[0].Groups[1].Value).Trim()

  # ------------------------------------------------------------ R-release
  $rel = Join-Path $clone 'build\release'
  $files = @(Get-ChildItem -Path $rel -File -ErrorAction SilentlyContinue | ForEach-Object { $_.Name })
  $jar = @($files | Where-Object { $_ -match '\.jar$' -and $_ -notmatch '-sources\.jar$' })
  $src = @($files | Where-Object { $_ -match '-sources\.jar$' })
  $zip = @($files | Where-Object { $_ -match '-example-datapack\.zip$' })
  $ok = ($jar.Count -eq 1 -and $src.Count -eq 1 -and $zip.Count -eq 1 -and ($files -contains 'SHA256SUMS') -and ($files -contains 'SHA512SUMS'))
  if ($ok) {
    $sums1 = Get-Content (Join-Path $rel 'SHA256SUMS') -Raw
    $actual = (Get-FileHash -Algorithm SHA256 (Join-Path $rel $jar[0])).Hash.ToLowerInvariant()
    if ($sums1 -notmatch [regex]::Escape($actual)) { $ok = $false }
    $zipHash = (Get-FileHash -Algorithm SHA256 (Join-Path $rel $zip[0])).Hash.ToLowerInvariant()
    if ($sums1 -notmatch [regex]::Escape($zipHash)) { $ok = $false }
    Copy-Item (Join-Path $rel '*') $out
    $facts['release jar'] = $jar[0]
    $facts['release jar sha256'] = $actual
  }
  Add-Result 'R-release' $(if ($ok) { 'PASS' } else { 'FAIL' }) "build/release: $($files -join ', ')"
  if ($CandidateJar) {
    if (-not $ok) { Add-Result 'F-version' 'FAIL' 'no release jar from V1' }
    elseif (-not (Test-Path $CandidateJar)) { Add-Result 'F-version' 'FAIL' "candidate jar not found: $CandidateJar" }
    else { Compare-WithCandidate (Resolve-Path $CandidateJar).Path (Join-Path $rel $jar[0]) }
  }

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
  $requiredFailed = @($gtLog | Where-Object { $_ -match ' failed! ' -and $_ -notmatch '\(optional\)' })
  $optionalFailed = @($gtLog | Where-Object { $_ -match '\(optional\) .* failed\. ' -or $_ -match 'R5-PENDING' })
  $summary = @($gtLog | Where-Object { $_ -match 'required tests (passed|failed)' }) | Select-Object -Last 1
  $gtLog | Where-Object { $_ -match '\[mfr-gt\]|failed!|\(optional\)|GAME TESTS COMPLETE|required tests|optional tests' } | Set-Content -Path (Join-Path $out 'V2-gametest-results.txt') -Encoding UTF8
  $facts['GameTests passed (marked)'] = $passes.Count
  if (-not $summary) { Add-Result 'V2' 'FAIL' "no GameTest summary in the log (gradle exit $rc; V2-gametest.log)" }
  elseif ($requiredFailed.Count -gt 0 -or $optionalFailed.Count -gt 0 -or $fails.Count -gt 0) {
    Add-Result 'V2' 'FAIL' "$($summary.Trim()); $($requiredFailed.Count) required failed, $($optionalFailed.Count) optional/pending lines (V2-gametest-results.txt)"
  } else {
    Add-Result 'V2' 'PASS' "$($summary.Trim()); $($passes.Count) passed, no expected failures"
  }

  # ------------------------------------------------------------ P-unbundled (PC-12): the jar without Ponder and Flywheel
  # Built after the release files were copied out (build/release is not touched). Also fetches Create 6.0.8 into
  # build/ponder-libs for P-coexist.
  $env:JAVA_HOME = $JavaHome
  Write-Log 'building the jar without Ponder (-Pbundle_ponder=false) and fetching Create and the optional mods for their servers'
  $rc = Invoke-Logged 'cmd.exe' '/c gradlew.bat --no-daemon --console=plain -Pbundle_ponder=false jar verifyReleaseJar fetchPonderLibs fetchOptionalMods' $clone 'P-unbundled-build.log'
  $env:JAVA_HOME = $oldJavaHome
  $unbundledLine = @(Select-String -Path (Join-Path $out 'P-unbundled-build.log') -Pattern '\[mfr\] verifyReleaseJar: OK \(.*without bundled libraries\)' | Select-Object -First 1)
  $unbundledJar = $null
  if ($rc -eq 0 -and $unbundledLine) {
    $built = Get-ChildItem (Join-Path $clone 'build\libs') -Filter '*.jar' | Where-Object { $_.Name -notmatch '-(sources|slim)\.jar$' } | Select-Object -First 1
    if ($built) {
      New-Item -ItemType Directory -Force -Path (Join-Path $out 'unbundled') | Out-Null
      Copy-Item $built.FullName (Join-Path $out 'unbundled')
      $unbundledJar = Get-Item (Join-Path $out "unbundled\$($built.Name)")
    }
  }
  Add-Result 'P-unbundled' $(if ($unbundledJar) { 'PASS' } else { 'FAIL' }) $(if ($unbundledJar) { "$($unbundledJar.Name): " + ($unbundledLine[0].Line -replace '^.*\[mfr\] ', '') } else { "gradle exit $rc, or no verifyReleaseJar OK line for the unbundled jar (P-unbundled-build.log)" })
  $createJar = Get-ChildItem (Join-Path $clone 'build\ponder-libs') -Filter 'create-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1

  # ------------------------------------------------------------ V3 / V4 / V10 release-jar servers and the scripted client
  $relJar = Get-ChildItem -Path $rel -Filter '*.jar' -ErrorAction SilentlyContinue | Where-Object { $_.Name -notmatch 'sources' } | Select-Object -First 1
  if (-not $AcceptMinecraftEula) {
    foreach ($id in 'V3', 'V4', 'V10') { Add-Result $id 'SKIP' 'run with -AcceptMinecraftEula to include the server and client checks' }
  } elseif (-not $relJar) {
    foreach ($id in 'V3', 'V4', 'V10') { Add-Result $id 'SKIP' 'no release jar from V1' }
  } else {
    Invoke-Multiplayer $relJar
  }
  $ponderIds = 'P-server-bundled', 'P-scenes', 'P-coexist', 'P-server-noponder', 'P-client-noponder'
  if (-not $AcceptMinecraftEula) {
    foreach ($id in $ponderIds) { Add-Result $id 'SKIP' 'run with -AcceptMinecraftEula to include the Ponder server and client checks' }
  } elseif (-not $relJar) {
    foreach ($id in $ponderIds) { Add-Result $id 'SKIP' 'no release jar from V1' }
  } else {
    Invoke-PonderRuntime $relJar $unbundledJar $createJar
  }
  $v5Ids = 'V5-farmersdelight', 'V5-lso', 'V5-bettercombat', 'V5-jei', 'V5-all'
  if (-not $AcceptMinecraftEula) {
    foreach ($id in $v5Ids) { Add-Result $id 'SKIP' 'run with -AcceptMinecraftEula to include the optional-mod servers' }
  } elseif (-not $relJar) {
    foreach ($id in $v5Ids) { Add-Result $id 'SKIP' 'no release jar from V1' }
  } else {
    Invoke-OptionalMods $relJar
  }
  if ($ExtraForgeVersions.Count -gt 0) {
    if (-not $AcceptMinecraftEula) { foreach ($fv in $ExtraForgeVersions) { Add-Result "R-forge-$fv" 'SKIP' 'run with -AcceptMinecraftEula' } }
    elseif (-not $relJar) { foreach ($fv in $ExtraForgeVersions) { Add-Result "R-forge-$fv" 'SKIP' 'no release jar from V1' } }
    else { Invoke-ForgeRange $relJar }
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
