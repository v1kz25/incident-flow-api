package dev.incidentflow.api.service;

import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Role;
import dev.incidentflow.api.domain.Severity;
import dev.incidentflow.api.dto.DashboardResponse;
import dev.incidentflow.api.entity.Incident;
import dev.incidentflow.api.exception.InvalidQueryException;
import dev.incidentflow.api.repository.IncidentPostmortemRepository;
import dev.incidentflow.api.repository.IncidentRepository;
import dev.incidentflow.api.repository.IncidentSpecifications;
import dev.incidentflow.api.security.AccountPrincipal;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Indicadores del dashboard con el mismo alcance de visibilidad que el listado.
 */
@Service
public class DashboardService {

    private final IncidentRepository incidentRepository;
    private final IncidentPostmortemRepository postmortemRepository;

    public DashboardService(IncidentRepository incidentRepository,
                            IncidentPostmortemRepository postmortemRepository) {
        this.incidentRepository = incidentRepository;
        this.postmortemRepository = postmortemRepository;
    }

    /**
     * Calcula el resumen de incidentes visibles.
     *
     * @param principal  usuario autenticado
     * @param status     estado opcional
     * @param severity   severidad opcional
     * @param assigneeId responsable opcional
     * @param unassigned si es verdadero, solo sin responsable
     * @param teamId     equipo opcional
     * @param tagId      etiqueta opcional
     * @param query      texto libre opcional
     * @return cifras del dashboard
     */
    @Transactional(readOnly = true)
    public DashboardResponse summarize(AccountPrincipal principal,
                                       IncidentStatus status,
                                       Severity severity,
                                       Long assigneeId,
                                       boolean unassigned,
                                       Long teamId,
                                       Long tagId,
                                       String query) {
        if (unassigned && assigneeId != null) {
            throw new InvalidQueryException("No se puede filtrar a la vez por responsable y sin asignar");
        }
        Long reporterId = canSeeAll(principal) ? null : principal.getId();
        List<Incident> incidents = incidentRepository.findAll(
                IncidentSpecifications.matching(reporterId, status, severity, assigneeId, unassigned, teamId, tagId, query));
        Map<IncidentStatus, Long> statusCounts = new EnumMap<>(IncidentStatus.class);
        Map<Severity, Long> severityCounts = new EnumMap<>(Severity.class);
        for (IncidentStatus value : IncidentStatus.values()) {
            statusCounts.put(value, 0L);
        }
        for (Severity value : Severity.values()) {
            severityCounts.put(value, 0L);
        }
        long unassignedCount = 0;
        long resolved = 0;
        Set<Long> incidentIds = incidents.stream().map(Incident::getId).collect(Collectors.toSet());
        Set<Long> withPostmortemIds = postmortemRepository.findAll().stream()
                .map(postmortem -> postmortem.getIncident().getId())
                .filter(incidentIds::contains)
                .collect(Collectors.toSet());
        for (Incident incident : incidents) {
            statusCounts.merge(incident.getStatus(), 1L, Long::sum);
            severityCounts.merge(incident.getSeverity(), 1L, Long::sum);
            if (incident.getAssignee() == null) {
                unassignedCount++;
            }
            if (incident.getStatus() == IncidentStatus.RESOLVED) {
                resolved++;
            }
        }
        long withPostmortem = incidents.stream()
                .filter(incident -> incident.getStatus() == IncidentStatus.RESOLVED)
                .filter(incident -> withPostmortemIds.contains(incident.getId()))
                .count();
        return new DashboardResponse(
                incidents.size(),
                toStringKeys(statusCounts),
                toStringKeys(severityCounts),
                unassignedCount,
                withPostmortem,
                resolved - withPostmortem);
    }

    private boolean canSeeAll(AccountPrincipal principal) {
        return principal.getRole() == Role.AGENT || principal.getRole() == Role.ADMIN;
    }

    private Map<String, Long> toStringKeys(Map<? extends Enum<?>, Long> source) {
        Map<String, Long> result = new LinkedHashMap<>();
        source.forEach((key, value) -> result.put(key.name(), value));
        return result;
    }
}
