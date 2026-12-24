package dev.incidentflow.api.controller;

import dev.incidentflow.api.dto.AssignIncidentRequest;
import dev.incidentflow.api.dto.CommentResponse;
import dev.incidentflow.api.dto.CreateCommentRequest;
import dev.incidentflow.api.dto.CreateIncidentRequest;
import dev.incidentflow.api.dto.IncidentResponse;
import dev.incidentflow.api.dto.TimelineEventResponse;
import dev.incidentflow.api.dto.UpdateIncidentRequest;
import dev.incidentflow.api.dto.UpdateIncidentStatusRequest;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.service.IncidentAuditService;
import dev.incidentflow.api.service.IncidentService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de incidentes.
 */
@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;
    private final IncidentAuditService incidentAuditService;

    public IncidentController(IncidentService incidentService, IncidentAuditService incidentAuditService) {
        this.incidentService = incidentService;
        this.incidentAuditService = incidentAuditService;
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
     * Lista los incidentes visibles para el usuario autenticado.
     *
     * @param principal usuario autenticado
     * @return listado de incidentes
     */
    @GetMapping
    public ResponseEntity<List<IncidentResponse>> list(@AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(incidentService.list(principal));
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
}
