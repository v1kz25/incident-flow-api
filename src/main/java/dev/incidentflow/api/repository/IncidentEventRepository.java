package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.IncidentEvent;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la cronología de auditoría.
 */
public interface IncidentEventRepository extends JpaRepository<IncidentEvent, Long> {

    /**
     * Lista los eventos de un incidente en orden cronológico.
     *
     * @param incidentId identificador del incidente
     * @return eventos del más antiguo al más reciente
     */
    @EntityGraph(attributePaths = {"actor", "comment"})
    List<IncidentEvent> findByIncidentIdOrderByCreatedAtAscIdAsc(Long incidentId);
}
