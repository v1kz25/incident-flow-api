package dev.incidentflow.api.exception;

import dev.incidentflow.api.dto.PostmortemResponse;

/**
 * La versión del postmortem no coincide con la almacenada.
 */
public class StalePostmortemException extends DomainException {

    private final PostmortemResponse current;

    /**
     * @param current postmortem actual
     */
    public StalePostmortemException(PostmortemResponse current) {
        super("El postmortem cambió desde la última lectura. Recarga los datos e inténtalo de nuevo.");
        this.current = current;
    }

    public PostmortemResponse getCurrent() {
        return current;
    }
}
