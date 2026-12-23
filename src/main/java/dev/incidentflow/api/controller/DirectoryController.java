package dev.incidentflow.api.controller;

import dev.incidentflow.api.dto.TeamResponse;
import dev.incidentflow.api.dto.UserDetailResponse;
import dev.incidentflow.api.service.DirectoryService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de usuarios y equipos.
 */
@RestController
@RequestMapping("/api")
public class DirectoryController {

    private final DirectoryService directoryService;

    public DirectoryController(DirectoryService directoryService) {
        this.directoryService = directoryService;
    }

    /**
     * Lista los usuarios para asignar incidentes.
     *
     * @return usuarios y su equipo
     */
    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<List<UserDetailResponse>> listUsers() {
        return ResponseEntity.ok(directoryService.listUsers());
    }

    /**
     * Lista los equipos.
     *
     * @return equipos disponibles
     */
    @GetMapping("/teams")
    public ResponseEntity<List<TeamResponse>> listTeams() {
        return ResponseEntity.ok(directoryService.listTeams());
    }
}
