package tn.iit.eventbooking.booking.exception;

import java.util.Map;

/**
 * Common error format of the 4 services (Session 3):
 * { "status": 404, "message": "Booking 99 not found", "errors": {} }
 * "errors" is filled only when the validation fails: field name -> message.
 */
public record ErrorResponse(int status, String message, Map<String, String> errors) {
}
