#Requires -Version 7.0
# Run Minecraft clients against fresh copies of a closed save. Each scenario has its own copy.
[CmdletBinding(DefaultParameterSetName = 'Selected')]
param(
    [Parameter(ParameterSetName = 'Selected', Position = 0)]
    [ValidateSet('companions', 'recovery', 'pods', 'transport', 'slime', 'spider', 'plots', 'barrier', 'onboarding')]
    [string[]]$Scenario,
    [Parameter(ParameterSetName = 'Full')]
    [switch]$All,
    [ValidateSet('all', 'none', 'hammer', 'frenchies', 'builders-workshop')]
    [string]$DevMods,
    [string]$HammerDir,
    [string]$FrenchiesDir,
    [string]$WorkshopDir,
    [string]$SourceWorld,
    [switch]$Offline,
    [switch]$PrepareOnly,
    [switch]$SkipData,
    [ref]$OutputRoot,
    [ValidateSet('1.21.1', '26.1.2', '26.3', '26.4.1')][string]$Target = '1.21.1',
    [ValidateSet('neoforge', 'fabric')][string]$Loader = 'neoforge'
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
if ($IsWindows -and !$PrepareOnly -and (
        $env:MINECRAFT_PLAYTEST_INPUT -cne 'hidden' -or $env:ALSOFT_DRIVERS -cne 'null' -or
        $env:JAVA_TOOL_OPTIONS -cnotmatch '(?:^|\s)"-javaagent:[^"]+[\\/]mouse\.jar=hidden"(?:\s|$)')) {
    throw 'Run through workspace/Invoke-MinecraftCheck.ps1 -Kind ScriptedClient with the hidden input and audio guard.'
}
if ($All) {
    $Scenario = @('recovery', 'pods', 'transport', 'slime', 'spider', 'plots', 'barrier', 'onboarding')
} elseif (!$Scenario) {
    throw 'Choose a client scenario, e.g. -Scenario recovery, or use -All for the full gameplay suite.'
}
if ($Scenario -contains 'companions') {
    if ($DevMods -and $DevMods -ne 'all') { throw 'The companions scenario exercises all four mods. Use -DevMods all.' }
    $DevMods = 'all'
}
$checkout = Split-Path $PSScriptRoot -Parent
$project = "$Target-$Loader"
$targetDir = Join-Path $checkout "versions/$project"
$optionsTemplate = Join-Path $checkout 'dev/options-template.txt'
if ($Target -eq '26.3') { $optionsTemplate = Join-Path $checkout "versions/$Target-neoforge/dev/options-template.txt" }
$runId = [guid]::NewGuid().ToString('N')
$runRoot = Join-Path $targetDir ".tmp/world-playtests/$runId"
if ($OutputRoot) { $OutputRoot.Value = $runRoot }
if (!$SourceWorld -or [IO.Path]::GetExtension($SourceWorld) -eq '.zip') {
    $resolver = $null
    for ($directory = Get-Item -LiteralPath $checkout; $directory; $directory = $directory.Parent) {
        $candidate = Join-Path $directory.FullName 'workspace/Resolve-FieldDay.ps1'
        if (Test-Path -LiteralPath $candidate -PathType Leaf) {
            $resolver = $candidate
            break
        }
    }
    if ($resolver) {
        $fieldDayMods = @('florafauna')
        $fieldDayMods += switch ($DevMods) {
            'all' { 'block_and_brush'; 'frenchies'; 'hammer' }
            'builders-workshop' { 'block_and_brush' }
            'frenchies' { 'frenchies' }
            'hammer' { 'hammer' }
        }
        $SourceWorld = & $resolver -Target $Target -Loader $Loader -Mods $fieldDayMods `
            -SourceWorld $SourceWorld -Destination (Join-Path $runRoot 'baseline')
    } elseif ($SourceWorld) {
        throw 'Install minecraft-workspace to open Field Day archives.'
    }
}
if (!$SourceWorld) {
    $profile = switch ($DevMods) {
        'all' { 'builders-workshop-frenchies-hammer' }
        { !$_ -or $_ -eq 'none' } { 'core' }
        default { $_ }
    }
    $SourceWorld = if ($Loader -eq 'fabric') { Join-Path $targetDir 'run/client/saves/dev' }
        else { Join-Path $targetDir "run/client-$(Split-Path $checkout -Leaf)-$profile/saves/dev" }
    if (!(Test-Path -LiteralPath $SourceWorld)) {
        throw "Create a dev world in the $profile profile or pass -SourceWorld with a closed save."
    }
}
$world = (Resolve-Path -LiteralPath $SourceWorld).Path
$level = Join-Path $world 'level.dat'
if (!(Test-Path -LiteralPath $level -PathType Leaf)) { throw "Missing level.dat in $world" }
if (@($Scenario | Sort-Object -Unique).Count -ne $Scenario.Count) { throw 'Select each scenario only once.' }
if ($runRoot.StartsWith($world + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'The test output cannot be inside the source save.'
}
if ((Get-Item -LiteralPath $world).Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) -or
        (Get-ChildItem -LiteralPath $world -Recurse -Force -Attributes ReparsePoint | Select-Object -First 1)) {
    throw 'Choose a self-contained save without symbolic links or junctions.'
}
$options = @('--console=plain', '-PskipPlaytestSync')
if ($DevMods) { $options += "-PdevMods=$DevMods" }
if ($HammerDir) { $options += "-PhammerDir=$((Resolve-Path -LiteralPath $HammerDir).Path)" }
if ($FrenchiesDir) { $options += "-PfrenchiesDir=$((Resolve-Path -LiteralPath $FrenchiesDir).Path)" }
if ($WorkshopDir) { $options += "-Pbuilders-workshopDir=$((Resolve-Path -LiteralPath $WorkshopDir).Path)" }
if ($Offline) { $options += '--offline' }
$hash = (Get-FileHash -LiteralPath $level).Hash
Write-Host "Source save: $world"
Write-Host "Test worlds, logs and results: $runRoot"

Push-Location -LiteralPath $checkout
try {
    $lock = $null
    try {
        $lockPath = Join-Path $world 'session.lock'
        if (Test-Path -LiteralPath $lockPath) {
            try { $lock = [IO.File]::Open($lockPath, 'Open', 'Read', 'Read') }
            catch [IO.IOException] { throw "Close the source world before copying it: $world" }
        }
        foreach ($name in $Scenario) {
            $gameDir = Join-Path $runRoot $name
            $copy = Join-Path $gameDir 'saves/playtest'
            [IO.Directory]::CreateDirectory($copy) | Out-Null
            & robocopy $world $copy /E /XJ /XF session.lock /R:0 /W:0 /NFL /NDL /NJH /NJS /NP | Out-Null
            if ($LASTEXITCODE -ge 8) { throw "Could not copy $world into $copy (robocopy exit $LASTEXITCODE)." }
            if ((Get-FileHash -LiteralPath (Join-Path $copy 'level.dat')).Hash -ne $hash) {
                throw 'Source save changed during the copy.'
            }
            Set-Content -LiteralPath (Join-Path $gameDir '.florafauna-playtest') -Value $name
            $gameOptions = (Get-Content -LiteralPath $optionsTemplate) -replace '^pauseOnLostFocus:.*','pauseOnLostFocus:false'
            $gameOptions | Set-Content -LiteralPath (Join-Path $gameDir 'options.txt')
        }
    } finally { if ($lock) { $lock.Dispose() } }

    if ($PrepareOnly) {
        $Scenario | ForEach-Object { Join-Path $runRoot "$_/saves/playtest" }
        return
    }

    if (!$SkipData) {
        & .\gradlew.bat @options ":${project}:runData" *> (Join-Path $runRoot 'datagen.log')
        if ($LASTEXITCODE -ne 0) { throw "Data generation failed. See $runRoot/datagen.log" }
    } elseif ($Loader -eq 'fabric') {
        # The integration runner prepared these resources under the same four checkout locks.
        $options += '-x', ":$Target-neoforge:runData"
    }
    $failed = @()
    foreach ($name in $Scenario) {
        $gameDir = Join-Path $runRoot $name
        $phases = if ($name -in 'spider', 'barrier', 'onboarding') { @(1) } else { @(1, 2) }
        foreach ($phase in $phases) {
            Write-Host "Launching $name phase $phase ..."
            $log = Join-Path $gameDir "phase-$phase.log"
            & .\gradlew.bat @options "-PplaytestId=$runId" "-PplaytestScenario=$name" "-PplaytestPhase=$phase" ":${project}:runWorldPlaytest" *> $log
            $exitCode = $LASTEXITCODE
            $resultPath = Join-Path $gameDir "phase-$phase.result"
            $result = if (Test-Path -LiteralPath $resultPath) { (Get-Content -Raw -LiteralPath $resultPath).Trim() } else { 'Missing client result' }
            Write-Host "$name phase $phase (Gradle $exitCode): $result  $log"
            if ($exitCode -ne 0 -or $result -ne 'PASS') {
                $failed += "$name phase $phase"
                break
            }
        }
    }
    if ($failed.Count) { throw "Failed playtests: $($failed -join ', '). Logs: $runRoot" }
} finally { Pop-Location }
