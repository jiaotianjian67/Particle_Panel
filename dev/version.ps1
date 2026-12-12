param(
    [ValidateSet('status','check')] [string]$Action = 'status',
    [switch]$Online,
    [switch]$Install
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$python = "$HOME/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe"
if (!(Test-Path -LiteralPath $python)) { $python = 'python' }

function Sync-ParticleJar([string]$Instance, [System.IO.FileInfo]$Jar) {
    $mods = (Resolve-Path -LiteralPath (Join-Path $Instance 'mods')).Path
    $dest = Join-Path $mods $Jar.Name
    $hash = (Get-FileHash -LiteralPath $Jar.FullName).Hash
    $backup = Join-Path $Instance ('backups/particlepanel-' + (Get-Date -Format yyyyMMdd-HHmmssfff))
    [IO.Directory]::CreateDirectory($backup) | Out-Null
    $stage = Join-Path $backup 'staged.tmp'
    Copy-Item -LiteralPath $Jar.FullName -Destination $stage
    if ((Get-FileHash -LiteralPath $stage).Hash -ne $hash) { throw 'Staging hash mismatch' }
    $installed = $false
    try {
        foreach ($old in Get-ChildItem -LiteralPath $mods -File -Filter 'particlepanel-*.jar') {
            Move-Item -LiteralPath $old.FullName -Destination $backup
        }
        Move-Item -LiteralPath $stage -Destination $dest
        $installed = $true
        if ((Get-FileHash -LiteralPath $dest).Hash -ne $hash) { throw 'Install hash mismatch' }
    } catch {
        if ($installed) { Move-Item -LiteralPath $dest -Destination $stage }
        foreach ($saved in Get-ChildItem -LiteralPath $backup -Filter '*.jar') {
            Move-Item -LiteralPath $saved.FullName -Destination $mods
        }
        throw
    }
    Write-Output "$dest SHA256=$hash"
}

Push-Location $root
try {
    $version = (Get-Content -Raw -Encoding UTF8 src/main/resources/fabric.mod.json | ConvertFrom-Json).version
    $build = (Select-String '^VERSION="([^"]+)"' build.sh).Matches[0].Groups[1].Value
    git status -sb
    git log -1 --oneline
    if ($build -ne "$version+26.1.2") { throw "Version mismatch $build / $version" }
    Write-Output "Build $build"
    if ($Online) {
        $api = 'https://api.github.com/repos/jiaotianjian67/Particle_Panel'
        $stable = Invoke-RestMethod "$api/releases/latest"
        Write-Output "Stable $($stable.tag_name) assets=$($stable.assets.Count) $($stable.html_url)"
        $series = ($version.Split('.')[0..1] -join '.')
        git ls-remote origin refs/heads/main "refs/heads/beta/$series" "refs/tags/$($stable.tag_name)^{}"
        if ($LASTEXITCODE) { throw 'Cannot verify remote refs' }
        $items = Invoke-RestMethod "$api/issues?state=open&per_page=100"
        foreach ($item in $items) {
            $kind = if ($item.pull_request) { 'PR' } else { 'Issue' }
            Write-Output "$kind #$($item.number) $($item.title) milestone=$($item.milestone.title)"
        }
        if ($items.Count -eq 100) { Write-Warning 'First 100 open items only' }
    }
    if ($Action -eq 'status') { return }
    if ($env:PPPACK -eq '1') { throw 'Unset PPPACK to use the isolated test world' }
    & 'C:/Program Files/Git/bin/bash.exe' ./build.sh
    if ($LASTEXITCODE) { throw 'Build failed' }
    $jar = Get-Item -LiteralPath "dist/particlepanel-$build.jar"
    Sync-ParticleJar "$root/test" $jar
    foreach ($mode in 'both','viewport') {
        & $python make_launcher.py TestWorld "-Dparticlepanel.autotest=$mode" '-Dparticlepanel.autoclose=true'
        if ($LASTEXITCODE) { throw 'Launcher generation failed' }
        $log = "test/$mode-$build.log"
        cmd.exe /c "test\run.bat >$log 2>&1"
        $marker = if ($mode -eq 'both') { 'finished, tracked=' } else { 'viewport test PASSED' }
        if ($LASTEXITCODE -or !(Select-String -Quiet -SimpleMatch $marker $log) -or
            !(Select-String -Quiet -SimpleMatch 'fw validate -> ok=634 bad=0 total=634' $log) -or
            !(Select-String -Quiet '^EXITCODE=0$' $log) -or (Select-String -Quiet '\[AUTOTEST\].*FAIL' $log)) {
            throw "Check $log"
        }
        Write-Output "$mode PASS 634/634 $log"
    }
    if ($Install) { Sync-ParticleJar 'E:\.minecraft\versions\PWT&TACS' $jar }
} finally {
    Pop-Location
}
