package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Severity;
import java.time.Instant;
import java.util.List;

/**
 * Incidente tal y como se expone en la API.
 *
 * @param id          identificador
 * @param title       título
 * @param description detalle
 * @param severity    severidad
 * @param status      estado actual
 * @param reporter    usuario que lo creó
 * @param assignee    responsable asignado, si lo hay
 * @param team        equipo asignado, si lo hay
 * @param tags        etiquetas asociadas
 * @param createdAt   instante de creación
 * @param updatedAt   instante de última actualización
 * @param version     versión para detectar ediciones concurrentes
 */
public record IncidentResponse(
        Long id,
        String title,
        String description,
        Severity severity,
        IncidentStatus status,
        UserResponse reporter,
        UserResponse assignee,
        TeamResponse team,
        List<TagResponse> tags,
        Instant createdAt,
        Instant updatedAt,
        Long version) {
}
