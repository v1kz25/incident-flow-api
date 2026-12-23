package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.IncidentStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Petición de cambio de estado.
 *
 * @param status nuevo estado
 */
public record UpdateIncidentStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        IncidentStatus status) {
}
