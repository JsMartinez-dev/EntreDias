# SPEC-03 — Gestión multimedia

Guardar fotografías y audio privados, reutilizarlos en el diario y conservarlos mientras estén referenciados.

Depende de SPEC-01 y 02.

## Requisitos del MVP

- **RF-03-01** Subir JPEG, PNG o WebP de hasta 10 MiB desde una entrada, portada, recuerdo o fotografía. La API comprueba la firma y asigna un identificador estable.
- **RF-03-02** Subir MP3, Ogg o WAV hasta 25 MiB para la playlist. La cuota conjunta por cuenta es de 512 MiB.
- **RF-03-03** Servir archivos al propietario con soporte de peticiones parciales. En el perfil local los bytes y referencias entran en la misma copia PostgreSQL. R2 es un adaptador opcional.
- **RF-03-04** Retener los medios de contenido en papelera. Limpiar archivos sin referencias después del período de gracia de ocho días.

## Criterios de aceptación

- Una cuenta distinta y una sesión anónima no pueden leer el archivo.
- Una carga rechazada conserva el texto del editor. Una imagen ya insertada puede destacarse en el mes sin volver a subirla.
- Una petición de rango válida obtiene el segmento de audio solicitado.

