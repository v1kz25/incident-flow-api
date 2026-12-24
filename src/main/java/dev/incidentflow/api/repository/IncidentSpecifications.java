package dev.incidentflow.api.repository;

import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Severity;
import dev.incidentflow.api.entity.Incident;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros combinables del listado de incidentes.
 */
public final class IncidentSpecifications {

    private IncidentSpecifications() {
    }

    /**
     * Construye la especificación a partir de los filtros opcionales.
     *
     * @param reporterId  si no es nulo, limita a los incidentes de ese autor
     * @param status      estado
     * @param severity    severidad
     * @param assigneeId  responsable
     * @param unassigned  si es verdadero, solo incidentes sin responsable
     * @param teamId      equipo
     * @param tagId       etiqueta
     * @param query       texto libre en título o descripción
     * @return especificación JPA
     */
    public static Specification<Incident> matching(Long reporterId,
                                                   IncidentStatus status,
                                                   Severity severity,
                                                   Long assigneeId,
                                                   boolean unassigned,
                                                   Long teamId,
                                                   Long tagId,
                                                   String query) {
        return (root, criteriaQuery, builder) -> {
            if (criteriaQuery != null) {
                criteriaQuery.distinct(true);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (reporterId != null) {
                predicates.add(builder.equal(root.get("reporter").get("id"), reporterId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (severity != null) {
                predicates.add(builder.equal(root.get("severity"), severity));
            }
            if (unassigned) {
                predicates.add(builder.isNull(root.get("assignee")));
            } else if (assigneeId != null) {
                predicates.add(builder.equal(root.get("assignee").get("id"), assigneeId));
            }
            if (teamId != null) {
                predicates.add(builder.equal(root.get("team").get("id"), teamId));
            }
            if (tagId != null) {
                predicates.add(builder.equal(root.join("tags", JoinType.INNER).get("id"), tagId));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern),
                        builder.like(builder.lower(root.get("description")), pattern)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
