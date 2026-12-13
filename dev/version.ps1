param(
    [ValidateSet('status','handoff','start','build','check','install','bench','prepare','publish','verify','docs','check-multi','check-server','install-server')]
    [string]$Action = 'status',
    [string]$Version, [string]$Target, [string]$Title,
    [string]$Baseline, [ValidateRange(1,10)][int]$Rounds = 3,
    [switch]$Online, [switch]$Install, [switch]$Refresh,
    [switch]$Apply, [string]$ApproveSha
)
$ErrorActionPreference = 'Stop'
$python = "$HOME/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe"
if (!(Test-Path -LiteralPath $python)) { $python = 'python' }
$cli = @($Action,'--rounds',"$Rounds")
foreach ($key in 'Version','Target','Title','Baseline','ApproveSha') {
    $value = Get-Variable -Name $key -ValueOnly
    if ($value) { $cli += @("--$($key.ToLowerInvariant())",$value) }
}
foreach ($key in 'Online','Install','Refresh','Apply') {
    if (Get-Variable -Name $key -ValueOnly) { $cli += "--$($key.ToLowerInvariant())" }
}
& $python -X utf8 "$PSScriptRoot/workflow.py" @cli
exit $LASTEXITCODE
