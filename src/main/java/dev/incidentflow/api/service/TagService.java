package dev.incidentflow.api.service;

import dev.incidentflow.api.dto.CreateTagRequest;
import dev.incidentflow.api.dto.TagResponse;
import dev.incidentflow.api.entity.Tag;
import dev.incidentflow.api.exception.InvalidQueryException;
import dev.incidentflow.api.repository.TagRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Catálogo de etiquetas.
 */
@Service
public class TagService {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    /**
     * Lista las etiquetas disponibles.
     *
     * @return etiquetas ordenadas por nombre
     */
    @Transactional(readOnly = true)
    public List<TagResponse> list() {
        return tagRepository.findAllByOrderByNameAsc().stream()
                .map(tag -> new TagResponse(tag.getId(), tag.getName()))
                .toList();
    }

    /**
     * Crea una etiqueta si el nombre no existe.
     *
     * @param request datos
     * @return la etiqueta creada
     */
    @Transactional
    public TagResponse create(CreateTagRequest request) {
        String name = request.name().trim();
        if (tagRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new InvalidQueryException("Ya existe una etiqueta con ese nombre");
        }
        Tag saved = tagRepository.save(new Tag(name));
        return new TagResponse(saved.getId(), saved.getName());
    }
}
