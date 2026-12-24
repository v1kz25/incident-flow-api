package dev.incidentflow.api.service;

import dev.incidentflow.api.domain.Role;
import dev.incidentflow.api.dto.IncidentFeedEventResponse;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.entity.IncidentEvent;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.exception.InvalidQueryException;
import dev.incidentflow.api.repository.IncidentEventRepository;
import dev.incidentflow.api.security.AccountPrincipal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Feed incremental de eventos visibles, pensado para sondeo y reconexión.
 */
@Service
public class IncidentFeedService {

    private final IncidentEventRepository eventRepository;

    public IncidentFeedService(IncidentEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    /**
     * Devuelve eventos posteriores a {@code afterId} que el usuario puede ver.
     *
     * @param principal usuario autenticado
     * @param afterId   último evento conocido
     * @param limit     máximo de eventos
     * @return eventos nuevos en orden ascendente
     */
    @Transactional(readOnly = true)
    public List<IncidentFeedEventResponse> listAfter(AccountPrincipal principal, long afterId, int limit) {
        if (afterId < 0) {
            throw new InvalidQueryException("afterId no puede ser negativo");
        }
        if (limit < 1 || limit > 100) {
            throw new InvalidQueryException("limit debe estar entre 1 y 100");
        }
        PageRequest pageable = PageRequest.of(0, limit);
        List<IncidentEvent> events = canSeeAll(principal)
                ? eventRepository.findAfterId(afterId, pageable)
                : eventRepository.findAfterIdForReporter(afterId, principal.getId(), pageable);
        List<IncidentFeedEventResponse> visible = new ArrayList<>();
        for (IncidentEvent event : events) {
            visible.add(toResponse(event));
        }
        return visible;
    }

    private boolean canSeeAll(AccountPrincipal principal) {
        return principal.getRole() == Role.AGENT || principal.getRole() == Role.ADMIN;
    }

    private IncidentFeedEventResponse toResponse(IncidentEvent event) {
        UserAccount actor = event.getActor();
        return new IncidentFeedEventResponse(
                event.getId(),
                event.getIncident().getId(),
                event.getIncident().getVersion(),
                event.getType(),
                new UserResponse(actor.getId(), actor.getEmail(), actor.getDisplayName(), actor.getRole()),
                event.getSummary(),
                event.getCreatedAt());
    }
}
