package dev.incidentflow.api.dto;

import java.util.List;

/**
 * Página de resultados con metadatos de paginación.
 *
 * @param content       elementos de la página
 * @param page          índice de página, empezando en 0
 * @param size          tamaño solicitado
 * @param totalElements total de elementos que cumplen el filtro
 * @param totalPages    número de páginas
 * @param <T>           tipo de elemento
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
