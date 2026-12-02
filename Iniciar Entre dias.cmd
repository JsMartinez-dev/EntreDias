@echo off
powershell.exe -NoProfile -Command "try { if ((Invoke-RestMethod 'http://127.0.0.1:8087/api/v1/health' -TimeoutSec 3).ready) { exit 0 } } catch {} ; exit 1"
if errorlevel 1 (
  echo En IntelliJ IDEA, abre Diario.java y pulsa Run en el metodo main.
  pause
  exit /b 1
)
powershell.exe -NoProfile -Command "try { if ((Invoke-WebRequest 'http://127.0.0.1:5173/' -UseBasicParsing -TimeoutSec 3).StatusCode -eq 200) { exit 0 } } catch {} ; exit 1"
if errorlevel 1 (
  echo En la carpeta frontend, ejecuta npm run dev.
  pause
  exit /b 1
)
start "" "http://127.0.0.1:5173/"

