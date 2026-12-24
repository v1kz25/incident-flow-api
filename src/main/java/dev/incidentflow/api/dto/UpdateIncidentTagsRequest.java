package dev.incidentflow.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Sustituye las etiquetas de un incidente.
 *
 * @param tagIds  identificadores de etiquetas; una lista vacía las quita todas
 * @param version versión leída del incidente
 */
public record UpdateIncidentTagsRequest(
        @NotNull(message = "La lista de etiquetas es obligatoria")
        List<Long> tagIds,
        @NotNull(message = "La versión es obligatoria")
        Long version) {
}
