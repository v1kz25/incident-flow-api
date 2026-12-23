package dev.incidentflow.api.exception;

/**
 * Se lanza cuando no existe el recurso solicitado.
 */
public class ResourceNotFoundException extends DomainException {

    /**
     * @param message mensaje comprensible
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
