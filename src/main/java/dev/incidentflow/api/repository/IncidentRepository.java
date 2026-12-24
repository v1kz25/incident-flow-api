package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.Incident;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Acceso a incidentes.
 */
public interface IncidentRepository extends JpaRepository<Incident, Long>, JpaSpecificationExecutor<Incident> {

    /**
     * Lista todos los incidentes con su autor, del más reciente al más antiguo.
     *
     * @return incidentes ordenados por fecha de creación descendente
     */
    @EntityGraph(attributePaths = {"reporter", "assignee", "team", "tags"})
    List<Incident> findAllByOrderByCreatedAtDesc();

    /**
     * Lista los incidentes creados por un usuario.
     *
     * @param reporterId identificador del autor
     * @return incidentes de ese autor, del más reciente al más antiguo
     */
    @EntityGraph(attributePaths = {"reporter", "assignee", "team", "tags"})
    List<Incident> findByReporterIdOrderByCreatedAtDesc(Long reporterId);

    /**
     * Obtiene un incidente con su autor.
     *
     * @param id identificador del incidente
     * @return el incidente, si existe
     */
    @EntityGraph(attributePaths = {"reporter", "assignee", "team", "tags"})
    Optional<Incident> findWithReporterById(Long id);
}
