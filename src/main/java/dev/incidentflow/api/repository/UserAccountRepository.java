package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.UserAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a cuentas de usuario.
 */
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /**
     * Busca una cuenta por correo, sin distinguir existencia previa.
     *
     * @param email correo de acceso
     * @return la cuenta, si existe
     */
    Optional<UserAccount> findByEmailIgnoreCase(String email);

    /**
     * Lista las cuentas con su equipo, ordenadas por nombre visible.
     *
     * @return usuarios ordenados por nombre
     */
    @EntityGraph(attributePaths = "team")
    List<UserAccount> findAllByOrderByDisplayNameAsc();

    /**
     * Obtiene una cuenta con su equipo.
     *
     * @param id identificador
     * @return la cuenta, si existe
     */
    @EntityGraph(attributePaths = "team")
    Optional<UserAccount> findWithTeamById(Long id);
}
