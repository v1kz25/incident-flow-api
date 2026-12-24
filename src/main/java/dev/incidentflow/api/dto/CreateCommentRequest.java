package dev.incidentflow.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para publicar un comentario.
 *
 * @param body texto del comentario
 */
public record CreateCommentRequest(
        @NotBlank(message = "El comentario es obligatorio")
        @Size(max = 4000, message = "El comentario no puede superar 4000 caracteres")
        String body) {
}
