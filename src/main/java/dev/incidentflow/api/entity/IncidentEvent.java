package dev.incidentflow.api.entity;

import dev.incidentflow.api.domain.IncidentEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Entrada de la cronología de auditoría de un incidente.
 */
@Entity
@Table(name = "incident_events")
public class IncidentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private UserAccount actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private IncidentEventType type;

    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id")
    private IncidentComment comment;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected IncidentEvent() {
        // Requerido por JPA
    }

    /**
     * Registra un evento de auditoría.
     *
     * @param incident incidente afectado
     * @param actor    usuario que realizó la acción
     * @param type     tipo de evento
     * @param summary  descripción breve
     * @param comment  comentario asociado, si aplica
     * @param now      instante del evento
     */
    public IncidentEvent(Incident incident,
                         UserAccount actor,
                         IncidentEventType type,
                         String summary,
                         IncidentComment comment,
                         Instant now) {
        this.incident = incident;
        this.actor = actor;
        this.type = type;
        this.summary = summary;
        this.comment = comment;
        this.createdAt = now;
    }

    public Long getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public UserAccount getActor() {
        return actor;
    }

    public IncidentEventType getType() {
        return type;
    }

    public String getSummary() {
        return summary;
    }

    public IncidentComment getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
