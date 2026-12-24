package dev.incidentflow.api.exception;

/**
 * El incidente visible aún no tiene postmortem.
 */
public class PostmortemNotFoundException extends DomainException {

    /**
     * @param incidentId identificador del incidente
     */
    public PostmortemNotFoundException(Long incidentId) {
        super("Este incidente aún no tiene postmortem: " + incidentId);
    }
}
