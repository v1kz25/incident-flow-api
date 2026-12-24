package dev.incidentflow.api.dto;

/**
 * Etiqueta expuesta por la API.
 *
 * @param id   identificador
 * @param name nombre
 */
public record TagResponse(Long id, String name) {
}
