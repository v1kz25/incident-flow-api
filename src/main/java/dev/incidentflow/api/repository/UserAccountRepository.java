package dev.incidentflow.api.repository;

import dev.incidentflow.api.entity.UserAccount;
import java.util.Optional;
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
}
