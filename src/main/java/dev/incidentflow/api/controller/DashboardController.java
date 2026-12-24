package dev.incidentflow.api.controller;

import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Severity;
import dev.incidentflow.api.dto.DashboardResponse;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Resumen de incidentes.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * Devuelve las cifras del dashboard.
     *
     * @param principal  usuario autenticado
     * @param status     estado opcional
     * @param severity   severidad opcional
     * @param assigneeId responsable opcional
     * @param unassigned si es verdadero, solo sin responsable
     * @param teamId     equipo opcional
     * @param tagId      etiqueta opcional
     * @param q          texto libre opcional
     * @return resumen
     */
    @GetMapping
    public ResponseEntity<DashboardResponse> summarize(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "false") boolean unassigned,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(dashboardService.summarize(
                principal, status, severity, assigneeId, unassigned, teamId, tagId, q));
    }
}
