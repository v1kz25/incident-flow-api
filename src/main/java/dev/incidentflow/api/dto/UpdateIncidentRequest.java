package dev.incidentflow.api.dto;

import dev.incidentflow.api.domain.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para editar el contenido de un incidente.
 *
 * @param title       título breve
 * @param description detalle del problema
 * @param severity    severidad
 * @param version     versión leída por el cliente
 */
public record UpdateIncidentRequest(
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 160, message = "El título no puede superar 160 caracteres")
        String title,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(max = 4000, message = "La descripción no puede superar 4000 caracteres")
        String description,

        @NotNull(message = "La severidad es obligatoria")
        Severity severity,

        @NotNull(message = "La versión es obligatoria")
        Long version) {
}
