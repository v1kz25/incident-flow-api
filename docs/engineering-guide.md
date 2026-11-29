# Guía de ingeniería
IncidentFlow es un proyecto de aprendizaje. Cada entrega debe proporcionar un flujo vertical comprobable entre API y web. Consulta las issues y dependencias antes de empezar.

1. Comprende requisitos, ejemplos y criterios de aceptación.
2. Revisa código y convenciones; diseña lo mínimo y explica decisiones, alternativas y riesgos.
3. Implementa a mano en cambios pequeños; evita abstracciones prematuras y secretos.
4. Comprueba casos normales, límites, errores y permisos; ejecuta pruebas y builds.
5. Describe el cambio y sus comprobaciones en la pull request.

## Alcance
MVP: autenticación, roles, usuarios y equipos; incidentes OPEN, INVESTIGATING y RESOLVED, severidad y asignación; comentarios y auditoría; etiquetas, filtros, paginación, dashboard y postmortem sencillo. Seguridad, pruebas y concurrencia acompañan las entregas. Tiempo real queda para el futuro.

## Contratos y seguridad
Acordar contratos entre API y web antes de cada entrega. Validar datos y permisos en el servidor; la interfaz no es una barrera de seguridad. Considerar conflictos de edición y no registrar credenciales. Investigar las decisiones de autenticación y roles antes de implementarlas.
