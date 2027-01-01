#Requires -Version 7.0
# Two offline development clients connect only to a disposable loopback server.
param(
    [switch]$Offline,
    [ValidateSet('1.21.1', '26.1.2', '26.3', '26.4.1')][string]$Target = '1.21.1',
    [ValidateSet('neoforge', 'fabric')][string]$Loader = 'neoforge'
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
if ($IsWindows -and (
        $env:MINECRAFT_PLAYTEST_INPUT -cne 'hidden' -or $env:ALSOFT_DRIVERS -cne 'null' -or
        $env:JAVA_TOOL_OPTIONS -cnotmatch '(?:^|\s)"-javaagent:[^"]+[\\/]mouse\.jar=hidden"(?:\s|$)')) {
    throw 'Run through workspace/Invoke-MinecraftCheck.ps1 -Kind ScriptedClient with the hidden input and audio guard.'
}
$checkout = Split-Path $PSScriptRoot -Parent
$project = "$Target-$Loader"
$targetDir = Join-Path $checkout "versions/$project"
$optionsTemplate = Join-Path $checkout 'dev/options-template.txt'
if ($Target -eq '26.3') { $optionsTemplate = Join-Path $checkout "versions/$Target-neoforge/dev/options-template.txt" }
$runId = [guid]::NewGuid().ToString('N')
$root = Join-Path $targetDir ".tmp/husk-multiplayer/$runId"
$roles = 'Server', 'Owner', 'Visitor'
foreach ($role in $roles) {
    [IO.Directory]::CreateDirectory((Join-Path $root $role)) | Out-Null
}
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
$listener.Start()
$port = $listener.LocalEndpoint.Port
$listener.Stop()
@(
    'server-ip=127.0.0.1', "server-port=$port", 'online-mode=false', 'enforce-secure-profile=false',
    'level-name=world', 'level-type=minecraft:flat', 'level-seed=1234', 'generate-structures=false',
    'gamemode=survival', 'spawn-protection=0', 'view-distance=3', 'simulation-distance=3', 'max-players=2'
) | Set-Content -LiteralPath (Join-Path $root 'server/server.properties')
'eula=true' | Set-Content -LiteralPath (Join-Path $root 'server/eula.txt')

# Offline-mode UUIDs for the two fixed development usernames in build.gradle.
@(
    @{ name = 'FFOwner'; uuid = '3c356f1a-04a8-321d-a108-f35619b350df' }
    @{ name = 'FFVisitor'; uuid = '03aa91f9-0976-37de-bafa-3852f271766a' }
) | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $root 'server/whitelist.json')

$gameOptions = (Get-Content -LiteralPath $optionsTemplate) `
    -replace '^pauseOnLostFocus:.*', 'pauseOnLostFocus:false' -replace '^renderDistance:.*', 'renderDistance:3' `
    -replace '^maxFps:.*', 'maxFps:30' -replace '^enableVsync:.*', 'enableVsync:false'
foreach ($role in 'Owner', 'Visitor') {
    $gameOptions | Set-Content -LiteralPath (Join-Path $root "$role/options.txt")
}

Push-Location -LiteralPath $checkout
try {
    Write-Host "Multiplayer test world and logs: $root"
    $options = @('--console=plain')
    if ($Offline) { $options += '--offline' }
    & .\gradlew.bat @options ":${project}:runData" *> (Join-Path $root 'datagen.log')
    if ($LASTEXITCODE -ne 0) { throw "Data generation failed. See $root/datagen.log" }
    & .\gradlew.bat @options "-PhuskTestId=$runId" "-PhuskTestPort=$port" ":${project}:playtestClasses" `
        ":${project}:createHuskServerLaunchScript" ":${project}:createHuskOwnerLaunchScript" ":${project}:createHuskVisitorLaunchScript" *> (Join-Path $root 'prepare.log')
    if ($LASTEXITCODE -ne 0) { throw "Could not prepare the multiplayer launchers. See $root/prepare.log" }

    $launchDir = Join-Path $root 'launch'
    [IO.Directory]::CreateDirectory($launchDir) | Out-Null
    if ($Loader -eq 'neoforge') {
        # Snapshot NeoForge's generated launchers and argfiles: later Gradle runs reuse build/moddev.
        foreach ($role in $roles) {
            foreach ($suffix in 'RunClasspath.txt', 'RunVmArgs.txt', 'RunProgramArgs.txt', 'Log4j2.xml') {
                $name = "husk$role$suffix"
                Copy-Item -LiteralPath (Join-Path $targetDir "build/moddev/$name") -Destination (Join-Path $launchDir $name)
            }
            $scriptName = "runHusk$role.cmd"
            $script = Get-Content -Raw -LiteralPath (Join-Path $targetDir "build/moddev/$scriptName")
            $script.Replace((Join-Path $targetDir 'build\moddev'), $launchDir) | Set-Content -LiteralPath (Join-Path $launchDir $scriptName)
        }
    }
    # Fabric's preparation tasks write complete run-owned launchers directly into $launchDir.
    foreach ($role in $roles) {
        if (!(Test-Path -LiteralPath (Join-Path $launchDir "runHusk$role.cmd") -PathType Leaf)) {
            throw "Missing $Loader launcher runHusk$role.cmd in $launchDir"
        }
    }

    foreach ($phase in 1, 2) {
        Write-Host "Launching dedicated recovery phase $phase"
        Set-Content -LiteralPath (Join-Path $root 'phase') -Value $phase
        $processes = @()
        $deadline = [DateTime]::UtcNow.AddMinutes(4)
        try {
            foreach ($role in $roles) {
                $processes += Start-Process -FilePath $env:ComSpec -WorkingDirectory $launchDir `
                    -ArgumentList '/d', '/c', "runHusk$role.cmd" -NoNewWindow -PassThru `
                    -RedirectStandardOutput (Join-Path $root "$role-$phase.log") -RedirectStandardError (Join-Path $root "$role-$phase.err")
                if ($role -eq 'Server') {
                    while (!(Test-Path -LiteralPath (Join-Path $root "ready-$phase"))) {
                        if ($processes[0].HasExited -or [DateTime]::UtcNow -ge $deadline) {
                            throw "Server failed to start. See $root/Server-$phase.log"
                        }
                        Start-Sleep -Milliseconds 500
                    }
                }
            }
            while (@($processes | Where-Object { !$_.HasExited }).Count) {
                if (@($processes | Where-Object HasExited).Count -and !(Test-Path -LiteralPath (Join-Path $root "phase-$phase.result"))) {
                    throw "A Minecraft process exited before completing phase $phase. See $root"
                }
                if ([DateTime]::UtcNow -ge $deadline) { throw "Multiplayer phase $phase timed out. See $root" }
                Start-Sleep -Milliseconds 500
            }
            $result = Get-Content -Raw -LiteralPath (Join-Path $root "phase-$phase.result")
            if ($result -ne 'PASS') { throw "Multiplayer phase $phase failed: $result" }
            Write-Host "Multiplayer phase $phase passed."
        } finally {
            foreach ($process in $processes) {
                if (!$process.HasExited) { $process.Kill($true) }
                $process.Dispose()
            }
        }
    }
} finally { Pop-Location }
