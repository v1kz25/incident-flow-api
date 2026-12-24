package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.IncidentEventType;
import java.time.Instant;

/**
 * Evento de la cronología de un incidente.
 *
 * @param id        identificador
 * @param type      tipo de evento
 * @param actor     usuario que realizó la acción
 * @param summary   descripción breve
 * @param commentId comentario asociado, si el evento es un comentario
 * @param createdAt instante del evento
 */
public record TimelineEventResponse(
        Long id,
        IncidentEventType type,
        UserResponse actor,
        String summary,
        Long commentId,
        Instant createdAt) {
}
