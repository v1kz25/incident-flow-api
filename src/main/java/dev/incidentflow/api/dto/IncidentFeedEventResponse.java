package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.IncidentEventType;
import java.time.Instant;

/**
 * Evento del feed incremental de incidentes.
 *
 * @param id               identificador monótono del evento
 * @param incidentId       incidente afectado
 * @param incidentVersion  versión actual del incidente
 * @param type             tipo de evento
 * @param actor            usuario que realizó la acción
 * @param summary          descripción breve
 * @param createdAt        instante del evento
 */
public record IncidentFeedEventResponse(
        Long id,
        Long incidentId,
        Long incidentVersion,
        IncidentEventType type,
        UserResponse actor,
        String summary,
        Instant createdAt) {
}
