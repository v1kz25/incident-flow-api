package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.Tag;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a etiquetas.
 */
public interface TagRepository extends JpaRepository<Tag, Long> {

    /**
     * Busca una etiqueta por nombre, sin distinguir mayúsculas.
     *
     * @param name nombre
     * @return la etiqueta, si existe
     */
    Optional<Tag> findByNameIgnoreCase(String name);

    /**
     * Lista las etiquetas ordenadas por nombre.
     *
     * @return etiquetas
     */
    List<Tag> findAllByOrderByNameAsc();
}
