package dev.incidentflow.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear una etiqueta.
 *
 * @param name nombre de la etiqueta
 */
public record CreateTagRequest(
        @NotBlank(message = "El nombre de la etiqueta es obligatorio")
        @Size(max = 40, message = "El nombre de la etiqueta no puede superar 40 caracteres")
        String name) {
}
