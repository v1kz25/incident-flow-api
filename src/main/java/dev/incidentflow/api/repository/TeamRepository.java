package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.Team;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a equipos.
 */
public interface TeamRepository extends JpaRepository<Team, Long> {

    /**
     * Lista los equipos ordenados por nombre.
     *
     * @return equipos en orden alfabético
     */
    List<Team> findAllByOrderByNameAsc();

    /**
     * Busca un equipo por nombre exacto.
     *
     * @param name nombre del equipo
     * @return el equipo, si existe
     */
    Optional<Team> findByName(String name);
}
