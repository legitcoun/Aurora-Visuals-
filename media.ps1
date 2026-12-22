# Prints the current Windows media session (title, artist, position) twice a second.
# It only reads, and exits when Minecraft closes.
param([int]$ParentPid)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime

$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]

function Await($operation, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation))
    $task.Wait(-1) | Out-Null
    $task.Result
}

$managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
$manager = Await ($managerType::RequestAsync()) $managerType

function B64($text) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$text)) }

while (Get-Process -Id $ParentPid -ErrorAction SilentlyContinue) {
    $line = 'NONE'
    try {
        $session = $manager.GetCurrentSession()
        if ($session) {
            $props = Await ($session.TryGetMediaPropertiesAsync()) $propsType
            $timeline = $session.GetTimelineProperties()
            $playing = $session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'
            $position = $timeline.Position.TotalMilliseconds
            if ($playing) {
                $age = ([DateTimeOffset]::Now - $timeline.LastUpdatedTime).TotalMilliseconds
                if ($age -gt 0 -and $age -lt 3600000) { $position += $age }
            }
            if ($props.Title) {
                $line = '{0}|{1}|{2}|{3}|{4}' -f (B64 $props.Title), (B64 $props.Artist),
                    [long]$position, [long]$timeline.EndTime.TotalMilliseconds, [int]$playing
            }
        }
    } catch { $line = 'NONE' }
    [Console]::Out.WriteLine($line)
    [Console]::Out.Flush()
    Start-Sleep -Milliseconds 500
}
