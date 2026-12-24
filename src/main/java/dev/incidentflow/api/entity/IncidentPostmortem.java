package dev.incidentflow.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/**
 * Postmortem sencillo de un incidente resuelto.
 */
@Entity
@Table(name = "incident_postmortems")
public class IncidentPostmortem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false, unique = true)
    private Incident incident;

    @Column(name = "impact", nullable = false, length = 4000)
    private String impact;

    @Column(name = "cause", nullable = false, length = 4000)
    private String cause;

    @Column(name = "actions", nullable = false, length = 4000)
    private String actions;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserAccount author;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected IncidentPostmortem() {
        // Requerido por JPA
    }

    /**
     * Crea el postmortem inicial.
     *
     * @param incident incidente resuelto
     * @param impact   impacto
     * @param cause    causa
     * @param actions  acciones
     * @param author   autor
     * @param now      instante
     */
    public IncidentPostmortem(Incident incident,
                              String impact,
                              String cause,
                              String actions,
                              UserAccount author,
                              Instant now) {
        this.incident = incident;
        this.impact = impact;
        this.cause = cause;
        this.actions = actions;
        this.author = author;
        this.createdAt = now;
        this.updatedAt = now;
        this.version = 0L;
    }

    public Long getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public String getImpact() {
        return impact;
    }

    public String getCause() {
        return cause;
    }

    public String getActions() {
        return actions;
    }

    public UserAccount getAuthor() {
        return author;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    /**
     * Actualiza el contenido del postmortem.
     *
     * @param impact  impacto
     * @param cause   causa
     * @param actions acciones
     * @param author  último autor
     * @param now     instante
     */
    public void update(String impact, String cause, String actions, UserAccount author, Instant now) {
        this.impact = impact;
        this.cause = cause;
        this.actions = actions;
        this.author = author;
        this.updatedAt = now;
    }
}
