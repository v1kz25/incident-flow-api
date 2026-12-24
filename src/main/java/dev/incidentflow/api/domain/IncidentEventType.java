package dev.incidentflow.api.domain;

/**
 * Tipos de evento de la cronología de un incidente.
 */
public enum IncidentEventType {
    CREATED,
    CONTENT_UPDATED,
    STATUS_CHANGED,
    ASSIGNMENT_CHANGED,
    COMMENT_ADDED,
    POSTMORTEM_SAVED
}
