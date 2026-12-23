package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.IncidentStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Petición de cambio de estado.
 *
 * @param status  nuevo estado
 * @param version versión leída por el cliente
 */
public record UpdateIncidentStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        IncidentStatus status,

        @NotNull(message = "La versión es obligatoria")
        Long version) {
}
