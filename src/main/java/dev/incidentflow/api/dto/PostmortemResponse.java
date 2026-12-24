package dev.incidentflow.api.dto;

import java.time.Instant;

/**
 * Postmortem tal y como se expone en la API.
 *
 * @param id         identificador
 * @param incidentId incidente
 * @param impact     impacto
 * @param cause      causa
 * @param actions    acciones
 * @param author     último autor
 * @param createdAt  instante de creación
 * @param updatedAt  instante de última actualización
 * @param version    versión para detectar ediciones concurrentes
 */
public record PostmortemResponse(
        Long id,
        Long incidentId,
        String impact,
        String cause,
        String actions,
        UserResponse author,
        Instant createdAt,
        Instant updatedAt,
        Long version) {
}
