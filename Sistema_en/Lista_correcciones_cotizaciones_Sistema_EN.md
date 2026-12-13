# Lista de correcciones — Cotizaciones de Sistema_EN

Revisión del código en GitHub (`ares-linux/Sistema_EN`, commit `194b40e`, 2026-12-09) hecha el 2026-12-12. Ninguna corrección está aplicada todavía.

## Prioridad alta

- [ ] **Botón de eliminar materiales sin acción.** En `V_R_Cotizacion.java` y `V_R_Cotizacion_independiente.java` el botón `b_borrar_materiales` (“−”, “Eliminar material”) existe pero no tiene `addActionListener`, así que no se pueden eliminar materiales desde la ventana. Debe comportarse igual que eliminar conceptos. (Aris, 2026-12-12: “ni idea cómo se me pasó el botón para eliminar materiales”.)
- [ ] **Botones de editar concepto y material sin acción.** `b_editar_conceptos` y `b_editar_materiales` (“E”) tampoco tienen `addActionListener` en ninguna de las dos ventanas de cotización; al presionarlos no pasa nada. Deben cargar la fila seleccionada en los campos para editarla y guardar el cambio en la tabla.
- [ ] **Solo una cotización aprobada por trabajo.** La ventana muestra el aviso “No pueden existir más de una cotización aprobada para un mismo trabajo”, pero ni la base de datos ni `CotizacionDAO` lo impiden: se pueden aprobar varias. Además, `CotizacionDAO.obtenerTotal(id_trabajo)` toma la primera aprobada sin `ORDER BY`, así que la ventana de pagos puede usar un total equivocado. Corregir con validación al guardar y/o índice único parcial en SQLite, y hacer `obtenerTotal` determinista.

## Prioridad media

- [ ] **Borrar conceptos/materiales guardados es inmediato.** Al eliminar un detalle ya guardado se borra de la base en ese momento, antes de guardar la edición; si el usuario cancela, el detalle no regresa. Lo correcto es marcarlo para borrar y aplicar el borrado al guardar, dentro de la misma transacción de `actualizarCotizacionConDetalles`.
- [ ] **Detalles huérfanos al eliminar una cotización.** `Detalles_cotizacion` declara `ON DELETE CASCADE`, pero nunca se ejecuta `PRAGMA foreign_keys = ON`, así que SQLite no lo aplica y los detalles quedan huérfanos. Activar las llaves foráneas en cada conexión o borrar los detalles en la misma transacción que la cotización.
- [ ] **Dinero con `float`.** Subtotal, IVA, total, cantidad y precios usan `float`/`REAL`, con posibles diferencias de centavos. Migrar a `BigDecimal` o centavos enteros.

## Prioridad baja

- [ ] Quitar mensajes de depuración en consola (`System.out.println` de conteos y errores) en `CotizacionDAO`, `Detalles_cotizacionDAO` y las ventanas de cotización.
- [ ] Revisar los demás botones con `TODO` sin acción en ambas ventanas de cotización.

## Lo que ya está bien (no tocar sin necesidad)

- Guardar/editar cotización con detalles usa transacción con rollback y reintentos si la base está bloqueada.
- Cotizaciones de prueba: archivar, buscar por nombre/fecha y convertir a trabajo.
- Exportación a PDF y Excel.
- El IVA se calcula desde la configuración.
