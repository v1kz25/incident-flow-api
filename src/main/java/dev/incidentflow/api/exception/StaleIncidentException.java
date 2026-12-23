package dev.incidentflow.api.exception;

import dev.incidentflow.api.dto.IncidentResponse;

/**
 * Se lanza cuando el cliente envía una versión desactualizada del incidente.
 */
public class StaleIncidentException extends DomainException {

    private final IncidentResponse current;

    /**
     * @param current estado actual del incidente
     */
    public StaleIncidentException(IncidentResponse current) {
        super("El incidente cambió desde la última lectura. Recarga los datos e inténtalo de nuevo.");
        this.current = current;
    }

    public IncidentResponse getCurrent() {
        return current;
    }
}
