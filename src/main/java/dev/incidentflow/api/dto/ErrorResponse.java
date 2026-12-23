package dev.incidentflow.api.dto;

import java.time.Instant;

/**
 * Cuerpo estándar de respuesta de error.
 *
 * @param timestamp momento del error
 * @param status    código HTTP
 * @param error     descripción corta
 * @param message   mensaje comprensible para el cliente
 * @param path      ruta solicitada
 */
public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {
}
