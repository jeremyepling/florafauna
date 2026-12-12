#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Runtime,
    [string]$Profile = (Join-Path $env:APPDATA 'ModrinthApp/profiles/26.1.2 NeoForge'),
    [string]$OutputDirectory,
    [ValidateRange(1,9999)][int]$Edition = 1,
    [switch]$Install
)
$ErrorActionPreference = 'Stop'
$checkout = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$workspace = @('../../workspace', '../../../workspace') |
    ForEach-Object { [IO.Path]::GetFullPath((Join-Path $checkout $_)) } |
    Where-Object { Test-Path -LiteralPath (Join-Path $_ 'Invoke-MinecraftCheck.ps1') } |
    Select-Object -First 1
if (!$workspace) { throw 'Could not find the Minecraft workspace launcher.' }
$Profile = (Resolve-Path -LiteralPath $Profile).Path
$Runtime = (Resolve-Path -LiteralPath $Runtime).Path
if (!$OutputDirectory) { $OutputDirectory = Join-Path $workspace 'builds/playtest-worlds' }
$OutputDirectory = [IO.Path]::GetFullPath($OutputDirectory)
$mods = Join-Path $Profile 'mods'
if (!$env:JAVA_HOME) { throw 'Set JAVA_HOME to JDK 25.' }
$java = Join-Path $env:JAVA_HOME 'bin/java.exe'
if (!(Test-Path -LiteralPath $java -PathType Leaf) -or
    !(Select-String -LiteralPath "$env:JAVA_HOME/release" -Pattern '^JAVA_VERSION="25[."]' -Quiet)) {
    throw 'Set JAVA_HOME to JDK 25.'
}

$name = 'FloraFauna Field Garden'
if ($Edition -gt 1) { $name += " $Edition" }
$stamp = Get-Date -Format 'yyyy-MM-dd-HHmmss'
$archive = Join-Path $OutputDirectory "$name - 26.1.2 - $stamp.zip"
$saves = Join-Path $Profile 'saves'
$destination = Join-Path $saves $name
if ($Install -and (Test-Path -LiteralPath $destination)) {
    throw "Already installed at $destination. Use -Edition $($Edition + 1) for a fresh copy."
}
$work = [IO.Directory]::CreateDirectory((Join-Path $checkout '.tmp')).FullName
& "$workspace/Invoke-MinecraftCheck.ps1" -Kind Headless -Checkout $checkout -Run {
    & python -B scripts/field_garden/build_world.py $Runtime $mods $archive --java $java --work-dir $work --edition $Edition
    if ($LASTEXITCODE) { throw "World validation failed. Inspect the private server logs in $work." }
}
if ($Install) {
    # Build outside saves and publish the completed directory in a single rename.
    $stage = Join-Path $Profile ('.field-garden-' + [guid]::NewGuid().ToString('N'))
    [IO.Compression.ZipFile]::ExtractToDirectory($archive, $stage)
    $source = Join-Path $stage $name
    if (!(Test-Path -LiteralPath "$source/level.dat" -PathType Leaf)) { throw 'Invalid Field Garden export' }
    [IO.Directory]::CreateDirectory($saves) | Out-Null
    # The workspace watcher looks for a closed Minecraft session before copying a new save.
    [IO.File]::WriteAllBytes((Join-Path $source 'session.lock'), [byte[]](0xE2, 0x98, 0x83))
    [IO.Directory]::Move($source, $destination)
    [IO.Directory]::Delete($stage, $false)
    Write-Host "Installed $destination"
}
