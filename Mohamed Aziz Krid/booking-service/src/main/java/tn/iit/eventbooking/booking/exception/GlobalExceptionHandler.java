package tn.iit.eventbooking.booking.exception;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns every exception into an ErrorResponse. The parent class already knows the status of the
 * Spring MVC errors (bad JSON, wrong parameter type, unknown URL...); we only change their body.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BookingNotFoundException.class)
    public ResponseEntity<Object> handleNotFound(BookingNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(BookingAlreadyCancelledException.class)
    public ResponseEntity<Object> handleAlreadyCancelled(BookingAlreadyCancelledException e) {
        return build(HttpStatus.CONFLICT, e.getMessage());
    }

    /** user-service or event-service answered 404. */
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Object> handleFeignNotFound(FeignException.NotFound e) {
        String message = serviceName(e).equals("user-service") ? "User not found" : "Event not found";
        return build(HttpStatus.NOT_FOUND, message);
    }

    /** event-service answered 409. */
    @ExceptionHandler(FeignException.Conflict.class)
    public ResponseEntity<Object> handleFeignConflict(FeignException.Conflict e) {
        return build(HttpStatus.CONFLICT, "Not enough seats available");
    }

    /** Service stopped, timeout, or any other error from a called service. */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Object> handleFeignUnavailable(FeignException e) {
        log.warn("Call to {} failed: {}", serviceName(e), e.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, serviceName(e) + " is unavailable");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
    }

    /** @Valid failed: "errors" contains each invalid field and its message. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(new ErrorResponse(400, "Validation failed", errors));
    }

    /** All the other Spring MVC errors. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        String message = status.getReasonPhrase();
        if (e instanceof HttpMessageNotReadableException) {
            message = "Malformed JSON request";
        } else if (e instanceof MissingServletRequestParameterException missing) {
            message = "Parameter '" + missing.getParameterName() + "' is required";
        } else if (e instanceof MethodArgumentTypeMismatchException mismatch) {
            message = "Invalid value for '" + mismatch.getName() + "'";
        }
        return build(status, message);
    }

    private static ResponseEntity<Object> build(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), message, Map.of()));
    }

    /** The name written in @FeignClient. */
    private static String serviceName(FeignException e) {
        return e.request().requestTemplate().feignTarget().name();
    }
}
