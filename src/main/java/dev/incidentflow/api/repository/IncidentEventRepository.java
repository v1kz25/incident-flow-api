package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.IncidentEvent;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Lista eventos posteriores a un identificador, del más antiguo al más reciente.
     *
     * @param afterId  último evento ya visto; 0 para empezar
     * @param pageable límite de resultados
     * @return eventos nuevos
     */
    @EntityGraph(attributePaths = {"actor", "incident", "incident.reporter"})
    @Query("select e from IncidentEvent e where e.id > :afterId order by e.id asc")
    List<IncidentEvent> findAfterId(@Param("afterId") Long afterId, Pageable pageable);

    /**
     * Lista eventos posteriores de los incidentes creados por un usuario.
     *
     * @param afterId    último evento ya visto
     * @param reporterId autor de los incidentes
     * @param pageable   límite de resultados
     * @return eventos nuevos visibles para ese autor
     */
    @EntityGraph(attributePaths = {"actor", "incident", "incident.reporter"})
    @Query("""
            select e from IncidentEvent e
            where e.id > :afterId and e.incident.reporter.id = :reporterId
            order by e.id asc
            """)
    List<IncidentEvent> findAfterIdForReporter(@Param("afterId") Long afterId,
                                               @Param("reporterId") Long reporterId,
                                               Pageable pageable);
}
