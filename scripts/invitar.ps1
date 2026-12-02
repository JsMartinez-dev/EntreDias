param([string]$Datos=(Join-Path $env:LOCALAPPDATA 'EntreDias'),[int]$PuertoBD=55439)
$ErrorActionPreference='Stop'
$pg=if($env:PG_BIN){$env:PG_BIN}else{Get-ChildItem "$env:ProgramFiles/PostgreSQL" -Directory | Sort-Object Name -Descending | Select-Object -First 1 | ForEach-Object {Join-Path $_.FullName 'bin'}}
$env:PGPASSWORD=(Get-Content (Join-Path $Datos 'local.json') -Raw | ConvertFrom-Json).db
$token=[Guid]::NewGuid().ToString('N')+[Guid]::NewGuid().ToString('N')
$digest=[Security.Cryptography.SHA256]::Create().ComputeHash([Text.Encoding]::UTF8.GetBytes($token))
$hash=[BitConverter]::ToString($digest).Replace('-','').ToLowerInvariant()
& "$pg/psql.exe" -h 127.0.0.1 -p $PuertoBD -U diario -d entre_dias -qc "insert into invitation(hash) values ('$hash')"
if($LASTEXITCODE){throw 'No se pudo emitir la invitación.'}
Write-Output $token

