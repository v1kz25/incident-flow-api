package dev.incidentflow.api.exception;

/**
 * Se lanza cuando no existe el incidente solicitado o el usuario no puede verlo.
 */
public class IncidentNotFoundException extends DomainException {

    /**
     * @param incidentId identificador buscado
     */
    public IncidentNotFoundException(Long incidentId) {
        super("No existe el incidente con id " + incidentId);
    }
}
