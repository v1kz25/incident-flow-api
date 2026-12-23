package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.Role;

/**
 * Usuario con su equipo, usado en listados de asignación.
 *
 * @param id          identificador
 * @param email       correo
 * @param displayName nombre visible
 * @param role        rol
 * @param team        equipo, si tiene uno
 */
public record UserDetailResponse(Long id, String email, String displayName, Role role, TeamResponse team) {
}
