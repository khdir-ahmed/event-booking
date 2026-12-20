package tn.iit.eventbooking.user.exception;

import java.util.Map;

/**
 * The single JSON error format, identical in all four services (Session 3 handout).
 * "errors" lists each invalid field and its message on a validation error; it is empty otherwise.
 *
 * Example:
 * { "status": 400, "message": "Validation failed", "errors": { "email": "email must be a valid email address" } }
 * { "status": 404, "message": "User 5 not found", "errors": {} }
 */
public record ErrorResponse(int status, String message, Map<String, String> errors) {
}
