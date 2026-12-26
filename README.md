# Horario Fácil · Duoc UC

Aplicación Android para importar una oferta académica desde Excel, seleccionar asignaturas y generar alternativas de horario sin choques.

## Estado actual
- Importación de archivos .xlsx/.xls mediante el selector de documentos de Android.
- Detección de encabezados comunes en español: código, asignatura, sección, día, hora de inicio y término, sala y docente.
- Selección de asignaturas.
- Generación de hasta 100 combinaciones de secciones sin cruces horarios.
- Ordenamiento de alternativas priorizando menos días de clases y menor amplitud horaria.
- Vista semanal por día para revisar las clases del horario elegido.
- Compartir el horario elegido como texto mediante las opciones de Android.
- El procesamiento del archivo se realiza localmente en el dispositivo.

## Formato de Excel esperado
El lector busca una fila de encabezados con, al menos:
- Código o nombre de asignatura.
- Día.
- Hora de inicio.
- Hora de término.

La sección, semestre, sala y docente son opcionales. Los días pueden aparecer como Lunes–Sábado y las horas en formato HH:mm.

**Importante:** los archivos de oferta académica pueden cambiar de estructura entre sedes, carreras y periodos. Si el Excel no se reconoce, habrá que adaptar el lector a su formato real. No se debe asumir que todos los Excel de Duoc tienen las mismas columnas.

## Compilar
Abrir el proyecto en Android Studio y ejecutar la configuración app. También se puede compilar con el comando `gradle assembleDebug`.

El flujo de GitHub Actions compila el APK de depuración y lo publica como artefacto cuando la compilación termina correctamente.

## Limitaciones pendientes
- Validar el lector con un Excel real de oferta académica.
- Incorporar una vista semanal tipo calendario con bloques visuales en una grilla horaria.
- Añadir exportación del horario a PDF o imagen.
- Probar instalación y funcionamiento en dispositivos Android reales.
