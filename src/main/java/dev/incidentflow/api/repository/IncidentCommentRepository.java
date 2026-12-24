package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.IncidentComment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a comentarios de incidentes.
 */
public interface IncidentCommentRepository extends JpaRepository<IncidentComment, Long> {

    /**
     * Lista los comentarios de un incidente en orden cronológico.
     *
     * @param incidentId identificador del incidente
     * @return comentarios del más antiguo al más reciente
     */
    @EntityGraph(attributePaths = {"author"})
    List<IncidentComment> findByIncidentIdOrderByCreatedAtAscIdAsc(Long incidentId);
}
