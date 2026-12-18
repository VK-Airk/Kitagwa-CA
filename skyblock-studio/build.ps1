param(
 [string]$ClientJar = (Join-Path $PSScriptRoot '../sources/client-26.2.jar'),
 [string]$Libraries = (Join-Path $env:APPDATA 'PrismLauncher/libraries'),
 [string]$FabricApi = (Join-Path $env:APPDATA 'PrismLauncher/instances/SkyBlock Studio/minecraft/mods/fabric-api-0.161.0+26.2.jar')
)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$buildPath=Join-Path $PSScriptRoot 'out'
$deps=New-Item -ItemType Directory -Force (Join-Path $buildPath 'deps')
$version=(Get-Content (Join-Path $PSScriptRoot 'src/main/resources/fabric.mod.json') -Raw | ConvertFrom-Json).version
$classes=New-Item -ItemType Directory -Force (Join-Path $buildPath "classes-$version")
$zip=[IO.Compression.ZipFile]::OpenRead((Resolve-Path $FabricApi))
try {foreach($e in $zip.Entries | Where-Object FullName -like 'META-INF/jars/*.jar'){
 [IO.Compression.ZipFileExtensions]::ExtractToFile($e,(Join-Path $deps $e.Name),$true)
}} finally {$zip.Dispose()}
$cp=@((Resolve-Path $ClientJar).Path)+@(Get-ChildItem $deps,$Libraries -Filter '*.jar' -Recurse | ForEach-Object { $_.FullName })
$opts=@('--release','25','-encoding','UTF-8','-proc:none','-cp',('"'+(($cp -join ';').Replace('\','/'))+'"'),'-d',('"'+($classes.FullName.Replace('\','/'))+'"'))
$opts+=@(Get-ChildItem (Join-Path $PSScriptRoot src/main/java) -Recurse -Filter '*.java' | ForEach-Object { '"'+$_.FullName.Replace('\','/')+'"' })
$argfile=Join-Path $buildPath 'compile.args'
[IO.File]::WriteAllLines($argfile,$opts)
& javac "@$argfile"
if($LASTEXITCODE -ne 0){throw 'Compilation failed.'}
& jar --create --file (Join-Path $buildPath "SkyBlockStudio-$version+26.2.jar") -C $classes . -C (Join-Path $PSScriptRoot 'src/main/resources') .
if($LASTEXITCODE -ne 0){throw 'Packaging failed.'}


