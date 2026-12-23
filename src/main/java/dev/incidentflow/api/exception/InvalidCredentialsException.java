package dev.incidentflow.api.exception;

/**
 * Se lanza cuando el correo o la contraseña no son válidos.
 */
public class InvalidCredentialsException extends DomainException {

    /**
     * Crea el error de autenticación sin revelar cuál de los dos campos falló.
     */
    public InvalidCredentialsException() {
        super("Correo o contraseña incorrectos");
    }
}
