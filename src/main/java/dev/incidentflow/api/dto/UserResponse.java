package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.Role;

/**
 * Usuario autenticado expuesto por la API.
 *
 * @param id          identificador
 * @param email       correo
 * @param displayName nombre visible
 * @param role        rol de autorización
 */
public record UserResponse(Long id, String email, String displayName, Role role) {
}
