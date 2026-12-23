package dev.incidentflow.api.dto;

import java.time.Instant;

/**
 * Conflicto de edición concurrente, con el estado actual para recuperarse.
 *
 * @param timestamp momento del conflicto
 * @param status    código HTTP
 * @param error     descripción corta
 * @param message   mensaje comprensible
 * @param path      ruta solicitada
 * @param current   incidente tal y como está ahora en el servidor
 */
public record ConflictResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        IncidentResponse current) {
}
