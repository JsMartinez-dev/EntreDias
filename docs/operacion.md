# Ejecutar y conservar el diario

## Abrir en Windows

Abre **Iniciar Entre dias.cmd** desde el proyecto. La primera vez el navegador muestra el registro por invitación. Elige correo y contraseña de al menos diez caracteres y guarda la llave de recuperación. En los siguientes accesos el lanzador abre el inicio de sesión. El acceso normal está en http://127.0.0.1:8087.

El lanzador usa PostgreSQL 17 y Java 21 o posterior. Para compilar desde un clon instala también Node 24 y Maven 3.9. Para recompilar desde PowerShell ejecuta `./scripts/iniciar.ps1 -Recompilar` con la API detenida. El frontend empaquetado y la API comparten origen. Para trabajar con Vite, arranca la API y ejecuta `npm run dev` desde frontend.

La aplicación guarda la base, la configuración de acceso y los registros en `%LOCALAPPDATA%\EntreDias`. El repositorio se puede sincronizar o volver a clonar por separado. Conserva la carpeta de datos al actualizar. Los registros técnicos se llaman api.log, api-error.log y postgres.log. El acceso web y PostgreSQL escuchan en la interfaz de loopback.

Para invitar a otra cuenta ejecuta `./scripts/invitar.ps1` desde tu equipo. Entrega el código por un canal privado. Cada invitación se consume una sola vez. Cada cuenta accede a su propio contenido. Quien administre la base y las copias tiene capacidad técnica de lectura.

## Copias y recuperación

Con la base local en ejecución, guarda una copia diaria en un destino privado y una adicional antes de actualizar. Elige un archivo nuevo. Ejemplo en un volumen de respaldo ya creado:

```powershell
./scripts/copia.ps1 -Archivo D:\Copias\diario-2026-12-02.dump
./scripts/copia.ps1 -Archivo D:\Copias\diario-2026-12-02.dump -RestaurarEn copia_revision
```

La restauración crea una base separada y falla si el nombre está ocupado. Verifica los recuentos de account, board, item y media y abre una copia en una instancia aislada antes de sustituir un entorno. En el perfil local pg_dump incluye fotos y audio. Respalda también local.json en un lugar cifrado. El dueño del dispositivo controla la frecuencia, el destino y el acceso. Una copia diaria permite recuperar hasta el último día respaldado. La duración real depende del volumen de datos.

## Contenedores y alojamiento

Para Docker Compose define DATABASE_PASSWORD e INVITE_CODE con valores aleatorios privados y ejecuta `docker compose up --build -d`. El volumen diary conserva PostgreSQL. El contenedor web publica el frontend en el puerto 8087 local. En la pantalla de acceso selecciona «Tengo una invitación».

Para un despliegue remoto, usa la imagen del Dockerfile detrás de HTTPS. Define DATABASE_URL (JDBC PostgreSQL con TLS), DATABASE_USER, DATABASE_PASSWORD, INVITE_CODE, HTTPS_ONLY=true y PORT. Mantén frontend y API bajo el mismo origen, incluyendo cualquier proxy en Vercel. Con Neon emplea el endpoint de conexión apropiado para las migraciones. Antes de publicar en Azure configura un máximo de réplicas y alertas de presupuesto. Para volver a la versión anterior conserva la imagen anterior y prueba la compatibilidad con las migraciones en una copia.

Si defines R2_BUCKET y R2_ENDPOINT, el SDK utiliza AWS_ACCESS_KEY_ID y AWS_SECRET_ACCESS_KEY del entorno para subir y leer los objetos privados. La API comprueba la propiedad y redirige a una URL de lectura firmada por cinco minutos. Para respaldar este perfil copia también los objetos del bucket a un destino independiente conservando sus claves y verifica referencias en una restauración aislada. El proceso de limpieza corre cuando la API está activa. Protege los backups con retención y acceso independientes.

## Verificación

La CI compila React y Java, arranca PostgreSQL de prueba y ejecuta Playwright. Para repetir en local usa un puerto, datos e invitación exclusivos de pruebas. `TEST_URL` apunta a esa instancia y `TEST_INVITE` contiene su invitación. Desde frontend ejecuta `npm test`. En Windows puedes fijar `PLAYWRIGHT_CHANNEL=msedge`. Las pruebas crean datos ficticios.

