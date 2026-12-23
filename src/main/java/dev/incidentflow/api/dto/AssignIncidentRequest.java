package dev.incidentflow.api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Petición de asignación de un incidente.
 *
 * @param assigneeId responsable; {@code null} deja el incidente sin persona asignada
 * @param teamId     equipo; {@code null} usa el equipo del responsable si existe
 * @param version    versión leída por el cliente
 */
public record AssignIncidentRequest(
        Long assigneeId,
        Long teamId,
        @NotNull(message = "La versión es obligatoria")
        Long version) {
}
