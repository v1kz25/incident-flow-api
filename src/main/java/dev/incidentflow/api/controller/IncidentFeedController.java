package dev.incidentflow.api.controller;

import dev.incidentflow.api.dto.IncidentFeedEventResponse;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.service.IncidentFeedService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sondeo incremental de eventos de incidentes.
 */
@RestController
@RequestMapping("/api/events")
public class IncidentFeedController {

    private final IncidentFeedService incidentFeedService;

    public IncidentFeedController(IncidentFeedService incidentFeedService) {
        this.incidentFeedService = incidentFeedService;
    }

    /**
     * Devuelve eventos posteriores al último identificador conocido.
     *
     * @param principal usuario autenticado
     * @param afterId   último evento visto
     * @param limit     máximo de eventos
     * @return eventos visibles
     */
    @GetMapping
    public ResponseEntity<List<IncidentFeedEventResponse>> list(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(defaultValue = "0") long afterId,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(incidentFeedService.listAfter(principal, afterId, limit));
    }
}
