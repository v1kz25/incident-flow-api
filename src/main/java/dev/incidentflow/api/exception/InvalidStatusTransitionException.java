package dev.incidentflow.api.exception;

import dev.incidentflow.api.domain.IncidentStatus;

/**
 * Se lanza cuando el cambio de estado no está permitido.
 */
public class InvalidStatusTransitionException extends DomainException {

    /**
     * @param current estado actual
     * @param next    estado solicitado
     */
    public InvalidStatusTransitionException(IncidentStatus current, IncidentStatus next) {
        super("No se puede pasar de " + current + " a " + next);
    }
}
