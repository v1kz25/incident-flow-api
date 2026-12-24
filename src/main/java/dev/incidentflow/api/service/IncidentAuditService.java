package dev.incidentflow.api.service;

import dev.incidentflow.api.domain.IncidentEventType;
import dev.incidentflow.api.dto.CommentResponse;
import dev.incidentflow.api.dto.CreateCommentRequest;
import dev.incidentflow.api.dto.TimelineEventResponse;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.entity.Incident;
import dev.incidentflow.api.entity.IncidentComment;
import dev.incidentflow.api.entity.IncidentEvent;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.exception.IncidentNotFoundException;
import dev.incidentflow.api.repository.IncidentCommentRepository;
import dev.incidentflow.api.repository.IncidentEventRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
import dev.incidentflow.api.security.AccountPrincipal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comentarios y cronología de auditoría de incidentes.
 */
@Service
public class IncidentAuditService {

    private final IncidentService incidentService;
    private final IncidentCommentRepository commentRepository;
    private final IncidentEventRepository eventRepository;
    private final UserAccountRepository userAccountRepository;

    public IncidentAuditService(IncidentService incidentService,
                                IncidentCommentRepository commentRepository,
                                IncidentEventRepository eventRepository,
                                UserAccountRepository userAccountRepository) {
        this.incidentService = incidentService;
        this.commentRepository = commentRepository;
        this.eventRepository = eventRepository;
        this.userAccountRepository = userAccountRepository;
    }

    /**
     * Publica un comentario si el usuario puede ver el incidente.
     *
     * @param incidentId identificador
     * @param request    texto
     * @param principal  usuario autenticado
     * @return el comentario creado
     */
    @Transactional
    public CommentResponse addComment(Long incidentId, CreateCommentRequest request, AccountPrincipal principal) {
        Incident incident = incidentService.loadVisible(incidentId, principal);
        UserAccount author = userAccountRepository.findById(principal.getId())
                .orElseThrow(() -> new IncidentNotFoundException(incidentId));
        Instant now = Instant.now();
        IncidentComment comment = commentRepository.save(new IncidentComment(
                incident, author, request.body().trim(), now));
        record(incident, author, IncidentEventType.COMMENT_ADDED,
                "Comentario añadido", comment, now);
        return toCommentResponse(comment);
    }

    /**
     * Lista los comentarios visibles de un incidente.
     *
     * @param incidentId identificador
     * @param principal  usuario autenticado
     * @return comentarios en orden cronológico
     */
    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long incidentId, AccountPrincipal principal) {
        incidentService.loadVisible(incidentId, principal);
        return commentRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId).stream()
                .map(this::toCommentResponse)
                .toList();
    }

    /**
     * Lista la cronología visible de un incidente.
     *
     * @param incidentId identificador
     * @param principal  usuario autenticado
     * @return eventos del más antiguo al más reciente
     */
    @Transactional(readOnly = true)
    public List<TimelineEventResponse> timeline(Long incidentId, AccountPrincipal principal) {
        incidentService.loadVisible(incidentId, principal);
        return eventRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId).stream()
                .map(this::toTimelineResponse)
                .toList();
    }

    /**
     * Registra un evento de auditoría.
     *
     * @param incident incidente
     * @param actor    usuario
     * @param type     tipo
     * @param summary  descripción
     * @param comment  comentario asociado, si aplica
     * @param now      instante
     */
    @Transactional
    public void record(Incident incident,
                       UserAccount actor,
                       IncidentEventType type,
                       String summary,
                       IncidentComment comment,
                       Instant now) {
        eventRepository.save(new IncidentEvent(incident, actor, type, summary, comment, now));
    }

    private CommentResponse toCommentResponse(IncidentComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getIncident().getId(),
                comment.getBody(),
                toUserResponse(comment.getAuthor()),
                comment.getCreatedAt());
    }

    private TimelineEventResponse toTimelineResponse(IncidentEvent event) {
        Long commentId = event.getComment() == null ? null : event.getComment().getId();
        return new TimelineEventResponse(
                event.getId(),
                event.getType(),
                toUserResponse(event.getActor()),
                event.getSummary(),
                commentId,
                event.getCreatedAt());
    }

    private UserResponse toUserResponse(UserAccount user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }
}
