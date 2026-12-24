package dev.incidentflow.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para guardar un postmortem.
 *
 * @param impact  impacto
 * @param cause   causa
 * @param actions acciones
 * @param version versión leída; 0 si aún no existe postmortem
 */
public record SavePostmortemRequest(
        @NotBlank(message = "El impacto es obligatorio")
        @Size(max = 4000, message = "El impacto no puede superar 4000 caracteres")
        String impact,
        @NotBlank(message = "La causa es obligatoria")
        @Size(max = 4000, message = "La causa no puede superar 4000 caracteres")
        String cause,
        @NotBlank(message = "Las acciones son obligatorias")
        @Size(max = 4000, message = "Las acciones no pueden superar 4000 caracteres")
        String actions,
        @NotNull(message = "La versión es obligatoria")
        Long version) {
}
