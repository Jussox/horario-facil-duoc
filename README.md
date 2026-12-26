# Horario Fácil · Duoc UC

Aplicación Android para cargar manualmente un Excel de oferta académica, filtrar la oferta, elegir asignaturas y generar alternativas de horario sin cruces.

## Funciones implementadas
- Importar archivos .xlsx/.xls desde el selector de archivos de Android.
- Leer las columnas de oferta académica Duoc: Año, Período, Sede, Escuela, Carrera, Plan, Tipo Plan de Estudios, Jornada, Nivel, Tipo Asignatura, Sigla, Asignatura, Sección, Horario, Sala, Docente y Día.
- Reconocer clases presenciales y asignaturas en línea/asincrónicas.
- Mantener valores de celdas combinadas al leer filas de Excel.
- Filtrar por carrera, sede, nivel/semestre, plan de estudios, jornada, año y período.
- Seleccionar asignaturas.
- Generar hasta 100 alternativas sin cruces horarios.
- Ordenar alternativas priorizando menos días presenciales y menor amplitud horaria.
- Elegir una alternativa y cambiar manualmente secciones, validando los cruces.
- Revisar las clases por día y compartir el horario como texto desde Android.
- Procesar el archivo localmente en el dispositivo. Al quitar el Excel se descartan los datos cargados; no se crea un historial.

## Excel de referencia
Se utilizó como referencia de desarrollo el archivo histórico ANTONI-VARAS-OA-1Semestre2021.xlsx. Contiene las columnas de oferta académica indicadas arriba, con registros de distintas carreras de la sede Antonio Varas del primer período de 2021.

Ese archivo sirve para comprobar la estructura del lector, pero no representa la oferta actual ni la sede Puente Alto. Antes de usar la app para tomar decisiones de inscripción, hay que probarla con el Excel vigente que entregue Duoc para la sede, carrera y período correspondientes.

## Compilar
Abrir el proyecto en Android Studio y ejecutar la configuración app, o compilar con gradle assembleDebug.

GitHub Actions compila el APK de depuración y lo publica como artefacto cuando el flujo termina correctamente.

## Pendientes de validación
- Probar la app instalada con el Excel histórico de referencia y revisar que los conteos coincidan con las filas importadas.
- Probar con un Excel vigente de Duoc y verificar las variantes de horario que entregue.
- Probar instalación y funcionamiento en dispositivos Android reales.
- Incorporar una grilla semanal visual y exportación a PDF/imagen.
