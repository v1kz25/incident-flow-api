package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.IncidentPostmortem;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a postmortems.
 */
public interface IncidentPostmortemRepository extends JpaRepository<IncidentPostmortem, Long> {

    /**
     * Obtiene el postmortem de un incidente.
     *
     * @param incidentId identificador del incidente
     * @return el postmortem, si existe
     */
    @EntityGraph(attributePaths = {"author", "incident"})
    Optional<IncidentPostmortem> findByIncidentId(Long incidentId);

    /**
     * Indica si el incidente ya tiene postmortem.
     *
     * @param incidentId identificador
     * @return verdadero si existe
     */
    boolean existsByIncidentId(Long incidentId);
}
