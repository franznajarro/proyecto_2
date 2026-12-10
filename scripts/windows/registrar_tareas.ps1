# Registra el respaldo diario en el Programador de tareas de Windows (equivalente a cron). Ejecutar como administrador.
$script = Join-Path $PSScriptRoot "backup_db.ps1"
$accion = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$script`""
$disparador = New-ScheduledTaskTrigger -Daily -At 2:00am
Register-ScheduledTask -TaskName "Proyecto2-Respaldo-Diario" -Action $accion -Trigger $disparador -Description "Respaldo diario de proyecto_2_db" -Force
Write-Output "Tarea registrada. Verifique con: Get-ScheduledTask -TaskName Proyecto2-Respaldo-Diario"
