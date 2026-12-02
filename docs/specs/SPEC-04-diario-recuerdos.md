# SPEC-04 — Diario y recuerdos

Escribir recuerdos del día combinando texto e imágenes en el orden que elija la usuaria.

Depende de SPEC-02 y 03.

## Requisitos del MVP

- **RF-04-01** Crear varios escritos para un día y elegir una fecha del mes abierto, incluso para meses pasados o futuros.
- **RF-04-02** Escribir, pegar texto e insertar imágenes entre párrafos con BlockNote. Guardar la estructura en JSONB y abrirla de nuevo para editarla.
- **RF-04-03** Crear recuerdos independientes con título, fecha, notas y foto. Mantener una galería mensual de fotos elegidas manualmente desde el diario o subidas directamente.
- **RF-04-04** Autoguardar ediciones con control de versión. Al perder conexión conservar el borrador en el dispositivo y reintentar al reconectar. En conflicto permitir conservar una copia.
- **RF-04-05** Enviar un escrito, recuerdo o foto a la papelera y restaurarlo durante siete días.

## Criterios de aceptación

- Al abrir de nuevo una entrada se conserva el orden texto, foto y texto.
- Elegir una de tres fotos de una entrada muestra solo la elegida en Fotografías del mes.
- Después de recuperar una entrada, sus bloques y fotos siguen disponibles.

