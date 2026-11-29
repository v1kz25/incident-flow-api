# IncidentFlow API
Esqueleto inicial sin funcionalidades de negocio. Java 21, Spring Boot 4.2.0, Maven Wrapper, PostgreSQL y Flyway. Consulta [la guía](docs/engineering-guide.md) y las issues.

## Inicio local
Necesitas Java 21, PostgreSQL y acceso a Maven Central. Crea una base y usuario llamados incidentflow con contraseña incidentflow para desarrollo local, o establece DB_URL, DB_USER y DB_PASSWORD. No uses estas credenciales en producción.

En Windows: ./mvnw.cmd spring-boot:run; pruebas: ./mvnw.cmd verify. En Unix: ./mvnw spring-boot:run y ./mvnw verify. El servidor arranca en el puerto 8080; aún no hay endpoints de negocio. Las migraciones van en src/main/resources/db/migration.
