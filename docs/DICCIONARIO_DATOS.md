# Diccionario de datos — Sistema_EN

Fuente: `Sistema_en/src/dao/InicializadorBD.java` (DDL y migraciones). Se documentan las
**12 tablas de dominio**. No se incluye `_sonda_escritura` porque es una tabla efímera que el
arranque crea, usa y elimina para comprobar permisos de escritura.

## Convenciones

- SQLite usa afinidad de tipos: los tipos declarados son `INTEGER`, `TEXT` y `REAL`.
- No hay columnas `NOT NULL`, `CHECK` ni `VARCHAR(n)`. Toda columna que no sea PK acepta
  `NULL` en la base, aunque la interfaz exija el dato.
- Las claves foráneas están **declaradas pero no aplicadas**: el sistema nunca ejecuta
  `PRAGMA foreign_keys = ON`. Por eso `ON DELETE CASCADE` tampoco se ejecuta.
- Las fechas se guardan como texto ISO `yyyy-MM-dd`; las horas como `HH:mm` o `HH:mm:ss`.
- Los importes se declaran `REAL` y se manejan como `float` en Java.
- `Evidencia.id_evidencia` es la única PK sin `AUTOINCREMENT`.

---

## Diccionario de datos

| Tabla | Campo | Tipo de dato | Restricción | Descripción |
|---|---|---|---|---|
| Configuraciones | id_configuracion | INTEGER | PK, AUTOINCREMENT | Identificador interno de la preferencia. Se usa para deduplicar filas repetidas por `clave`. |
| Configuraciones | clave | TEXT | Ninguna en DDL | Nombre lógico de la preferencia, por ejemplo `tema`, `porcentaje_iva` o `frecuencia`. No es `UNIQUE`, pero el inicializador elimina duplicados manualmente. |
| Configuraciones | valor | TEXT | Ninguna | Valor de la preferencia siempre como texto, aunque represente booleano, número, fecha, hora o ruta. Ejemplos: `true`, `16`, `09:00`, rutas de carpetas. |
| Usuarios | id_usuarios | INTEGER | PK, AUTOINCREMENT | Identificador del usuario. El diálogo de cambio de credenciales actúa siempre sobre `id = 1`. |
| Usuarios | usuario | TEXT | UNIQUE | Nombre de login, comparado con igualdad exacta y sensible a mayúsculas. |
| Usuarios | contraseña | TEXT | Ninguna | Hash BCrypt de la contraseña; nunca se almacena en texto plano. |
| Tipos_herramienta | id_tipo_herramienta | INTEGER | PK, AUTOINCREMENT | Identificador del tipo de herramienta. Es referenciado por `Herramienta.t_herramienta`. |
| Tipos_herramienta | nombre | TEXT | Ninguna en DDL | Etiqueta del tipo. La interfaz impide repetirlo ignorando mayúsculas y minúsculas. |
| Herramienta | id_herramienta | INTEGER | PK, AUTOINCREMENT | Identificador de la herramienta en el inventario. |
| Herramienta | t_herramienta | INTEGER | FK a `Tipos_herramienta(id_tipo_herramienta)`, declarada y no aplicada | Id numérico del tipo seleccionado en el combo. |
| Herramienta | n_serie | TEXT | Ninguna | Número de serie capturado como texto libre, obligatorio en la interfaz. |
| Herramienta | foto | TEXT | Ninguna | Ruta local de la imagen de la herramienta. No se sube a Google Drive. |
| Cliente | id_cliente | INTEGER | PK, AUTOINCREMENT | Identificador del cliente. Referenciado por `Trabajo.id_cliente`. |
| Cliente | nombre_c | TEXT | Ninguna | Nombre del cliente. Con `telefono` y `fecha_registro` se usa para reutilizar un cliente existente. |
| Cliente | telefono | TEXT | Ninguna | Teléfono capturado como texto libre, sin validación de formato ni longitud. |
| Cliente | u_modificacion | TEXT | Ninguna | Fecha y hora de la última edición en formato `yyyy-MM-dd HH:mm:ss`. Queda `NULL` cuando el cliente se da de alta. |
| Cliente | fecha_registro | TEXT | Ninguna | Fecha de alta en ISO `yyyy-MM-dd`. Se usa en informes y para deduplicar clientes. |
| Trabajo | id_trabajo | INTEGER | PK, AUTOINCREMENT | Identificador del trabajo. Forma parte del nombre de la carpeta en Google Drive. |
| Trabajo | direccion | TEXT | Ninguna | Dirección del trabajo; obligatoria al registrar y editable después desde la ficha. |
| Trabajo | descripcion | TEXT | Ninguna | Descripción libre del trabajo; obligatoria y editable desde la ficha. |
| Trabajo | fecha_cr | TEXT | Ninguna | Fecha de creación generada automáticamente en ISO `yyyy-MM-dd`. |
| Trabajo | hora_cr | TEXT | Ninguna | Hora de creación generada automáticamente, normalmente en `HH:mm:ss`. |
| Trabajo | estado | TEXT | Ninguna | Estado comercial controlado por la interfaz: `Pendiente`, `En progreso` o `Completado`. No se confunde con `carpeta`. |
| Trabajo | id_cliente | INTEGER | FK a `Cliente(id_cliente)`, declarada y no aplicada | Cliente asignado al registrar el trabajo. No se modifica al editar el trabajo. |
| Trabajo | fecha_inicio | TEXT | Ninguna | Fecha de inicio capturada en Información estática. Puede quedar como cadena vacía y se usa para crear el evento en Google Calendar. |
| Trabajo | fecha_fin | TEXT | Ninguna | Fecha de término capturada en Información estática. Puede quedar como cadena vacía y se usa en informes y filtros. |
| Trabajo | carpeta | TEXT | Ninguna | Estado de sincronización de la carpeta en Drive: `Pendiente` o `Creada`. No almacena una ruta. |
| Trabajo | id_carpeta | TEXT | Ninguna | Id opaco devuelto por Google Drive para la carpeta del trabajo. Es `NULL` hasta que la carpeta se crea. |
| Trabajo | id_evento | TEXT | Ninguna | Id del evento de Google Calendar. `NULL` significa que el trabajo aún no tiene evento. Columna agregada por migración. |
| Trabajador | id_trabajador | INTEGER | PK, AUTOINCREMENT | Identificador del empleado. Referenciado por `Bitacora.id_trabajador`. |
| Trabajador | nombre | TEXT | Ninguna | Nombre del empleado, obligatorio en la interfaz. |
| Trabajador | sexo | TEXT | Ninguna | Valor controlado por combo: `Masculino` o `Femenino`. |
| Trabajador | foto | TEXT | Ninguna | Ruta local de la foto del empleado. El alta exige una imagen distinta de la imagen por defecto. |
| Trabajador | puesto | TEXT | Ninguna | Valor controlado por combo: `Ayudante`, `Oficial`, `Medio oficial` o `Cabo`. |
| Trabajador | f_nac | TEXT | Ninguna | Fecha de nacimiento en ISO `yyyy-MM-dd`. La interfaz exige edad mínima de 18 años. |
| Trabajador | curp | TEXT | Ninguna | CURP capturada como texto libre y obligatoria en la interfaz. |
| Trabajador | rfc | TEXT | Ninguna | RFC capturado como texto libre y obligatorio en la interfaz. |
| Cotizacion | id_cotizacion | INTEGER | PK, AUTOINCREMENT | Folio de la cotización. Se muestra como número de cotización. |
| Cotizacion | subtotal | REAL | Ninguna | Suma de conceptos y materiales antes de impuestos. |
| Cotizacion | iva | REAL | Ninguna | Importe del IVA, calculado con el porcentaje configurado. No guarda la tasa usada. |
| Cotizacion | total | REAL | Ninguna | Suma de `subtotal` e `iva`. Es el total que toman los pagos cuando la cotización está aprobada. |
| Cotizacion | estado | TEXT | Ninguna | Estado controlado por combo: `Borrador`, `Pendiente`, `Enviada`, `Aprobada`, `Rechazada` o `Cancelada`. |
| Cotizacion | id_trabajo | INTEGER | FK a `Trabajo(id_trabajo)`, declarada y no aplicada | Trabajo al que pertenece. Es `NULL` o `0` en cotizaciones independientes de tipo `Prueba`. |
| Cotizacion | tipo | TEXT | Ninguna | Tipo de cotización: `Normal` (ligada a trabajo) o `Prueba` (independiente). |
| Cotizacion | fecha_creacion | TEXT | Ninguna | Fecha de creación en ISO `yyyy-MM-dd`. Se conserva al editar la cotización. |
| Cotizacion | archivada | INTEGER | DEFAULT 0 | Bandera `0`/`1` que marca como archivada una cotización de prueba sin trabajo. No cambia el `estado`. Columna agregada por migración. |
| Cotizacion | fecha_archivado | TEXT | Ninguna | Fecha en que se archivó, en ISO `yyyy-MM-dd`. Vuelve a `NULL` al desarchivar o convertir. Columna agregada por migración. |
| Cotizacion | nombre_cliente | TEXT | Ninguna | Nombre del cliente o prospecto mostrado en PDF y Google Sheets. Columna agregada por migración. |
| Cotizacion | telefono_cliente | TEXT | Ninguna | Teléfono del cliente o prospecto. En cotizaciones normales se guarda como cadena vacía. Columna agregada por migración. |
| Detalles_cotizacion | id_detalle | INTEGER | PK, AUTOINCREMENT | Identificador del renglón de la cotización. |
| Detalles_cotizacion | id_cotizacion | INTEGER | FK a `Cotizacion(id_cotizacion) ON DELETE CASCADE`, declarada y no aplicada | Cotización propietaria del renglón. El `ON DELETE CASCADE` no se ejecuta porque las FK no están activas. |
| Detalles_cotizacion | concepto | TEXT | Ninguna | Descripción de un cargo manual. Se guarda como cadena vacía en renglones de material. |
| Detalles_cotizacion | n_material | TEXT | Ninguna | Nombre del material. Se guarda como cadena vacía en renglones de concepto. |
| Detalles_cotizacion | cantidad | REAL | Ninguna | Cantidad del material. Es `0` en renglones de concepto. |
| Detalles_cotizacion | precio_uni | REAL | Ninguna | Precio unitario del material. Es `0` en renglones de concepto. |
| Detalles_cotizacion | precio | REAL | Ninguna | Importe total del renglón: precio directo del concepto o `cantidad × precio_uni`. Se suma para obtener el subtotal. |
| Pago | id_pago | INTEGER | PK, AUTOINCREMENT | Identificador del pago. |
| Pago | id_trabajo | INTEGER | FK a `Trabajo(id_trabajo)`, declarada y no aplicada | Trabajo al que se abona. El diálogo de pagos solo se abre desde una ficha de trabajo. |
| Pago | monto | REAL | Ninguna | Importe del abono manejado como `float`. Si el texto capturado no es numérico, la interfaz avisa pero puede guardar `0`. |
| Pago | concepto | TEXT | Ninguna | Descripción del pago. La interfaz exige texto y rechaza que contenga solo dígitos. |
| Pago | fecha_pago | TEXT | Ninguna | Fecha del abono en ISO `yyyy-MM-dd`. La interfaz impide fechas futuras. |
| Bitacora | id_bitacora | INTEGER | PK, AUTOINCREMENT | Identificador del registro de bitácora o visita. |
| Bitacora | fecha | TEXT | Ninguna | Fecha de la bitácora generada automáticamente en ISO `yyyy-MM-dd`. |
| Bitacora | hora_llegada | TEXT | Ninguna | Hora de entrada capturada con el selector de tiempo. Es obligatoria en la interfaz. |
| Bitacora | hora_salida | TEXT | Ninguna | Hora de salida capturada con el selector de tiempo. Es obligatoria en la interfaz. |
| Bitacora | notas | TEXT | Ninguna | Observaciones libres de la bitácora. Es opcional y puede quedar vacía. |
| Bitacora | id_trabajador | INTEGER | FK a `Trabajador(id_trabajador)`, declarada y no aplicada | Empleado que realizó el trabajo. Se toma del combo de trabajadores. |
| Bitacora | id_trabajo | INTEGER | FK a `Trabajo(id_trabajo)`, declarada y no aplicada | Trabajo al que pertenece la bitácora. Todas las consultas filtran por este campo. |
| Evidencia | id_evidencia | INTEGER | PK, sin AUTOINCREMENT | Identificador de la evidencia. SQLite asigna el `rowid`; puede reutilizarse después de borrar. |
| Evidencia | id_bitacora | INTEGER | FK a `Bitacora(id_bitacora)`, declarada y no aplicada | Bitácora a la que pertenece la imagen. |
| Evidencia | id_google_drive | TEXT | Ninguna | Id opaco del archivo en Google Drive. Permite volver a descargar la imagen si falta en local. |
| Evidencia | nombre_archivo | TEXT | Ninguna | Nombre de la imagen tal como se muestra en la lista de evidencias. |
| Evidencia | ruta_local | TEXT | Ninguna | Ruta local de la imagen o de su caché descargada. Borrar la fila no elimina el archivo de Drive. |

---

## Claves iniciales de `Configuraciones`

El inicializador inserta estas claves si no existen. `carpeta_ce` y `base_c` se calculan en
tiempo de ejecución según la ubicación de la base de datos y los documentos del usuario.

| Clave | Valor por defecto |
|---|---|
| `tema` | `Claro` |
| `sonido_error` | `false` |
| `frecuencia` | `diaria` |
| `preguntar` | `true` |
| `manual` | `false` |
| `cotizaciones` | `true` |
| `ultima_copia` | cadena vacía |
| `automaticamente_ce` | `true` |
| `automaticamente_ce_excel` | `true` |
| `automaticamente_eventos` | `false` |
| `hora_defecto_calendar` | `09:00` |
| `recordatorio_informe` | `false` |
| `porcentaje_iva` | `16` |
| `intentos_error_sonido` | `5` |
| `carpeta_ce` | ruta de carpetas de cotizaciones |
| `base_c` | directorio que contiene el archivo de base de datos |
