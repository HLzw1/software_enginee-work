$ErrorActionPreference = 'Stop'
Write-Output 'Stopping any running instances of demo-0.0.1-SNAPSHOT.jar...'
$procs = Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -match 'demo-0.0.1-SNAPSHOT.jar' }
foreach($p in $procs){
    try{ Stop-Process -Id $p.ProcessId -Force -ErrorAction Stop; Write-Output "Stopped PID $($p.ProcessId)" } catch { Write-Output "Failed to stop PID $($p.ProcessId): $_" }
}
Start-Sleep -Seconds 1
Write-Output 'Starting jar in foreground (logs will appear below)...'
cd 'e:\git_Library\Vue-Springboot-Library\SpringBoot'
# Start jar in foreground
& java -jar target\demo-0.0.1-SNAPSHOT.jar
