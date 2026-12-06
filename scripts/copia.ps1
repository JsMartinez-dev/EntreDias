param([Parameter(Mandatory)][string]$Archivo,[string]$RestaurarEn,[string]$Datos=(Join-Path $env:LOCALAPPDATA 'EntreDias'),[int]$PuertoBD=55439)
$ErrorActionPreference='Stop'
$pg=if($env:PG_BIN){$env:PG_BIN}else{Get-ChildItem "$env:ProgramFiles/PostgreSQL" -Directory | Sort-Object Name -Descending | Select-Object -First 1 | ForEach-Object {Join-Path $_.FullName 'bin'}}
$env:PGPASSWORD=(Get-Content (Join-Path $Datos 'local.json') -Raw | ConvertFrom-Json).db
$conn=@('-h','127.0.0.1','-p',"$PuertoBD",'-U','diario')
if($RestaurarEn){
 if($RestaurarEn -notmatch '^copia_[a-z0-9_]+$'){throw 'Utiliza un nombre nuevo que comience por copia_.'}
 & "$pg/createdb.exe" @conn $RestaurarEn
 if($LASTEXITCODE){throw 'No se pudo crear una base nueva para la restauración.'}
 & "$pg/pg_restore.exe" @conn -d $RestaurarEn --single-transaction --exit-on-error $Archivo
}else{
 if(Test-Path $Archivo){throw 'El archivo de destino ya existe.'}
 & "$pg/pg_dump.exe" @conn -Fc --exclude-table-data=public.spring_session --exclude-table-data=public.spring_session_attributes -f $Archivo entre_dias
}
if($LASTEXITCODE){throw 'La operación de copia falló.'}

