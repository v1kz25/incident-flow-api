package dev.incidentflow.api.controller;

import dev.incidentflow.api.dto.CreateTagRequest;
import dev.incidentflow.api.dto.TagResponse;
import dev.incidentflow.api.service.TagService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catálogo de etiquetas.
 */
@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    /**
     * Lista las etiquetas.
     *
     * @return etiquetas ordenadas por nombre
     */
    @GetMapping
    public ResponseEntity<List<TagResponse>> list() {
        return ResponseEntity.ok(tagService.list());
    }

    /**
     * Crea una etiqueta.
     *
     * @param request nombre
     * @return la etiqueta creada
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<TagResponse> create(@Valid @RequestBody CreateTagRequest request) {
        TagResponse created = tagService.create(request);
        return ResponseEntity.created(URI.create("/api/tags/" + created.id())).body(created);
    }
}
