package dev.incidentflow.api.controller;

import dev.incidentflow.api.dto.CreateIncidentRequest;
import dev.incidentflow.api.dto.IncidentResponse;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.service.IncidentService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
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

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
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
}
