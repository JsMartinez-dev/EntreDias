# Ejecutar y conservar el diario

## Operar Vala

El nombre visible es Vala. La base `entre_dias`, la cookie JSESSIONID, los borradores IndexedDB, las rutas y las claves de los objetos conservan los identificadores de las instalaciones existentes.

En Compose puedes pasar HTTPS_ONLY, SPRING_PROFILES_ACTIVE, TRUSTED_PROXY_CIDRS y la configuración R2/AWS desde el entorno. El puerto publicado por defecto queda en loopback. Para la operación local basta con DATABASE_PASSWORD.

Detrás de un proxy que termina TLS, activa `SPRING_PROFILES_ACTIVE=proxy` y configura `TRUSTED_PROXY_CIDRS` con las direcciones o subredes exclusivas del proxy. Restringe el puerto del backend a ese proxy. El proxy debe reemplazar las cabeceras X-Forwarded-For y X-Forwarded-Proto recibidas del cliente. Este perfil activa la cookie Secure. El perfil directo ignora las cabeceras reenviadas.

Para instalaciones con escalado a cero, ejecuta el mismo artefacto como trabajo programado con `java -jar backend/target/diario-1.0.0.jar --maintenance`, las mismas credenciales y el mismo bucket. Procesa un lote de papelera y medios y termina sin servir HTTP. Configura la frecuencia y monitoriza el código de salida y la acumulación según el volumen real.

Para el ensayo R2, configura R2_ENDPOINT, las credenciales AWS del SDK, VALA_TEST_R2_BUCKET y VALA_TEST_R2_BACKUP_BUCKET con **dos buckets privados de pruebas distintos**. Desde la raíz ejecuta `mvn -f backend/pom.xml -Dtest=R2AcceptanceTest test`. La prueba usa una clave aleatoria, verifica descarga parcial, anonimato, firma de cinco minutos y restauración, y retira sus objetos.

## Arrancar desde IntelliJ IDEA

En Windows, añade `--spring.profiles.active=local` a **Program arguments** de la configuración de ejecución de IntelliJ. Spring leerá las propiedades privadas de `%LOCALAPPDATA%\Vala\config\application-local.properties`. Al rotar las claves de R2, actualiza `vala.r2.access-key` y `vala.r2.secret-key` en ese archivo y reinicia el backend. Para ejecutar con la configuración por entorno, usa el perfil predeterminado y define DATABASE_PASSWORD, DATABASE_USER y DATABASE_URL según tu instalación.

Abre el proyecto Maven de la carpeta `backend` y pulsa **Run** junto al método `main` de `Diario.java`. Spring Boot usa los valores de `application.properties` y Flyway aplica las migraciones a `entre_dias` en PostgreSQL en `localhost:5432`. Puedes comprobar el backend en [salud de la API](http://127.0.0.1:8087/api/v1/health).

Desde `frontend`, ejecuta `npm run dev`. Vite abre la aplicación en [el puerto 5173](http://127.0.0.1:5173/) y reenvía las peticiones `/api` a Spring Boot en el puerto 8087. También puedes abrir el navegador con **Iniciar Vala.cmd** una vez arrancados ambos procesos. `npm run build` genera el frontend compilado en `frontend/dist`.

## Entorno anterior administrado por scripts

Las instrucciones siguientes para el lanzador PowerShell, y sus copias corresponden al clúster independiente del puerto 55439. Para respaldar la base que usa IntelliJ, selecciona `entre_dias` en el servidor del puerto 5432 en pgAdmin y usa **Backup**.

El lanzador usa PostgreSQL 17 y Java 25 LTS o posterior. Para compilar desde un clon instala también Node 24 y Maven 3.9. Para recompilar desde PowerShell ejecuta `./scripts/iniciar.ps1 -Recompilar` con la API detenida. El frontend empaquetado y la API comparten origen. Para trabajar con Vite, arranca la API y ejecuta `npm run dev` desde frontend.

La aplicación guarda la base, la configuración de acceso y los registros en `%LOCALAPPDATA%\EntreDias`. El repositorio se puede sincronizar o volver a clonar por separado. Conserva la carpeta de datos al actualizar. Los registros técnicos se llaman api.log, api-error.log y postgres.log. El acceso web y PostgreSQL escuchan en la interfaz de loopback.

Selecciona «Crear cuenta» y completa nombre, correo y contraseña. Cada cuenta accede a su propio contenido. Quien administre la base y las copias tiene capacidad técnica de lectura.

## Copias y recuperación

Flyway V5 incorpora las sesiones compartidas a la base. Al actualizar desde V3, las sesiones en memoria requieren un nuevo inicio de sesión. En una restauración operativa, invalida las sesiones restauradas antes de abrir el tráfico para que una cookie anterior a la copia no recupere acceso. Una copia de prueba debe quedar aislada.

Con la base local en ejecución, guarda una copia diaria en un destino privado y una adicional antes de actualizar. Elige un archivo nuevo. Ejemplo en un volumen de respaldo ya creado:

```powershell
./scripts/copia.ps1 -Archivo D:\Copias\diario-2026-12-02.dump
./scripts/copia.ps1 -Archivo D:\Copias\diario-2026-12-02.dump -RestaurarEn copia_revision
```

La restauración crea una base separada y falla si el nombre está ocupado. Verifica los recuentos de account, board, item y media y abre una copia en una instancia aislada antes de sustituir un entorno. En el perfil local pg_dump incluye fotos y audio. El script conserva el esquema de las tablas de sesión y excluye sus filas. En pgAdmin aplica la misma exclusión para los datos de spring_session y spring_session_attributes. Respalda también local.json en un lugar cifrado. El dueño del dispositivo controla la frecuencia, el destino y el acceso. Una copia diaria permite recuperar hasta el último día respaldado. La duración real depende del volumen de datos.

## Contenedores y alojamiento

Para Docker Compose define DATABASE_PASSWORD con un valor aleatorio privado y ejecuta `docker compose up --build -d`. El volumen diary conserva PostgreSQL. El contenedor web publica el frontend en el puerto 8087 local. En la pantalla de acceso selecciona «Crear cuenta».

Para un despliegue remoto, usa la imagen del Dockerfile detrás de HTTPS. Define DATABASE_URL (JDBC PostgreSQL con TLS), DATABASE_USER, DATABASE_PASSWORD, HTTPS_ONLY=true y PORT. Mantén frontend y API bajo el mismo origen, incluyendo cualquier proxy en Vercel. Con Neon emplea el endpoint de conexión apropiado para las migraciones. Antes de publicar en Azure configura un máximo de réplicas y alertas de presupuesto. Para volver a la versión anterior conserva la imagen anterior y prueba la compatibilidad con las migraciones en una copia.

Para activar R2, define `R2_BUCKET` y `R2_ENDPOINT` en el servicio de backend. El adaptador usa la región `auto`. Configura `AWS_ACCESS_KEY_ID` y `AWS_SECRET_ACCESS_KEY` en el almacén de secretos del alojamiento con permisos de lectura y escritura de objetos limitados al bucket del diario. La API comprueba la propiedad y redirige a una URL de lectura firmada por cinco minutos. Para respaldar este perfil copia también los objetos del bucket a un destino independiente conservando sus claves y verifica referencias en una restauración aislada. El proceso de limpieza corre cuando la API está activa. Protege los backups con retención y acceso independientes.

## Verificación

### Compresión de audio

La imagen Docker instala FFmpeg con `libopus`. En Windows instala FFmpeg y FFprobe con `winget install --id Gyan.FFmpeg --exact` y abre una terminal nueva. También puedes indicar sus rutas completas mediante `AUDIO_FFMPEG` y `AUDIO_FFPROBE`.

| Variable | Predeterminado | Uso |
|---|---:|---|
| `AUDIO_BITRATE_KBPS` | 96 | Tasa objetivo en VBR para Opus a 48 kHz |
| `AUDIO_TIMEOUT_SECONDS` | 60 | Tiempo total de inspección y conversión por archivo |
| `AUDIO_MAX_CONCURRENT` | 2 | Trabajos de audio simultáneos por instancia |
| `AUDIO_MAX_DURATION_SECONDS` | 1200 | Duración máxima por pista |

El límite de subida es 25 MiB por archivo. El navegador solicita AAC en MP4 si detecta compatibilidad con AAC y carece de soporte para Opus en Ogg. El servidor conserva un original compatible cuando ocupa menos espacio. Se registra el tamaño original, el almacenado y su diferencia porcentual. La cuota se calcula sobre el archivo definitivo. Los audios anteriores se siguen sirviendo con su formato original.

Activa `AUDIO_FFMPEG_TESTS=true` y ejecuta `mvn -f backend/pom.xml -Dtest=FfmpegAudioCompressionTest test` para probar FFmpeg y FFprobe reales. Las pruebas de PostgreSQL verifican el objeto definitivo y los metadatos. La prueba de navegador `reproductor.spec.ts` verifica decodificación y búsqueda en un audio convertido.

Para las pruebas Java de concurrencia, migración y limpieza define JOURNAL_DB_TESTS=true y las variables DATABASE_URL, DATABASE_USER y DATABASE_PASSWORD de una instancia de prueba. Ejecuta `mvn -f backend/pom.xml clean package`. La suite genera esquemas temporales propios. La prueba de privacidad en Playwright prepara sus dos cuentas de forma independiente.

La CI compila React y Java, arranca PostgreSQL de prueba y ejecuta Playwright. Para repetir en local usa un puerto y datos exclusivos de pruebas. `TEST_URL` apunta a esa instancia. Desde frontend ejecuta `npm test`. En Windows puedes fijar `PLAYWRIGHT_CHANNEL=msedge`. Las pruebas crean datos ficticios.

