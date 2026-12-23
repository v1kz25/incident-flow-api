package dev.incidentflow.api.config;

import dev.incidentflow.api.domain.Role;
import dev.incidentflow.api.entity.Team;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.repository.TeamRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea equipos y cuentas de demostración si aún no existen.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DataSeeder.class);

    private final UserAccountRepository userAccountRepository;
    private final TeamRepository teamRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserAccountRepository userAccountRepository,
                      TeamRepository teamRepository,
                      PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.teamRepository = teamRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Garantiza los equipos y las cuentas iniciales, también tras una base ya usada.
     *
     * @param args argumentos de arranque
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Team support = ensureTeam("Soporte");
        Team platform = ensureTeam("Plataforma");

        ensureUser("nora@incidentflow.local", "requester123", "Nora", Role.REQUESTER, null);
        ensureUser("alex@incidentflow.local", "agent123", "Alex", Role.AGENT, support);
        ensureUser("admin@incidentflow.local", "admin123", "Admin", Role.ADMIN, platform);

        LOG.info("Equipos y cuentas de demostración disponibles para REQUESTER, AGENT y ADMIN");
    }

    private Team ensureTeam(String name) {
        return teamRepository.findByName(name).orElseGet(() -> teamRepository.save(new Team(name)));
    }

    private void ensureUser(String email, String password, String displayName, Role role, Team team) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                userAccountRepository.save(new UserAccount(email, passwordEncoder.encode(password), displayName, role)));
        if (team != null && user.getTeam() == null) {
            user.setTeam(team);
            userAccountRepository.save(user);
        }
    }
}
