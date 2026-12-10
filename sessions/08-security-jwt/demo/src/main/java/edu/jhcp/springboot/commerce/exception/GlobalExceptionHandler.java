package edu.jhcp.springboot.commerce.exception;

import edu.jhcp.springboot.commerce.dto.ValidationProblemDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Spring aplica este advice a los controllers. No es un endpoint ni un servicio.
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(BusinessConflictException.class)
    public ProblemDetail handleConflict(BusinessConflictException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    // La clase base ya detecta esta excepción. Sobrescribimos su tratamiento,
    // sin añadir otro @ExceptionHandler que compita por el mismo tipo.
    // Spring valida el DTO al procesar @Valid y lo envia acá con BindingResult que contiene las excepciones
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        Map<String, List<String>> errors = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            // Un campo puede incumplir varias restricciones. No perdemos mensajes.
            errors.computeIfAbsent(error.getField(), key -> new ArrayList<>())
                    .add(error.getDefaultMessage());
        }
        ValidationProblemDetail body = new ValidationProblemDetail(
                problem(status, "Revisa los campos indicados en errors."), errors);
        // Pasamos por la implementación base para conservar el estado y encabezados.
        return super.handleExceptionInternal(exception, body, headers, status, request);
    }

    // Punto común para errores MVC: JSON inválido, parámetro ausente, tipo incorrecto,
    // método no soportado, etc. Conserva 405/415 y encabezados como Allow.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String detail = switch (status.value()) {
            case 400 -> "La petición contiene datos inválidos.";
            case 404 -> "No se encontró el recurso solicitado.";
            case 405 -> "El método HTTP no está permitido para esta ruta.";
            case 406 -> "El formato de respuesta solicitado no está disponible.";
            case 415 -> "El formato del cuerpo no está soportado. Envía JSON.";
            default -> status.is5xxServerError()
                    ? "No se pudo completar la operación. Intenta nuevamente."
                    : "No se pudo procesar la petición.";
        };
        if (exception instanceof HttpMessageNotReadableException) {
            detail = "El cuerpo debe contener un JSON válido con los tipos esperados.";
        } else if (exception instanceof TypeMismatchException) {
            detail = "Un parámetro de ruta o consulta tiene un tipo inválido.";
        } else if (exception instanceof MissingServletRequestParameterException) {
            detail = "Falta un parámetro de consulta obligatorio.";
        }
        ProblemDetail safeBody = problem(status, detail);
        if (status.is5xxServerError()) {
            log.error("Fallo interno. instance={}", safeBody.getInstance(), exception);
        }
        // No devolver exception.getMessage(): podría contener SQL, clases o valores recibidos.
        return super.handleExceptionInternal(exception, safeBody, headers, status, request);
    }

    // BadCredentialsException hereda de AuthenticationException y llega aquí desde el login.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException exception) {
        // Mensaje idéntico para usuario desconocido y contraseña incorrecta.
        return ResponseEntity.status(401).header("WWW-Authenticate", "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos."));
    }

    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrity(org.springframework.dao.DataIntegrityViolationException exception) {
        // La FK sigue protegiendo los datos si hay escrituras concurrentes.
        return problem(HttpStatus.CONFLICT, "La operación entra en conflicto con datos relacionados.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        ProblemDetail body = problem(HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo completar la operación. Intenta nuevamente.");
        // El cliente recibe una referencia; el detalle técnico permanece en los logs.
        log.error("Fallo inesperado. instance={}", body.getInstance(), exception);
        return body;
    }

    private ProblemDetail problem(HttpStatusCode status, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setTitle(switch (status.value()) {
            case 400 -> "Petición inválida";
            case 404 -> "Recurso no encontrado";
            case 409 -> "Conflicto de negocio";
            case 500 -> "Error interno";
            default -> body.getTitle();
        });
        // Fijamos type explícitamente para publicar el significado estándar del estado HTTP.
        body.setType(URI.create("about:blank"));
        // instance identifica esta ocurrencia; es una URN, no un enlace a un endpoint.
        body.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
        return body;
    }
}
