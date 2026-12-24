package dev.incidentflow.api.dto;

import java.time.Instant;

/**
 * Comentario tal y como se expone en la API.
 *
 * @param id         identificador
 * @param incidentId incidente al que pertenece
 * @param body       texto
 * @param author     autor
 * @param createdAt  instante de publicación
 */
public record CommentResponse(
        Long id,
        Long incidentId,
        String body,
        UserResponse author,
        Instant createdAt) {
}
