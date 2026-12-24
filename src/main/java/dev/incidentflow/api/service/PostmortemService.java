package dev.incidentflow.api.service;

import dev.incidentflow.api.domain.IncidentEventType;
import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.dto.PostmortemResponse;
import dev.incidentflow.api.dto.SavePostmortemRequest;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.entity.Incident;
import dev.incidentflow.api.entity.IncidentPostmortem;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.exception.IncidentNotFoundException;
import dev.incidentflow.api.exception.InvalidPostmortemException;
import dev.incidentflow.api.exception.PostmortemNotFoundException;
import dev.incidentflow.api.exception.StalePostmortemException;
import dev.incidentflow.api.repository.IncidentPostmortemRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
import dev.incidentflow.api.security.AccountPrincipal;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta y guardado de postmortems.
 */
@Service
public class PostmortemService {

    private final IncidentService incidentService;
    private final IncidentPostmortemRepository postmortemRepository;
    private final UserAccountRepository userAccountRepository;
    private final IncidentAuditService incidentAuditService;

    public PostmortemService(IncidentService incidentService,
                             IncidentPostmortemRepository postmortemRepository,
                             UserAccountRepository userAccountRepository,
                             IncidentAuditService incidentAuditService) {
        this.incidentService = incidentService;
        this.postmortemRepository = postmortemRepository;
        this.userAccountRepository = userAccountRepository;
        this.incidentAuditService = incidentAuditService;
    }

    /**
     * Obtiene el postmortem de un incidente visible.
     *
     * @param incidentId identificador
     * @param principal  usuario autenticado
     * @return el postmortem
     */
    @Transactional(readOnly = true)
    public PostmortemResponse find(Long incidentId, AccountPrincipal principal) {
        incidentService.loadVisible(incidentId, principal);
        IncidentPostmortem postmortem = postmortemRepository.findByIncidentId(incidentId)
                .orElseThrow(() -> new PostmortemNotFoundException(incidentId));
        return toResponse(postmortem);
    }

    /**
     * Crea o actualiza el postmortem de un incidente resuelto.
     *
     * @param incidentId identificador
     * @param request    datos y versión
     * @param principal  usuario autenticado
     * @return el postmortem guardado
     */
    @Transactional
    public PostmortemResponse save(Long incidentId, SavePostmortemRequest request, AccountPrincipal principal) {
        Incident incident = incidentService.loadVisible(incidentId, principal);
        if (incident.getStatus() != IncidentStatus.RESOLVED) {
            throw new InvalidPostmortemException("Solo se puede documentar el postmortem de un incidente resuelto");
        }
        UserAccount author = userAccountRepository.findById(principal.getId())
                .orElseThrow(() -> new IncidentNotFoundException(incidentId));
        Instant now = Instant.now();
        IncidentPostmortem postmortem = postmortemRepository.findByIncidentId(incidentId).orElse(null);
        if (postmortem == null) {
            if (request.version() != 0L) {
                throw new StalePostmortemException(null);
            }
            postmortem = new IncidentPostmortem(
                    incident,
                    request.impact().trim(),
                    request.cause().trim(),
                    request.actions().trim(),
                    author,
                    now);
        } else {
            if (!request.version().equals(postmortem.getVersion())) {
                throw new StalePostmortemException(toResponse(postmortem));
            }
            postmortem.update(
                    request.impact().trim(),
                    request.cause().trim(),
                    request.actions().trim(),
                    author,
                    now);
        }
        IncidentPostmortem saved = postmortemRepository.saveAndFlush(postmortem);
        incidentAuditService.record(incident, author, IncidentEventType.POSTMORTEM_SAVED,
                "Postmortem guardado", null, now);
        return toResponse(saved);
    }

    private PostmortemResponse toResponse(IncidentPostmortem postmortem) {
        UserAccount author = postmortem.getAuthor();
        return new PostmortemResponse(
                postmortem.getId(),
                postmortem.getIncident().getId(),
                postmortem.getImpact(),
                postmortem.getCause(),
                postmortem.getActions(),
                new UserResponse(author.getId(), author.getEmail(), author.getDisplayName(), author.getRole()),
                postmortem.getCreatedAt(),
                postmortem.getUpdatedAt(),
                postmortem.getVersion());
    }
}
