package dev.incidentflow.api.dto;

import java.time.Instant;

/**
 * Conflicto de versión al guardar un postmortem.
 *
 * @param timestamp instante
 * @param status    código HTTP
 * @param error     texto del estado
 * @param message   mensaje
 * @param path      ruta
 * @param current   postmortem actual
 */
public record PostmortemConflictResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        PostmortemResponse current) {
}
