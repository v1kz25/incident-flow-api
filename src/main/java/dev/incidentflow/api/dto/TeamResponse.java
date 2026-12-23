package dev.incidentflow.api.dto;

/**
 * Equipo expuesto por la API.
 *
 * @param id   identificador
 * @param name nombre del equipo
 */
public record TeamResponse(Long id, String name) {
}
