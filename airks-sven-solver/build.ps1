param([string]$Prism = (Join-Path $env:APPDATA 'PrismLauncher'), [string]$FabricApi)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (!$FabricApi) {
        $FabricApi = (Get-ChildItem (Join-Path $Prism 'instances') -Recurse -Filter 'fabric-api-*+26.2.jar' | Select-Object -First 1).FullName
    }
    if (!$FabricApi) { throw 'Supply -FabricApi with the path to Fabric API for 26.2.' }
    $FabricApi = (Resolve-Path -LiteralPath $FabricApi).Path
    $libs = Join-Path $Prism 'libraries'
    $client = Join-Path $libs 'com\mojang\minecraft\26.2\minecraft-26.2-client.jar'
    if (!(Test-Path -LiteralPath $client)) { throw 'The Prism library must contain Minecraft 26.2.' }
    # A fresh build directory prevents removed classes from leaking into a release.
    $build = Join-Path $PSScriptRoot ('build/' + [guid]::NewGuid().ToString('N'))
    $classes = Join-Path $build classes
    New-Item -ItemType Directory -Force $classes | Out-Null
    Push-Location $build
    try { & jar xf $FabricApi; if ($LASTEXITCODE) { throw 'Fabric API extraction failed.' } }
    finally { Pop-Location }
    $deps = @($client) + @(Get-ChildItem "$build/META-INF/jars" -Filter '*.jar' | ForEach-Object FullName) +
        @(Get-ChildItem $libs -Recurse -Filter '*.jar' | Where-Object { $_.FullName -notmatch '[\\/]com[\\/]mojang[\\/]minecraft[\\/]' } | Sort-Object FullName -Descending | ForEach-Object FullName)
    $cp = $deps -join ';'
    $sources = Get-ChildItem src/main/java -Recurse -Filter '*.java'
    $argsFile = Join-Path $build javac.args
    $arguments = @('--release','25','-encoding','UTF-8','-proc:none','-d',$classes,'-classpath',$cp) + @($sources.FullName)
    $arguments | ForEach-Object { '"' + $_.Replace('\','/') + '"' } | Set-Content $argsFile -Encoding utf8NoBOM
    & javac "@$argsFile"
    if ($LASTEXITCODE) { throw 'Compilation failed.' }
    $tests = Get-ChildItem src/test/java -Recurse -Filter '*.java'
    & javac --release 25 -classpath $classes -d $build @($tests.FullName)
    if ($LASTEXITCODE) { throw 'Test compilation failed.' }
    & java -ea -classpath "$build;$classes" kca.sven.MergeWindowTest
    if ($LASTEXITCODE) { throw 'Merge tests failed.' }
    & java -ea -classpath "$build;$classes" kca.sven.LaunchTimingTest
    if ($LASTEXITCODE) { throw 'Takeoff timing tests failed.' }
    & java -ea -classpath "$build;$classes" kca.sven.PhaseAndSearchTest
    if ($LASTEXITCODE) { throw 'Phase and search tests failed.' }
    New-Item -ItemType Directory -Force dist | Out-Null
    & jar --create --file dist/AirksSvenSolver-0.8.1-mc26.2.jar -C $classes . -C src/main/resources .
    if ($LASTEXITCODE) { throw 'Packaging failed.' }
} finally { Pop-Location }
