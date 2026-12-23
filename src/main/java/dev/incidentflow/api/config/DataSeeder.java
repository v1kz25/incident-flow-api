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
 * Crea equipos y cuentas iniciales si la base está vacía.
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
     * Inserta equipos y un usuario de cada rol cuando aún no hay cuentas.
     *
     * @param args argumentos de arranque
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userAccountRepository.count() > 0) {
            return;
        }
        Team support = teamRepository.save(new Team("Soporte"));
        Team platform = teamRepository.save(new Team("Plataforma"));

        userAccountRepository.save(new UserAccount(
                "nora@incidentflow.local", passwordEncoder.encode("requester123"), "Nora", Role.REQUESTER));

        UserAccount alex = new UserAccount(
                "alex@incidentflow.local", passwordEncoder.encode("agent123"), "Alex", Role.AGENT);
        alex.setTeam(support);
        userAccountRepository.save(alex);

        UserAccount admin = new UserAccount(
                "admin@incidentflow.local", passwordEncoder.encode("admin123"), "Admin", Role.ADMIN);
        admin.setTeam(platform);
        userAccountRepository.save(admin);

        LOG.info("Equipos y cuentas iniciales creados para REQUESTER, AGENT y ADMIN");
    }
}
