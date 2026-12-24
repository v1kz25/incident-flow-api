package dev.incidentflow.api.entity;

import dev.incidentflow.api.domain.IncidentStatus;
import dev.incidentflow.api.domain.Severity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Incidente reportado por un usuario.
 */
@Entity
@Table(name = "incidents")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "description", nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IncidentStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private UserAccount reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private UserAccount assignee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "incident_tags",
            joinColumns = @JoinColumn(name = "incident_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new HashSet<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected Incident() {
        // Requerido por JPA
    }

    /**
     * Crea un incidente en estado OPEN.
     *
     * @param title       título breve
     * @param description detalle del incidente
     * @param severity    severidad
     * @param reporter    usuario que lo crea
     * @param now         instante de creación
     */
    public Incident(String title, String description, Severity severity, UserAccount reporter, Instant now) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.status = IncidentStatus.OPEN;
        this.reporter = reporter;
        this.createdAt = now;
        this.updatedAt = now;
        this.version = 0L;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Severity getSeverity() {
        return severity;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public UserAccount getReporter() {
        return reporter;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public UserAccount getAssignee() {
        return assignee;
    }

    public Team getTeam() {
        return team;
    }

    public Long getVersion() {
        return version;
    }

    public Set<Tag> getTags() {
        return tags;
    }

    /**
     * Actualiza título, descripción y severidad.
     *
     * @param title       título breve
     * @param description detalle
     * @param severity    severidad
     * @param now         instante de la edición
     */
    public void updateDetails(String title, String description, Severity severity, Instant now) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.updatedAt = now;
    }

    /**
     * Cambia el estado y actualiza la marca temporal.
     *
     * @param status nuevo estado
     * @param now    instante del cambio
     */
    public void changeStatus(IncidentStatus status, Instant now) {
        this.status = status;
        this.updatedAt = now;
    }

    /**
     * Asigna responsable y equipo.
     *
     * @param assignee responsable, o {@code null} para dejarlo sin asignar
     * @param team     equipo, o {@code null} para dejarlo sin equipo
     * @param now      instante de la asignación
     */
    public void assign(UserAccount assignee, Team team, Instant now) {
        this.assignee = assignee;
        this.team = team;
        this.updatedAt = now;
    }

    /**
     * Sustituye las etiquetas y actualiza la marca temporal.
     *
     * @param tags nuevas etiquetas
     * @param now  instante del cambio
     */
    public void replaceTags(Set<Tag> tags, Instant now) {
        this.tags.clear();
        this.tags.addAll(tags);
        this.updatedAt = now;
    }
}
