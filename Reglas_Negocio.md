# Reglas de negocio — Sistema_EN

Este documento describe el comportamiento vigente del sistema. Las reglas reflejan lo que
realmente hace la aplicación, incluidas sus limitaciones, no solo la intención original.

---

## 1. Acceso y usuarios

### Registro inicial obligatorio

Si la base de datos no tiene usuarios, el arranque obliga a registrar uno antes de permitir
el acceso al menú principal.

### Autenticación con contraseña cifrada

Las contraseñas se guardan con BCrypt y se validan al iniciar sesión. El nombre de usuario
es único en la base de datos.

### Sin roles ni permisos

El sistema no define roles: cualquier usuario autenticado accede a las mismas funciones.
No existe una distinción entre administrador y operador en el código.

### Contraseña mínima y confirmación

El registro inicial y el cambio de contraseña exigen al menos 4 caracteres y confirmar la
contraseña escrita.

### Intentos fallidos de inicio de sesión

Después de 5 intentos erróneos deja de sonar la alarma de error, pero la cuenta no se
bloquea. La configuración `intentos_error_sonido` existe, aunque el login sigue usando el
valor fijo de 5.

### Alcance del cambio de contraseña

El diálogo de cambio de contraseña y de usuario actúa siempre sobre el registro `id = 1`,
sin importar qué usuario inició sesión.

### Base de datos editable al arrancar

Antes de continuar, el arranque verifica que la base exista, tenga permisos de escritura,
el esquema correcto y las configuraciones iniciales.

---

## 2. Clientes y trabajos

### Datos obligatorios del trabajo

Para registrar un trabajo se exigen nombre del cliente, teléfono, dirección y descripción.
La fecha y hora de registro se generan automáticamente y el estado no se captura manualmente.

### Cliente nuevo o existente

Si no se selecciona un cliente registrado, el sistema crea uno con el nombre y teléfono
capturados. El buscador de clientes existe, pero el alta vuelve a resolver el cliente por
nombre, teléfono y fecha, por lo que la selección manual no garantiza reutilizar su id.

### Deduplicación de clientes

En el alta de trabajo se busca un cliente por nombre, teléfono y fecha de registro; en la
conversión de cotizaciones solo por nombre y teléfono. Como la fecha se toma del día actual,
el mismo cliente puede duplicarse si se registra en fechas distintas.

### Estado inicial del trabajo

Todo trabajo nuevo nace en estado `Pendiente`, tanto en el alta normal como cuando se crea
desde una cotización independiente convertida.

### Estados del trabajo

Los estados son `Pendiente`, `En progreso` y `Completado`. Se cambian manualmente desde la
ficha del trabajo y no existe validación de transiciones entre estados.

### Fechas de inicio y fin

Las fechas de inicio y fin se capturan manualmente en Información estática. El sistema no
valida que la fecha de fin sea posterior a la de inicio.

### Carpeta de trabajo en Drive

Después de guardar el trabajo se intenta crear una carpeta llamada
`Trabajo_<id>_<idCliente>_<fecha_cr>` con las subcarpetas `Evidencias` y `Cotizaciones`. Si
falla, el trabajo queda con carpeta `Pendiente` y la sincronización al abrir el menú la
reintenta; este estado es independiente del estado comercial del trabajo.

### Edición limitada del trabajo

Al editar un trabajo solo se actualizan dirección y descripción. El cliente no se cambia
desde ahí: debe hacerse desde el catálogo de clientes.

### Eliminación de trabajo

Eliminar un trabajo no revisa si tiene cotizaciones, pagos, bitácoras ni evidencias
asociadas. Las claves foráneas están declaradas, pero SQLite no las aplica porque nunca se
activa `PRAGMA foreign_keys`.

### Clientes no eliminables

El sistema no implementa baja de clientes. El catálogo permite darlos de alta, consultarlos
y editarlos de forma indirecta, pero no borrarlos.

---

## 3. Cotizaciones

### Tipos de cotización

Las cotizaciones son `Normal` cuando están ligadas a un trabajo y `Prueba` cuando son
independientes. Una cotización normal solo se crea desde la ficha de un trabajo.

### Estados de cotización

Los estados disponibles son `Borrador`, `Pendiente`, `Enviada`, `Aprobada`, `Rechazada` y
`Cancelada`. `Cancelada` es un valor del combo, no una operación independiente.

### Cotizaciones aprobadas por trabajo

El sistema admite más de una cotización aprobada para un mismo trabajo. No hay validación
ni restricción en la base que lo impida, y el cálculo de pagos toma la primera aprobada que
devuelve la consulta.

### Cotización independiente

Una cotización de prueba puede crearse sin trabajo y sin prospecto obligatorio. Para
convertirla en trabajo se exigen nombre, teléfono, dirección y descripción.

### Conversión de cotización a trabajo

La conversión crea un trabajo en estado `Pendiente`, reutiliza o crea el cliente, vincula
la cotización como `Normal` y la desarchiva. El estado elegido en el diálogo de conversión
se aplica a la cotización, no al trabajo creado.

### Protección contra reconversión

Una cotización que ya tiene trabajo asignado no puede volver a convertirse. La conversión
está además envuelta en una transacción con reintentos por bloqueo de SQLite.

### Archivado de cotizaciones de prueba

Solo las cotizaciones `Prueba` sin trabajo pueden archivarse. Archivar es una marca que no
cambia el estado comercial; el historial activo excluye las archivadas.

### Cálculo de totales

El subtotal es la suma de conceptos y materiales. El IVA es `subtotal × porcentaje / 100` y
el total es `subtotal + IVA`; los importes se manejan como `float`, por lo que pueden
aparecer diferencias de redondeo.

### Porcentaje de IVA configurable

El porcentaje se lee de la clave `porcentaje_iva`, debe ser un entero entre 0 y 100 y por
defecto es 16. Si el valor falta o no es válido, se usa 16.

### IVA sin tasa histórica

La cotización guarda el importe de IVA, pero no el porcentaje usado. Al recalcular una
cotización antigua se aplica la tasa vigente, aunque el importe almacenado corresponda a otra
tasa.

### Guardado transaccional de cotizaciones

Insertar y actualizar una cotización con sus detalles ocurre en una sola transacción, con
reintentos automáticos ante bloqueos y rollback si falla alguna parte.

### Exportación a PDF

Solo se exporta a PDF una cotización guardada con folio. El documento incluye cliente,
estado, conceptos, materiales, subtotal, IVA y total.

### Exportación a Google Sheets

La exportación crea una hoja nueva, la mueve a la carpeta `Cotizaciones/Excel` del trabajo
y aplica formato de moneda. Se ejecuta sin reintentos automáticos para evitar hojas
duplicadas.

### Subida automática de PDF inactiva

Existe una bandera `subir_pdf` para subir automáticamente el PDF a Drive, pero nunca se
activa en el código. En la práctica esa subida no ocurre.

---

## 4. Bitácoras y evidencias

### Bitácora ligada a un trabajo

Toda bitácora se registra con un `id_trabajo` y normalmente se abre desde la ficha del
trabajo. La bitácora no requiere que la carpeta de Drive exista para poder guardarse.

### Datos obligatorios de bitácora

Son obligatorios el trabajador y las horas de entrada y salida. La fecha se genera
automáticamente; las notas y las evidencias son opcionales.

### Evidencias en Drive y caché local

Las evidencias son imágenes guardadas en la carpeta `Evidencias` de Drive, con copia local
como caché. Si falta la copia local se descarga; la carpeta `Evidencias` se crea al subir una
imagen, no al abrir o guardar la bitácora.

### Funcionamiento sin Drive

Si no hay conexión con Drive, la bitácora se guarda igual. El listado de evidencias queda
vacío y la subida de imágenes avisa el error.

### Borrado de evidencias

Eliminar una evidencia borra su registro de la base de datos, pero no elimina el archivo de
Drive. Pueden quedar archivos huérfanos en la carpeta del trabajo.

---

## 5. Pagos y saldos

### Pago ligado a trabajo

Los pagos se registran únicamente desde la ficha de un trabajo y se asocian siempre a un
`id_trabajo`. El sistema no contempla pagos independientes.

### Presupuesto desde cotización aprobada

El presupuesto usado para el saldo es el total de una cotización en estado `Aprobada`. Si no
existe una cotización aprobada, el presupuesto es 0, pero el sistema no impide registrar el
pago.

### Cálculo de saldo

El saldo pendiente es `max(0, presupuestado − abonado)` y se recalcula en pantalla cada vez
que se lista; no se persiste. La suma de abonos se lee como entero, por lo que los centavos
pueden truncarse.

### Validación de pagos

Monto, concepto y fecha son obligatorios; el concepto no puede contener solo dígitos y la
fecha no puede ser futura. No se valida que el monto sea positivo ni que exista un tope
contra el saldo.

### Monto no numérico

Si el monto capturado contiene texto, se muestra un aviso, pero el flujo continúa y puede
guardarse como 0. Es un comportamiento vigente que debe corregirse.

### Pagos que exceden el saldo

El sistema permite registrar pagos por encima del saldo pendiente. El saldo simplemente se
muestra en 0.

---

## 6. Empleados y herramientas

### Datos obligatorios del empleado

El alta exige nombre, sexo, puesto, RFC, fecha de nacimiento, CURP y una foto distinta de la
imagen por defecto del tema.

### Edad mínima del empleado

La aplicación solo permite empleados de 18 años o más. La validación se hace en la interfaz,
no en la capa de datos.

### Foto del empleado

La foto se guarda como ruta local y no se sube a Drive. Si el archivo se mueve o elimina, la
imagen deja de mostrarse.

### Borrado de empleado

Eliminar un empleado pide confirmación, pero no valida si tiene bitácoras asociadas. Por la
falta de claves foráneas activas pueden quedar referencias huérfanas.

### Datos obligatorios de herramienta

Toda herramienta requiere tipo, número de serie y foto válida, distinta de la imagen por
defecto.

### Tipos de herramienta únicos

No se permiten tipos de herramienta repetidos. La comparación ignora mayúsculas y
minúsculas.

### Eliminación de herramienta

Borrar una herramienta exige seleccionarla y confirmar la acción.

### Búsqueda de herramientas

El buscador filtra por número de serie y tipo, con coincidencia parcial. No filtra por
nombre de herramienta.

---

## 7. Configuración, Drive y Calendar

### Evento de inicio de trabajo

La creación automática del evento en Google Calendar es opcional y viene desactivada por
defecto. Requiere que `automaticamente_eventos` esté activo y que el trabajo tenga
`fecha_inicio`; sin esa fecha no se crea el evento.

### No existe recordatorio de inicio independiente

El “recordatorio” de inicio se implementa como evento de Google Calendar. La configuración
`recordatorio_informe` se guarda, pero ningún módulo la consume.

### Duración del evento

El evento empieza a la hora configurable `hora_defecto_calendar` o a las 09:00. Termina a la
misma hora de `fecha_fin` más una hora, o una hora después del inicio si no hay fecha de fin;
la duración mínima es una hora.

### Eventos sin duplicados

El id del evento se guarda en el trabajo. Si ya existe, se actualiza; si falla, se vuelve a
crear y se sobreescribe el id.

### Sincronización de carpetas pendientes

Al abrir el menú principal se intentan crear las carpetas de Drive de los trabajos que
quedaron en estado `Pendiente`.

### Subida de archivos a Drive

La subida evita duplicados actualizando el archivo existente con el mismo nombre. La
búsqueda no se limita a la carpeta destino, por lo que podría afectar un archivo homónimo en
otra carpeta.

### Cambio de tema

Cambiar el tema requiere reiniciar la aplicación para que se aplique por completo.

### Cambio de carpeta de PDF

Al cambiar la carpeta de PDF se intenta mover o crear la ruta. Si falla, se avisa y se
conserva la ruta anterior.

### Soporte técnico

El formulario de soporte envía correo a un destinatario fijo, exige cuerpo del mensaje y
usa tipos y prioridades controlados.

---

## 8. Respaldos e informes

### Frecuencias de respaldo

Las frecuencias son `diaria`, `semanal`, `cada cierre` y `manual`. La opción manual desactiva
el respaldo diario, semanal y el preguntar al cerrar.

### Respaldo automático al abrir

Al abrir el menú se respalda automáticamente si la frecuencia es diaria o semanal y ya
pasaron los días configurados. Si está activo “preguntar”, se pide confirmación.

### Respaldo al cerrar

Al cerrar solo se respalda si la frecuencia es `cada cierre`, con confirmación previa según
la configuración.

### Subida manual de respaldo

La subida manual exige una cuenta de Google vinculada. La fecha `ultima_copia` se actualiza
solo si la subida terminó correctamente y no se reintenta automáticamente para evitar dos
copias del mismo archivo.

### Restauración de base

La restauración busca exactamente el archivo `sistema_EN` en la carpeta `Base de datos` de
Drive.

### Informes mensuales

El color de cada día depende del estado: verde el día 1, naranja los días intermedios y rojo
después. Los informes se exportan a PDF; la opción de Excel todavía no está disponible.

---

## 9. Integridad de datos

### Claves foráneas no aplicadas

Aunque el esquema declara claves foráneas, SQLite no las hace cumplir porque nunca se
ejecuta `PRAGMA foreign_keys = ON`. Existen referencias huérfanas preexistentes en
detalles de cotización, bitácoras y pagos.

### Bloqueos de SQLite

Las conexiones usan un `busy_timeout` de 5 segundos para reducir fallos por bloqueo. Las
operaciones críticas, como guardar cotizaciones o convertirlas, además reintentan y hacen
rollback.
