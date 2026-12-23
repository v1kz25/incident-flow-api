package dev.incidentflow.api.exception;

/**
 * Se lanza cuando la asignación del incidente no es válida.
 */
public class InvalidAssignmentException extends DomainException {

    /**
     * @param message motivo comprensible
     */
    public InvalidAssignmentException(String message) {
        super(message);
    }
}
