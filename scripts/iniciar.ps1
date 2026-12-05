param([switch]$SinNavegador,[switch]$Recompilar,[string]$Datos=(Join-Path $env:LOCALAPPDATA 'EntreDias'),[int]$Puerto=8087,[int]$PuertoBD=55439)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$pg=if($env:PG_BIN){$env:PG_BIN}else{Get-ChildItem "$env:ProgramFiles/PostgreSQL" -Directory | Sort-Object Name -Descending | Select-Object -First 1 | ForEach-Object {Join-Path $_.FullName 'bin'}}
if(!$pg){throw 'Instala PostgreSQL o configura PG_BIN.'}
$null=New-Item -Force -ItemType Directory $Datos
$secretFile=Join-Path $Datos 'local.json'
if(!(Test-Path $secretFile)){
 $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
 function New-Secret {$bytes=New-Object byte[] 32;$rng.GetBytes($bytes);[Convert]::ToBase64String($bytes)}
 $config=@{db=New-Secret}
 $config | ConvertTo-Json | Set-Content $secretFile -Encoding Ascii
}
$config=Get-Content $secretFile -Raw | ConvertFrom-Json
$env:DATABASE_USER='diario'
$env:DATABASE_PASSWORD=$config.db
$env:PGPASSWORD=$config.db
$env:DATABASE_URL="jdbc:postgresql://127.0.0.1:$PuertoBD/entre_dias"
$env:PORT="$Puerto"
$env:FRONTEND_STATIC_LOCATION='classpath:/static/'
$cluster=Join-Path $Datos 'postgres'
if(!(Test-Path "$cluster/PG_VERSION")){
 $pw=Join-Path $Datos 'init-password.tmp'
 try{$config.db | Set-Content $pw -Encoding Ascii
 & "$pg/initdb.exe" -D $cluster -U diario --encoding=UTF8 --locale=C --auth=scram-sha-256 "--pwfile=$pw"
 if($LASTEXITCODE){throw 'Falló la inicialización de PostgreSQL.'}
 }finally{Remove-Item -LiteralPath $pw -ErrorAction SilentlyContinue}
}
& "$pg/pg_ctl.exe" status -D $cluster *> $null
if($LASTEXITCODE){& "$pg/pg_ctl.exe" start -D $cluster -l "$Datos/postgres.log" -o "-p $PuertoBD -h 127.0.0.1" -w;if($LASTEXITCODE){throw 'PostgreSQL no arrancó. Consulta postgres.log.'}}
$dbcheck=& "$pg/psql.exe" -h 127.0.0.1 -p $PuertoBD -U diario -d postgres -Atc "select datname from pg_database where datname='entre_dias'"
if($LASTEXITCODE){throw 'No se pudo consultar PostgreSQL.'}
if(!$dbcheck){& "$pg/createdb.exe" -h 127.0.0.1 -p $PuertoBD -U diario entre_dias;if($LASTEXITCODE){throw 'No se pudo crear la base.'}}
$jar=Join-Path $root 'backend/target/diario-1.0.0.jar'
if($Recompilar -or !(Test-Path $jar)){
 Push-Location "$root/frontend"
 try{
  & npm.cmd ci --no-audit --no-fund
  if($LASTEXITCODE){throw 'Falló npm ci.'}
  & npm.cmd run build -- --outDir ../backend/src/main/resources/static --emptyOutDir
  if($LASTEXITCODE){throw 'Falló el build web.'}
 }finally{Pop-Location}
 $mvn=Get-Command mvn.cmd -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -First 1
 if(!$mvn){$mvn=Get-ChildItem "$env:USERPROFILE/.m2/wrapper/dists" -Filter mvn.cmd -Recurse | Sort-Object FullName -Descending | Select-Object -ExpandProperty FullName -First 1}
 if(!$mvn){throw 'Instala Maven 3.9 o posterior.'}
 & $mvn -f "$root/backend/pom.xml" package -B -ntp
 if($LASTEXITCODE){throw 'Falló la compilación de la API.'}
}
$url="http://127.0.0.1:$Puerto"
function Ready {try{return (Invoke-RestMethod "$url/api/v1/health" -TimeoutSec 2).ready}catch{return $false}}
if(!(Ready)){
 $javaCandidates=@()
 if($env:JAVA_HOME){$javaCandidates+=Join-Path $env:JAVA_HOME 'bin/java.exe'}
 $javaCandidates+="$env:ProgramFiles/Java/jdk-25/bin/java.exe"
 $javaCandidates+=Join-Path $env:USERPROFILE '.jdk/jdk-25/bin/java.exe'
 $pathJava=Get-Command java.exe -ErrorAction SilentlyContinue
 if($pathJava){$javaCandidates+=$pathJava.Source}
 $java=$null
 foreach($candidate in ($javaCandidates | Select-Object -Unique)){
  if(!(Test-Path $candidate)){continue}
  $versionLine=& $candidate -version 2>&1 | Select-String -Pattern 'version "(\d+)' | Select-Object -First 1
  if($versionLine -and [int]$versionLine.Matches.Groups[1].Value -ge 25){$java=$candidate;break}
 }
 if(!$java){throw 'Instala Java 25 LTS o posterior, configura JAVA_HOME y vuelve a iniciar el diario.'}
 $runJar=Join-Path $Datos 'diario.jar'
 Copy-Item -LiteralPath $jar -Destination $runJar -Force
 $proc=Start-Process $java -ArgumentList @('-Xms48m','-Xmx256m','-jar',("`""+$runJar+"`"")) -WindowStyle Hidden -PassThru -RedirectStandardError "$Datos/api-error.log" -RedirectStandardOutput "$Datos/api.log"
 $proc.Id | Set-Content "$Datos/api.pid"
 for($i=0;$i -lt 90;$i++){if(Ready){break};if($proc.HasExited){throw "La API se detuvo. Consulta $Datos/api.log"};Start-Sleep -Seconds 1}
 if(!(Ready)){throw "La API no respondió. Consulta $Datos/api.log"}
}
if(!$SinNavegador){Start-Process $url}
Write-Output "Entre días disponible en http://127.0.0.1:$Puerto"

