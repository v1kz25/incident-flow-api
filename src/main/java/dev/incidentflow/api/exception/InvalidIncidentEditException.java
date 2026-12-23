package dev.incidentflow.api.exception;

/**
 * Se lanza cuando la edición del incidente no está permitida por su estado.
 */
public class InvalidIncidentEditException extends DomainException {

    /**
     * @param message motivo del rechazo
     */
    public InvalidIncidentEditException(String message) {
        super(message);
    }
}
