#Requires -Version 7.0
# One Workbench target. This script owns the Gradle checkout locks and the hidden client guard.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('1.21.1','26.1.2','26.3','26.4.1')][string]$Target,
    [Parameter(Mandatory)][ValidateSet('fabric','neoforge')][string]$Loader,
    [Parameter(Mandatory)][string]$CoreDir,
    [Parameter(Mandatory)][string]$HammerDir,
    [Parameter(Mandatory)][string]$FrenchiesDir,
    [Parameter(Mandatory)][string]$WorkshopDir,
    [Parameter(Mandatory)][string]$EvidencePath,
    [ValidateSet('companions','shared-wheels','all')][string]$Scenario = 'all',
    [string]$Workspace = 'C:/code/minecraft/workspace',
    [switch]$Offline,
    [switch]$PrepareOnly
)
$ErrorActionPreference = 'Stop'
$Scenario = $Scenario.ToLowerInvariant()
$Loader = $Loader.ToLowerInvariant()
$TargetProject = "$Target-$Loader"
$CoreDir = (Resolve-Path -LiteralPath $CoreDir).Path
$HammerDir = (Resolve-Path -LiteralPath $HammerDir).Path
$FrenchiesDir = (Resolve-Path -LiteralPath $FrenchiesDir).Path
$WorkshopDir = (Resolve-Path -LiteralPath $WorkshopDir).Path
$Workspace = (Resolve-Path -LiteralPath $Workspace).Path
$EvidencePath = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($EvidencePath)
if ($CoreDir -ne (Split-Path $PSScriptRoot -Parent)) { throw 'Invoke the script from the chosen FloraFauna checkout.' }
$roots = [ordered]@{florafauna=$CoreDir; hammer=$HammerDir; builders_workshop=$WorkshopDir; frenchies=$FrenchiesDir}
$selected = if ($Scenario -eq 'all') { 'companions','shared-wheels' } else { $Scenario }
$report = [ordered]@{minecraft=$Target; loader=$Loader; status='failed'; scenarios=[ordered]@{}; preparationLogs=@()}
$versions = @{}
$seedId = [guid]::NewGuid().ToString('N')
$targetDir = Join-Path $CoreDir "versions/$TargetProject"
$seed = Join-Path $targetDir ".tmp/world-playtests/$seedId/integrationseed"
$world = Join-Path $seed 'world'
$distribution = Join-Path $targetDir "build/dev-mods/$Target"
$arguments = @('--console=plain','-PskipPlaytestSync','-PdevMods=all',
    "-PhammerDir=$HammerDir","-PfrenchiesDir=$FrenchiesDir","-Pbuilders-workshopDir=$WorkshopDir")
if ($Offline) { $arguments += '--offline' }

function New-IntegrationSave {
    $runtime = if ($Loader -eq 'fabric') { 'fabric' } else { 'server' }
    $accepted = Join-Path $Workspace "manual-playtests/frenchies-field-day/$runtime/eula.txt"
    if (!(Test-Path -LiteralPath $accepted) -or 'eula=true' -cnotin (Get-Content -LiteralPath $accepted)) {
        throw "A configured Field Day server with an accepted EULA is required at $accepted"
    }
    New-Item -ItemType Directory -Path $seed | Out-Null
    Copy-Item -LiteralPath $accepted -Destination $seed
    # No Field Day stations are needed. Each scenario places its own plot on a fresh copy.
    @('server-ip=127.0.0.1','server-port=0','level-name=world','level-type=minecraft:flat',
      'level-seed=6867536138357942029','generate-structures=false','view-distance=2','simulation-distance=2',
      'difficulty=peaceful','max-players=1') | Set-Content -LiteralPath "$seed/server.properties"
    # Fabric's processResources already depends on its NeoForge sibling's runData.
    if ($Loader -eq 'neoforge') {
        $report.preparationLogs += "$seed/datagen.log"
        & .\gradlew.bat @arguments ":$($TargetProject):runData" *> "$seed/datagen.log"
        if ($LASTEXITCODE) { throw "Datagen failed. See $seed/datagen.log" }
    }
    $tasks = @(":$($TargetProject):runIntegrationSeed")
    if ('shared-wheels' -in $selected) { $tasks += ":$($TargetProject):assembleDevMods" }
    $report.preparationLogs += "$seed/server.log"
    & .\gradlew.bat @arguments "-PplaytestId=$seedId" '-PplaytestPhase=1' '-PplaytestScenario=integrationseed' @tasks *> "$seed/server.log"
    if ($LASTEXITCODE -or !(Test-Path -LiteralPath "$world/level.dat" -PathType Leaf)) {
        throw "Could not prepare the $TargetProject world. See $seed/server.log"
    }
}

function Test-IntegrationPhase($case, $name, $phase, $game) {
    $log = "$game/phase-$phase.log"
    $case.logs += $log
    $text = Get-Content -LiteralPath $log -Raw
    if (!$text.Contains('Minecraft playtest: mouse capture blocked, window hidden') -or
            ($text.Contains('window hidden (SDL)') -and !$text.Contains('SDL mouse capture and warping blocked'))) {
        throw "Missing hidden mouse guard in $log"
    }
    if (!(Get-Content -LiteralPath "$game/phase-$phase.result" -Raw).Trim().Equals('PASS') -or
            !$text.Contains("PLAYTEST $name phase ${phase}: PASS")) {
        throw "No verified completion of $name phase $phase in $log"
    }
    if ($name -eq 'companions' -and $phase -eq 1 -and
            [regex]::Matches($text, '(?m)\bSTANDALONE_VISIBILITY PASS\r?$').Count -ne 1) {
        throw "Expected one standalone command and item visibility confirmation in $log"
    }
    $loaded = @{}
    foreach ($hit in [regex]::Matches($text,'PLAYTEST_PROVIDER (\w+) (\S+)')) {
        $id = $hit.Groups[1].Value
        if ($loaded.ContainsKey($id)) { throw "Duplicate provider record for $id in $log" }
        $loaded[$id] = $hit.Groups[2].Value
    }
    $loaderId = if ($Loader -eq 'fabric') { 'fabricloader' } else { 'neoforge' }
    if ($loaded.minecraft -cne $Target -or !$loaded[$loaderId]) { throw "Wrong game or loader in $log" }
    if ($report.loaderVersion -and $loaded[$loaderId] -cne $report.loaderVersion) { throw "Loader changed in $log" }
    $report.loaderVersion = $loaded[$loaderId]
    foreach ($id in $versions.Keys) {
        if ($loaded[$id] -cne $versions[$id]) {
            throw "Expected $id $($versions[$id]), saw '$($loaded[$id])' in $log"
        }
        $case.providers[$id] = $loaded[$id]
    }
}

function Invoke-IntegrationCase($name) {
    $case = [ordered]@{status='failed'; logs=@(); providers=@{}}
    $report.scenarios[$name] = $case
    $output = $null
    $options = @{Loader=$Loader; Target=$Target; SourceWorld=$world; Scenario=$name; Offline=$Offline; OutputRoot=[ref]$output}
    try {
        if ($name -eq 'companions') {
            & "$CoreDir/scripts/test_dev_world.ps1" @options -SkipData -HammerDir $HammerDir -FrenchiesDir $FrenchiesDir -WorkshopDir $WorkshopDir
            Test-IntegrationPhase $case $name 1 "$output/companions"
            Test-IntegrationPhase $case $name 2 "$output/companions"
        } else {
            $jars = @{}
            foreach ($id in 'florafauna','builders_workshop','frenchies') {
                $jars[$id] = (Get-Item -LiteralPath "$distribution/$id-$TargetProject-$($versions[$id]).jar").FullName
            }
            & "$HammerDir/scripts/test_hammer.ps1" @options -WorkshopJar $jars.builders_workshop -ExtraModJar @($jars.florafauna,$jars.frenchies)
            Test-IntegrationPhase $case $name 1 "$output/hammer"
        }
        $case.status = 'passed'
    } catch {
        $case.error = $_.Exception.Message
        if ($output) { $case.logs = @(Get-ChildItem -LiteralPath $output -Recurse -Filter 'phase-*.log' | ForEach-Object FullName) }
        Write-Warning $case.error
    }
}

[IO.Directory]::CreateDirectory((Split-Path $EvidencePath -Parent)) | Out-Null
$evidence = [IO.File]::Open($EvidencePath, 'CreateNew', 'Write', 'None')
try {
    $kind = if ($PrepareOnly) { 'Headless' } else { 'ScriptedClient' }
    & "$Workspace/Invoke-MinecraftCheck.ps1" -Kind $kind -Checkout @($roots.Values) -Run {
        $PSNativeCommandUseErrorActionPreference = $false
        foreach ($id in $roots.Keys) {
            $dir = $roots[$id]
            $props = Get-Content -LiteralPath "$dir/gradle.properties" -Raw | ConvertFrom-StringData
            $game = Get-Content -LiteralPath "$dir/versions/$TargetProject/gradle.properties" -Raw | ConvertFrom-StringData
            if ($props.mod_id -cne $id -or !$props.mod_version -or $game.minecraft_version -cne $Target) {
                throw "Wrong checkout for $id on $TargetProject in $dir"
            }
            $versions[$id] = $props.mod_version
        }
        New-IntegrationSave
        if ($PrepareOnly) { $report.status = 'prepared'; return }
        if ($env:MINECRAFT_PLAYTEST_INPUT -cne 'hidden') { throw 'Integration clients require protected input.' }
        foreach ($name in $selected) { Invoke-IntegrationCase $name }
        if ($report.scenarios.Values.status -contains 'failed') { throw "Failed integration checks. See $EvidencePath" }
        $report.status = 'passed'
    }
} catch {
    $report.error = $_.Exception.Message
    throw
} finally {
    try {
        $bytes = [Text.Encoding]::UTF8.GetBytes(($report | ConvertTo-Json -Depth 6))
        $evidence.Write($bytes, 0, $bytes.Length)
    } finally { $evidence.Dispose() }
}
