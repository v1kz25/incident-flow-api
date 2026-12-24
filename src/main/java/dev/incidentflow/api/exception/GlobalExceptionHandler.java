package dev.incidentflow.api.exception;

import dev.incidentflow.api.dto.ConflictResponse;
import dev.incidentflow.api.dto.ErrorResponse;
import dev.incidentflow.api.dto.PostmortemConflictResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduce las excepciones de la aplicación a respuestas HTTP.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Credenciales inválidas.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 401
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex,
                                                                  HttpServletRequest request) {
        LOG.warn("Inicio de sesión rechazado en {}", request.getRequestURI());
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    /**
     * Recurso no encontrado.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 404
     */
    @ExceptionHandler(IncidentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(IncidentNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /**
     * Postmortem aún no documentado.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 404
     */
    @ExceptionHandler(PostmortemNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePostmortemNotFound(PostmortemNotFoundException ex,
                                                                  HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /**
     * Postmortem no permitido por el estado del incidente.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(InvalidPostmortemException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPostmortem(InvalidPostmortemException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Edición desactualizada del postmortem.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 409
     */
    @ExceptionHandler(StalePostmortemException.class)
    public ResponseEntity<?> handleStalePostmortem(StalePostmortemException ex, HttpServletRequest request) {
        if (ex.getCurrent() == null) {
            return build(HttpStatus.CONFLICT, ex.getMessage(), request);
        }
        PostmortemConflictResponse body = new PostmortemConflictResponse(
                Instant.now(),
                HttpStatus.CONFLICT.value(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                ex.getMessage(),
                request.getRequestURI(),
                ex.getCurrent());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * Recurso de directorio no encontrado.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex,
                                                                HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /**
     * Transición de estado no permitida.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTransition(InvalidStatusTransitionException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Asignación inválida.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(InvalidAssignmentException.class)
    public ResponseEntity<ErrorResponse> handleInvalidAssignment(InvalidAssignmentException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Parámetros de consulta inválidos.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(InvalidQueryException.class)
    public ResponseEntity<ErrorResponse> handleInvalidQuery(InvalidQueryException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Parámetro de ruta o consulta con un tipo incorrecto.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "El parámetro " + ex.getName() + " no es válido", request);
    }

    /**
     * Edición no permitida por el estado del incidente.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(InvalidIncidentEditException.class)
    public ResponseEntity<ErrorResponse> handleInvalidEdit(InvalidIncidentEditException ex,
                                                           HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Edición desactualizada: el cliente puede recargar el incidente actual.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 409 con el estado actual
     */
    @ExceptionHandler(StaleIncidentException.class)
    public ResponseEntity<ConflictResponse> handleStale(StaleIncidentException ex, HttpServletRequest request) {
        ConflictResponse body = new ConflictResponse(
                Instant.now(),
                HttpStatus.CONFLICT.value(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                ex.getMessage(),
                request.getRequestURI(),
                ex.getCurrent());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * Carrera detectada por el bloqueo optimista de JPA.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 409
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException ex,
                                                              HttpServletRequest request) {
        return build(HttpStatus.CONFLICT,
                "El incidente cambió desde la última lectura. Recarga los datos e inténtalo de nuevo.",
                request);
    }

    /**
     * Acceso denegado por rol.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 403
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta operación", request);
    }

    /**
     * Errores de validación de Bean Validation.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, message, request);
    }

    /**
     * Cuerpo JSON ilegible o enumerado desconocido.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex,
                                                          HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "La petición no tiene un formato válido", request);
    }

    /**
     * Red de seguridad para errores no previstos.
     *
     * @param ex      excepción capturada
     * @param request petición en curso
     * @return respuesta 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        LOG.error("Error no controlado en {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Ha ocurrido un error interno", request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request) {
        ErrorResponse body = new ErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
