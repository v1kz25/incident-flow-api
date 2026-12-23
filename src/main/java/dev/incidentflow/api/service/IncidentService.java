package dev.incidentflow.api.service;

import dev.incidentflow.api.domain.Role;
import dev.incidentflow.api.dto.CreateIncidentRequest;
import dev.incidentflow.api.dto.IncidentResponse;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.entity.Incident;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.exception.IncidentNotFoundException;
import dev.incidentflow.api.repository.IncidentRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
import dev.incidentflow.api.security.AccountPrincipal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Alta y consulta de incidentes con control de visibilidad por rol.
 */
@Service
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final UserAccountRepository userAccountRepository;

    public IncidentService(IncidentRepository incidentRepository, UserAccountRepository userAccountRepository) {
        this.incidentRepository = incidentRepository;
        this.userAccountRepository = userAccountRepository;
    }

    /**
     * Crea un incidente en estado OPEN a nombre del usuario autenticado.
     *
     * @param request   datos de alta
     * @param principal usuario autenticado
     * @return el incidente persistido
     */
    @Transactional
    public IncidentResponse create(CreateIncidentRequest request, AccountPrincipal principal) {
        UserAccount reporter = userAccountRepository.findById(principal.getId())
                .orElseThrow(() -> new IncidentNotFoundException(0L));
        Incident incident = new Incident(
                request.title().trim(),
                request.description().trim(),
                request.severity(),
                reporter,
                Instant.now());
        return toResponse(incidentRepository.save(incident));
    }

    /**
     * Lista los incidentes visibles para el usuario.
     *
     * @param principal usuario autenticado
     * @return incidentes propios si es REQUESTER; todos si es AGENT o ADMIN
     */
    @Transactional(readOnly = true)
    public List<IncidentResponse> list(AccountPrincipal principal) {
        List<Incident> incidents = canSeeAll(principal)
                ? incidentRepository.findAllByOrderByCreatedAtDesc()
                : incidentRepository.findByReporterIdOrderByCreatedAtDesc(principal.getId());
        return incidents.stream().map(this::toResponse).toList();
    }

    /**
     * Obtiene un incidente si el usuario puede verlo.
     *
     * @param id        identificador
     * @param principal usuario autenticado
     * @return el incidente
     * @throws IncidentNotFoundException si no existe o no es visible
     */
    @Transactional(readOnly = true)
    public IncidentResponse findById(Long id, AccountPrincipal principal) {
        Incident incident = incidentRepository.findWithReporterById(id)
                .orElseThrow(() -> new IncidentNotFoundException(id));
        if (!canSeeAll(principal) && !incident.getReporter().getId().equals(principal.getId())) {
            throw new IncidentNotFoundException(id);
        }
        return toResponse(incident);
    }

    private boolean canSeeAll(AccountPrincipal principal) {
        return principal.getRole() == Role.AGENT || principal.getRole() == Role.ADMIN;
    }

    private IncidentResponse toResponse(Incident incident) {
        UserAccount reporter = incident.getReporter();
        UserResponse reporterResponse = new UserResponse(
                reporter.getId(), reporter.getEmail(), reporter.getDisplayName(), reporter.getRole());
        return new IncidentResponse(
                incident.getId(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getSeverity(),
                incident.getStatus(),
                reporterResponse,
                incident.getCreatedAt(),
                incident.getUpdatedAt());
    }
}
