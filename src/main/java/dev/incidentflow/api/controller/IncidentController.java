package dev.incidentflow.api.controller;

import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Severity;
import dev.incidentflow.api.dto.AssignIncidentRequest;
import dev.incidentflow.api.dto.CommentResponse;
import dev.incidentflow.api.dto.CreateCommentRequest;
import dev.incidentflow.api.dto.CreateIncidentRequest;
import dev.incidentflow.api.dto.IncidentResponse;
import dev.incidentflow.api.dto.PageResponse;
import dev.incidentflow.api.dto.PostmortemResponse;
import dev.incidentflow.api.dto.SavePostmortemRequest;
import dev.incidentflow.api.dto.TimelineEventResponse;
import dev.incidentflow.api.dto.UpdateIncidentRequest;
import dev.incidentflow.api.dto.UpdateIncidentStatusRequest;
import dev.incidentflow.api.dto.UpdateIncidentTagsRequest;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.service.IncidentAuditService;
import dev.incidentflow.api.service.IncidentService;
import dev.incidentflow.api.service.PostmortemService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de incidentes.
 */
@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;
    private final IncidentAuditService incidentAuditService;
    private final PostmortemService postmortemService;

    public IncidentController(IncidentService incidentService,
                              IncidentAuditService incidentAuditService,
                              PostmortemService postmortemService) {
        this.incidentService = incidentService;
        this.incidentAuditService = incidentAuditService;
        this.postmortemService = postmortemService;
    }

    /**
     * Crea un incidente OPEN.
     *
     * @param request   datos de alta
     * @param principal usuario autenticado
     * @return el incidente creado
     */
    @PostMapping
    public ResponseEntity<IncidentResponse> create(@Valid @RequestBody CreateIncidentRequest request,
                                                   @AuthenticationPrincipal AccountPrincipal principal) {
        IncidentResponse created = incidentService.create(request, principal);
        return ResponseEntity.created(URI.create("/api/incidents/" + created.id())).body(created);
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
     * @param q          texto libre opcional
     * @param page       índice de página
     * @param size       tamaño de página
     * @return página de incidentes
     */
    @GetMapping
    public ResponseEntity<PageResponse<IncidentResponse>> list(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "false") boolean unassigned,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(incidentService.list(
                principal, status, severity, assigneeId, unassigned, teamId, tagId, q, page, size));
    }

    /**
     * Obtiene un incidente por identificador.
     *
     * @param id        identificador
     * @param principal usuario autenticado
     * @return el incidente
     */
    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> findById(@PathVariable Long id,
                                                     @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentService.findById(id, principal));
    }

    /**
     * Edita título, descripción y severidad si la versión coincide.
     *
     * @param id        identificador
     * @param request   datos y versión leída
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @PatchMapping("/{id}")
    public ResponseEntity<IncidentResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateIncidentRequest request,
                                                   @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentService.update(id, request, principal));
    }

    /**
     * Cambia el estado de un incidente.
     *
     * @param id        identificador
     * @param request   nuevo estado
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<IncidentResponse> updateStatus(@PathVariable Long id,
                                                         @Valid @RequestBody UpdateIncidentStatusRequest request,
                                                         @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentService.updateStatus(id, request, principal));
    }

    /**
     * Asigna responsable y equipo.
     *
     * @param id        identificador
     * @param request   asignación
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @PatchMapping("/{id}/assignment")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<IncidentResponse> assign(@PathVariable Long id,
                                                   @Valid @RequestBody AssignIncidentRequest request,
                                                   @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentService.assign(id, request, principal));
    }

    /**
     * Sustituye las etiquetas de un incidente.
     *
     * @param id        identificador
     * @param request   etiquetas y versión
     * @param principal usuario autenticado
     * @return el incidente actualizado
     */
    @PatchMapping("/{id}/tags")
    public ResponseEntity<IncidentResponse> replaceTags(@PathVariable Long id,
                                                        @Valid @RequestBody UpdateIncidentTagsRequest request,
                                                        @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentService.replaceTags(id, request, principal));
    }

    /**
     * Publica un comentario en un incidente visible.
     *
     * @param id        identificador
     * @param request   texto
     * @param principal usuario autenticado
     * @return el comentario creado
     */
    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentResponse> addComment(@PathVariable Long id,
                                                      @Valid @RequestBody CreateCommentRequest request,
                                                      @AuthenticationPrincipal AccountPrincipal principal) {
        CommentResponse created = incidentAuditService.addComment(id, request, principal);
        return ResponseEntity.created(URI.create("/api/incidents/" + id + "/comments/" + created.id())).body(created);
    }

    /**
     * Lista los comentarios de un incidente visible.
     *
     * @param id        identificador
     * @param principal usuario autenticado
     * @return comentarios en orden cronológico
     */
    @GetMapping("/{id}/comments")
    public ResponseEntity<List<CommentResponse>> listComments(@PathVariable Long id,
                                                              @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentAuditService.listComments(id, principal));
    }

    /**
     * Devuelve la cronología de auditoría de un incidente visible.
     *
     * @param id        identificador
     * @param principal usuario autenticado
     * @return eventos del más antiguo al más reciente
     */
    @GetMapping("/{id}/timeline")
    public ResponseEntity<List<TimelineEventResponse>> timeline(@PathVariable Long id,
                                                                @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentAuditService.timeline(id, principal));
    }

    /**
     * Consulta el postmortem de un incidente visible.
     *
     * @param id        identificador
     * @param principal usuario autenticado
     * @return el postmortem
     */
    @GetMapping("/{id}/postmortem")
    public ResponseEntity<PostmortemResponse> getPostmortem(@PathVariable Long id,
                                                            @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(postmortemService.find(id, principal));
    }

    /**
     * Guarda el postmortem de un incidente resuelto.
     *
     * @param id        identificador
     * @param request   datos y versión
     * @param principal usuario autenticado
     * @return el postmortem guardado
     */
    @PutMapping("/{id}/postmortem")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<PostmortemResponse> savePostmortem(@PathVariable Long id,
                                                             @Valid @RequestBody SavePostmortemRequest request,
                                                             @AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(postmortemService.save(id, request, principal));
    }
}
