# Revisión técnica de las reservas

La revisión parte del [commit original 0ee4641](https://github.com/James20i789/MyBestEffort-2025.I-SIS/commit/0ee4641a99c58cdf9cfdc4357003b31b1a7a05d1). La práctica de NetBeans define un modelo mutable, un lector con `Scanner` y un menú con cuatro operaciones de reservas. El punto de entrada de la entrega es `reservas.Aplicacion`, empaquetado por [build-reservas.xml](../build-reservas.xml).

## Hallazgos y cambios

| Área | Hallazgo en la práctica original | Comportamiento de la entrega |
| --- | --- | --- |
| Arranque | `main.class` apunta a una clase ausente. Ejecutar `ant -f build.xml run` en una copia limpia termina con `ClassNotFoundException`. | El JAR declara `reservas.Aplicacion` y se ejecuta con Java 21 sin características preliminares. [Configuración original](../nbproject/project.properties) |
| Entrada de consola | El menú y las operaciones abren varios lectores de `System.in`. Una opción no numérica o el fin de entrada puede terminar la sesión con una excepción. | Un solo canal de entrada atiende toda la sesión. El menú acepta únicamente las opciones mostradas, informa de valores inválidos y cierra al terminar la entrada. [Menú original](../src/VistaControl/Menu_General.java) · [Lector original](../src/UTIL/Lectura.java) |
| Acceso | El usuario y la contraseña están en el código y el estado de acceso es estático. | Cada sesión pide hasta tres intentos y usa credenciales configuradas mediante el entorno. La terminal oculta la contraseña cuando Java dispone de consola interactiva. [Aplicación](../src/reservas/Aplicacion.java) |
| Capacidad e identidad | El arreglo admite 100 reservas. Editar o borrar actúa sobre la primera coincidencia del código del estudiante. | La lista crece según el volumen de datos. El estudiante puede repetir su código en distintas reservas. Las ediciones y los borrados se dirigen a un ID estable. [Operaciones originales](../src/VistaControl/Operaciones.java) |
| Validación | El modelo admite campos vacíos, fechas inexistentes, turnos libres y duplicados de horario. | Se exigen nombre, código y cancha. La fecha debe existir y el turno debe ser Mañana o Noche. Se permite una reserva por cancha, fecha y turno. La comparación de canchas unifica mayúsculas, espacios y equivalentes Unicode precompuestos. [Modelo de la entrega](../src/reservas/Reserva.java) |
| Persistencia | Crear solo modifica la memoria. Actualizar o borrar intenta generar `venta.txt`, pero luego se anuncia el éxito incluso si la escritura falla. El inicio nunca lee ese archivo. | Cada alta, cambio o baja se confirma después de escribir el archivo de datos. La aplicación recupera los registros al iniciar y aborta si el archivo contiene datos inválidos. [Almacén de la entrega](../src/reservas/AlmacenReservas.java) |
| Publicación | El repositorio incluye clases compiladas y la lista de exclusiones está en un archivo cuyo nombre Git no reconoce. | La compilación usa las fuentes de la entrega y genera el JAR en `dist/`. El nuevo `.gitignore` excluye las salidas y los datos locales predeterminados. [Exclusiones](../.gitignore) |

## Datos y migración

- La primera línea de `reservas.tsv` contiene los encabezados `id`, `nombre`, `codigo`, `cancha`, `turno` y `fecha`, separados por tabulaciones. Se usa UTF-8. El código se conserva como texto para mantener ceros iniciales.
- Las altas de varias reservas y las importaciones se confirman como un lote. Si un registro es inválido, se repite un identificador o hay un cruce de horario, la operación completa se rechaza.
- Durante cada sesión se mantiene un bloqueo de archivo junto al TSV. El archivo `.lock` puede quedar en el directorio después de cerrar la aplicación. El directorio indicado debe existir, ser escribible y admitir reemplazo atómico.
- La aplicación escribe primero en un temporal del mismo directorio y luego reemplaza el destino. Este mecanismo protege frente a errores de escritura y evita exponer un TSV a medio copiar. La recuperación tras pérdida física del disco o energía depende del sistema de archivos y de las copias disponibles.
- El comando `--importar venta.txt` lee el formato original en UTF-8, asigna IDs nuevos y añade los registros al TSV. Las líneas ambiguas o inválidas muestran su número. Si la práctica anterior dejó reservas únicamente en memoria, esas reservas no están disponibles en `venta.txt`. [Importador](../src/reservas/ImportadorReservas.java)
- El acceso de consola es local y usa el entorno del proceso. Las credenciales que formaban parte de la práctica quedaron publicadas con el código histórico. La entrega exige credenciales independientes. El TSV contiene nombres y códigos de estudiantes, por lo que su acceso se administra con permisos del sistema de archivos.

## Verificación

`ant -f build-reservas.xml test` compila desde cero y ejecuta ocho escenarios. Las pruebas lanzan el JAR distribuible y cubren acceso, CRUD tras reiniciar, validación y lotes interrumpidos, importación, datos corruptos, bloqueo entre procesos, fallos de escritura y más de cien reservas. [Pruebas](../test/reservas/PruebasReservas.java)

Cada cambio en `main` pasa por la compilación y las pruebas de GitHub Actions. Una etiqueta de versión con prefijo `v` activa además la publicación del JAR producido por esa ejecución y su suma SHA-256. [Flujo de GitHub Actions](../.github/workflows/reservas.yml)
