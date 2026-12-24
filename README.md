# IncidentFlow API
API de IncidentFlow. Java 21, Spring Boot 4.2.0, Maven Wrapper, PostgreSQL y Flyway. Consulta [la guía](docs/engineering-guide.md), [la decisión de tiempo real](docs/realtime.md) y las issues.

## Inicio local
Necesitas Java 21, PostgreSQL y acceso a Maven Central. Crea una base y usuario llamados incidentflow con contraseña incidentflow para desarrollo local, o establece DB_URL, DB_USER y DB_PASSWORD. No uses estas credenciales en producción.

En Windows: ./mvnw.cmd spring-boot:run; pruebas: ./mvnw.cmd verify. En Unix: ./mvnw spring-boot:run y ./mvnw verify. El servidor arranca en el puerto 8080. Las migraciones van en src/main/resources/db/migration.

Al arrancar, si no hay usuarios, se crean estas cuentas de demostración:

- nora@incidentflow.local / requester123 (REQUESTER)
- alex@incidentflow.local / agent123 (AGENT)
- admin@incidentflow.local / admin123 (ADMIN)

## Contrato inicial
- `POST /api/auth/login` con `{ "email", "password" }` devuelve `{ token, tokenType, user }`.
- El resto de rutas requieren `Authorization: Bearer <token>`.
- `GET /api/auth/me` devuelve el usuario autenticado.
- `POST /api/incidents` crea un incidente OPEN con título, descripción y severidad (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- `GET /api/incidents` devuelve una página `{ content, page, size, totalElements, totalPages }` y acepta `status`, `severity`, `assigneeId`, `unassigned`, `teamId`, `tagId`, `q`, `page` y `size`. Un REQUESTER solo ve los suyos; AGENT y ADMIN ven todos.
- `GET /api/incidents/{id}` obtiene un incidente visible, con sus etiquetas.
- Sin token: 401. Datos inválidos: 400 con mensaje comprensible.
- `GET /api/teams` lista equipos; `GET /api/users` (AGENT/ADMIN) lista usuarios y su equipo.
- `PATCH /api/incidents/{id}/status` (AGENT/ADMIN): OPEN → INVESTIGATING → RESOLVED.
- `PATCH /api/incidents/{id}/assignment` (AGENT/ADMIN) con `{ assigneeId, teamId }`. Solo se asigna a AGENT o ADMIN.
- Transiciones inválidas y asignaciones a REQUESTER: 400. Acciones sin permiso: 403.
- `PATCH /api/incidents/{id}` edita título, descripción y severidad. Un REQUESTER solo edita los suyos.
- Toda mutación envía `version`. Si no coincide, la API responde 409 con el incidente actual y no sobrescribe el cambio previo.
- Un incidente RESOLVED no admite edición de contenido.
- `POST /api/incidents/{id}/comments` con `{ "body" }` publica un comentario si el usuario puede ver el incidente.
- `GET /api/incidents/{id}/comments` lista comentarios en orden cronológico.
- `GET /api/incidents/{id}/timeline` devuelve la cronología (creación, edición, estado, asignación y comentarios) con autor y fecha, del más antiguo al más reciente.
- `GET /api/tags` lista etiquetas; `POST /api/tags` (AGENT/ADMIN) crea una etiqueta.
- `PATCH /api/incidents/{id}/tags` sustituye las etiquetas y exige `version`.
- `GET /api/dashboard` resume incidentes visibles con los mismos filtros del listado.
- `GET /api/incidents/{id}/postmortem` consulta el postmortem; `PUT` (AGENT/ADMIN) lo guarda solo si el incidente está RESOLVED y exige `version`.
- `GET /api/events?afterId=&limit=` devuelve eventos visibles posteriores a `afterId` para sondeo y reconexión. La decisión de tiempo real está en `docs/realtime.md`.
