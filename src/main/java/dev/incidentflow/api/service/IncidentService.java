package dev.incidentflow.api.service;

import dev.incidentflow.api.domain.IncidentEventType;
import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Role;
import dev.incidentflow.api.domain.Severity;
import dev.incidentflow.api.dto.AssignIncidentRequest;
import dev.incidentflow.api.dto.CreateIncidentRequest;
import dev.incidentflow.api.dto.IncidentResponse;
import dev.incidentflow.api.dto.PageResponse;
import dev.incidentflow.api.dto.TagResponse;
import dev.incidentflow.api.dto.TeamResponse;
import dev.incidentflow.api.dto.UpdateIncidentRequest;
import dev.incidentflow.api.dto.UpdateIncidentStatusRequest;
import dev.incidentflow.api.dto.UpdateIncidentTagsRequest;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.entity.Incident;
import dev.incidentflow.api.entity.Tag;
import dev.incidentflow.api.entity.Team;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.exception.IncidentNotFoundException;
import dev.incidentflow.api.exception.InvalidAssignmentException;
import dev.incidentflow.api.exception.InvalidIncidentEditException;
import dev.incidentflow.api.exception.InvalidQueryException;
import dev.incidentflow.api.exception.InvalidStatusTransitionException;
import dev.incidentflow.api.exception.ResourceNotFoundException;
import dev.incidentflow.api.exception.StaleIncidentException;
import dev.incidentflow.api.repository.IncidentRepository;
import dev.incidentflow.api.repository.IncidentSpecifications;
import dev.incidentflow.api.repository.TagRepository;
import dev.incidentflow.api.repository.TeamRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
import dev.incidentflow.api.security.AccountPrincipal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Alta y consulta de incidentes con control de visibilidad por rol.
 */
@Service
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final UserAccountRepository userAccountRepository;
    private final TeamRepository teamRepository;
    private final TagRepository tagRepository;
    private final IncidentAuditService incidentAuditService;

    public IncidentService(IncidentRepository incidentRepository,
                           UserAccountRepository userAccountRepository,
                           TeamRepository teamRepository,
                           TagRepository tagRepository,
                           @Lazy IncidentAuditService incidentAuditService) {
        this.incidentRepository = incidentRepository;
        this.userAccountRepository = userAccountRepository;
        this.teamRepository = teamRepository;
        this.tagRepository = tagRepository;
        this.incidentAuditService = incidentAuditService;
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
        Incident saved = incidentRepository.save(incident);
        incidentAuditService.record(saved, reporter, IncidentEventType.CREATED,
                "Incidente creado", null, saved.getCreatedAt());
        return toResponse(saved);
    }

    /**
     * Lista los incidentes visibles con filtros y paginación.
     *
     * @param principal  usuario autenticado
     * @param status     estado opcional
     * @param severity   severidad opcional
     * @param assigneeId responsable opcional
     * @param unassigned si es verdadero, solo sin responsable
     * @param teamId     equipo opcional
     * @param tagId      etiqueta opcional
     * @param query      texto libre opcional
     * @param page       índice de página
     * @param size       tamaño de página
     * @return página de incidentes
     */
    @Transactional(readOnly = true)
    public PageResponse<IncidentResponse> list(AccountPrincipal principal,
                                               IncidentStatus status,
                                               Severity severity,
                                               Long assigneeId,
                                               boolean unassigned,
                                               Long teamId,
                                               Long tagId,
                                               String query,
                                               int page,
                                               int size) {
        if (page < 0) {
            throw new InvalidQueryException("La página no puede ser negativa");
        }
        if (size < 1 || size > 100) {
            throw new InvalidQueryException("El tamaño de página debe estar entre 1 y 100");
        }
        if (unassigned && assigneeId != null) {
            throw new InvalidQueryException("No se puede filtrar a la vez por responsable y sin asignar");
        }
        Long reporterId = canSeeAll(principal) ? null : principal.getId();
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Incident> result = incidentRepository.findAll(
                IncidentSpecifications.matching(reporterId, status, severity, assigneeId, unassigned, teamId, tagId, query),
                pageable);
        List<IncidentResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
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

    /**
     * Edita el contenido si el usuario puede verlo y la versión coincide.
     *
     * @param id        identificador
     * @param request   datos y versión leída
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @Transactional
    public IncidentResponse update(Long id, UpdateIncidentRequest request, AccountPrincipal principal) {
        Incident incident = loadVisible(id, principal);
        requireCurrentVersion(incident, request.version());
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new InvalidIncidentEditException("No se puede editar un incidente resuelto");
        }
        Instant now = Instant.now();
        incident.updateDetails(
                request.title().trim(),
                request.description().trim(),
                request.severity(),
                now);
        IncidentResponse response = persist(incident);
        recordActorEvent(incident, principal, IncidentEventType.CONTENT_UPDATED,
                "Contenido actualizado", now);
        return response;
    }

    /**
     * Cambia el estado si la transición está permitida.
     *
     * @param id        identificador
     * @param request   nuevo estado
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @Transactional
    public IncidentResponse updateStatus(Long id, UpdateIncidentStatusRequest request, AccountPrincipal principal) {
        Incident incident = loadVisible(id, principal);
        requireCurrentVersion(incident, request.version());
        IncidentStatus next = request.status();
        if (!isAllowedTransition(incident.getStatus(), next)) {
            throw new InvalidStatusTransitionException(incident.getStatus(), next);
        }
        IncidentStatus previous = incident.getStatus();
        Instant now = Instant.now();
        incident.changeStatus(next, now);
        IncidentResponse response = persist(incident);
        recordActorEvent(incident, principal, IncidentEventType.STATUS_CHANGED,
                "Estado cambiado de " + previous + " a " + next, now);
        return response;
    }

    /**
     * Asigna responsable y equipo.
     *
     * @param id        identificador
     * @param request   asignación
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @Transactional
    public IncidentResponse assign(Long id, AssignIncidentRequest request, AccountPrincipal principal) {
        Incident incident = loadVisible(id, principal);
        requireCurrentVersion(incident, request.version());
        UserAccount assignee = resolveAssignee(request.assigneeId());
        Team team = resolveTeam(request.teamId(), assignee);
        Instant now = Instant.now();
        incident.assign(assignee, team, now);
        IncidentResponse response = persist(incident);
        String assigneeLabel = assignee == null ? "sin responsable" : assignee.getDisplayName();
        String teamLabel = team == null ? "sin equipo" : team.getName();
        recordActorEvent(incident, principal, IncidentEventType.ASSIGNMENT_CHANGED,
                "Asignación actualizada: " + assigneeLabel + ", " + teamLabel, now);
        return response;
    }

    /**
     * Sustituye las etiquetas si la versión coincide.
     *
     * @param id        identificador
     * @param request   etiquetas y versión
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @Transactional
    public IncidentResponse replaceTags(Long id, UpdateIncidentTagsRequest request, AccountPrincipal principal) {
        Incident incident = loadVisible(id, principal);
        requireCurrentVersion(incident, request.version());
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new InvalidIncidentEditException("No se puede editar un incidente resuelto");
        }
        Set<Tag> tags = new HashSet<>();
        for (Long tagId : request.tagIds()) {
            if (tagId == null) {
                throw new InvalidQueryException("El identificador de etiqueta no puede ser nulo");
            }
            Tag tag = tagRepository.findById(tagId)
                    .orElseThrow(() -> new ResourceNotFoundException("No existe la etiqueta con id " + tagId));
            tags.add(tag);
        }
        Instant now = Instant.now();
        incident.replaceTags(tags, now);
        IncidentResponse response = persist(incident);
        recordActorEvent(incident, principal, IncidentEventType.CONTENT_UPDATED,
                "Etiquetas actualizadas", now);
        return response;
    }

    /**
     * Carga un incidente si el usuario puede verlo.
     *
     * @param id        identificador
     * @param principal usuario autenticado
     * @return el incidente
     */
    @Transactional(readOnly = true)
    public Incident loadVisible(Long id, AccountPrincipal principal) {
        Incident incident = incidentRepository.findWithReporterById(id)
                .orElseThrow(() -> new IncidentNotFoundException(id));
        if (!canSeeAll(principal) && !incident.getReporter().getId().equals(principal.getId())) {
            throw new IncidentNotFoundException(id);
        }
        return incident;
    }

    private void requireCurrentVersion(Incident incident, Long version) {
        if (version == null || !version.equals(incident.getVersion())) {
            throw new StaleIncidentException(toResponse(incident));
        }
    }

    private IncidentResponse persist(Incident incident) {
        return toResponse(incidentRepository.saveAndFlush(incident));
    }

    private void recordActorEvent(Incident incident,
                                  AccountPrincipal principal,
                                  IncidentEventType type,
                                  String summary,
                                  Instant now) {
        UserAccount actor = userAccountRepository.findById(principal.getId())
                .orElseThrow(() -> new IncidentNotFoundException(incident.getId()));
        incidentAuditService.record(incident, actor, type, summary, null, now);
    }

    private boolean isAllowedTransition(IncidentStatus current, IncidentStatus next) {
        return switch (current) {
            case OPEN -> next == IncidentStatus.INVESTIGATING;
            case INVESTIGATING -> next == IncidentStatus.RESOLVED;
            case RESOLVED -> false;
        };
    }

    private UserAccount resolveAssignee(Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        UserAccount assignee = userAccountRepository.findWithTeamById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el usuario con id " + assigneeId));
        if (!assignee.isActive()) {
            throw new InvalidAssignmentException("No se puede asignar un usuario inactivo");
        }
        if (assignee.getRole() == Role.REQUESTER) {
            throw new InvalidAssignmentException("Solo se puede asignar a un agente o administrador");
        }
        return assignee;
    }

    private Team resolveTeam(Long teamId, UserAccount assignee) {
        if (teamId != null) {
            return teamRepository.findById(teamId)
                    .orElseThrow(() -> new ResourceNotFoundException("No existe el equipo con id " + teamId));
        }
        if (assignee != null) {
            return assignee.getTeam();
        }
        return null;
    }

    private boolean canSeeAll(AccountPrincipal principal) {
        return principal.getRole() == Role.AGENT || principal.getRole() == Role.ADMIN;
    }

    private IncidentResponse toResponse(Incident incident) {
        UserAccount reporter = incident.getReporter();
        UserResponse reporterResponse = toUserResponse(reporter);
        UserResponse assigneeResponse = incident.getAssignee() == null ? null : toUserResponse(incident.getAssignee());
        TeamResponse teamResponse = incident.getTeam() == null
                ? null
                : new TeamResponse(incident.getTeam().getId(), incident.getTeam().getName());
        List<TagResponse> tags = incident.getTags().stream()
                .sorted(Comparator.comparing(Tag::getName, String.CASE_INSENSITIVE_ORDER))
                .map(tag -> new TagResponse(tag.getId(), tag.getName()))
                .toList();
        return new IncidentResponse(
                incident.getId(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getSeverity(),
                incident.getStatus(),
                reporterResponse,
                assigneeResponse,
                teamResponse,
                tags,
                incident.getCreatedAt(),
                incident.getUpdatedAt(),
                incident.getVersion());
    }

    private UserResponse toUserResponse(UserAccount user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }
}
