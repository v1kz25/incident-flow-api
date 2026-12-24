# Actualización en tiempo real

## Decisión
La API no abre todavía un canal push. El caso de uso acordado es que la web refresque el listado, el detalle, la cronología y el dashboard cuando otro usuario cambie un incidente, sin recargar la página a mano.

Para esta entrega se elige un **sondeo incremental** sobre la cronología ya persistida:

- `GET /api/events?afterId={id}&limit={n}`
- El cliente guarda el último `id` recibido y, al reconectar, pide solo los eventos posteriores.
- Cada evento indica `incidentId` y `incidentVersion` para que la web decida si recarga el detalle.

Server-Sent Events queda como transporte futuro. WebSocket se descarta por ahora: exige más infraestructura, reconexión propia y no aporta nada que SSE no cubra en un flujo unidireccional servidor → cliente.

## Alcance de esta entrega
- Contrato de lectura autenticado y filtrado por visibilidad.
- Reconexión idempotente mediante `afterId`.
- Documentación de riesgos y de las pruebas que deberá cubrir un canal push.

Queda fuera: SSE, WebSocket, fan-out entre varias instancias y notificaciones al navegador.

## Riesgos
- El sondeo aumenta peticiones si el intervalo es corto.
- Un `afterId` antiguo puede devolver un lote grande; `limit` lo acota a 100.
- Si la web ignora `incidentVersion`, puede mostrar un detalle desfasado hasta el siguiente sondeo.
- Un canal push futuro deberá repetir las mismas reglas de visibilidad: un REQUESTER no puede recibir eventos de incidentes ajenos.

## Criterios para una entrega posterior
1. `GET /api/events/stream` con SSE y `Last-Event-ID`.
2. El stream cierra o rechaza tokens caducados.
3. Tras reconectar, el cliente recupera los eventos perdidos con `afterId` o `Last-Event-ID`.
4. Un cambio de estado, asignación, comentario o postmortem llega al cliente autorizado en menos de unos segundos.
5. Pruebas de reconexión, permisos y actualización de datos, además de las de este sondeo.

## Cómo se probarían reconexión, permisos y datos
- Reconexión: pedir `afterId=0`, guardar el último id y repetir la llamada; no deben repetirse eventos ya vistos.
- Permisos: sin token, 401; un REQUESTER no recibe eventos de un incidente que no creó.
- Datos: tras un cambio de estado o un comentario, el siguiente sondeo incluye el evento nuevo y la `incidentVersion` actualizada.
