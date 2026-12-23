package dev.incidentflow.api.dto;

/**
 * Petición de asignación de un incidente.
 *
 * @param assigneeId responsable; {@code null} deja el incidente sin persona asignada
 * @param teamId     equipo; {@code null} usa el equipo del responsable si existe
 */
public record AssignIncidentRequest(Long assigneeId, Long teamId) {
}
