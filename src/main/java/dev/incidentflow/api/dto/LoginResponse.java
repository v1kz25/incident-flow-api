package dev.incidentflow.api.dto;

/**
 * Resultado de un inicio de sesión correcto.
 *
 * @param token     JWT de acceso
 * @param tokenType tipo de token, siempre Bearer
 * @param user      usuario autenticado
 */
public record LoginResponse(String token, String tokenType, UserResponse user) {
}
