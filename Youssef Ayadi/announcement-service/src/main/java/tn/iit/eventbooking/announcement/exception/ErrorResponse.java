package tn.iit.eventbooking.announcement.exception;

import java.util.HashMap;
import java.util.Map;

// Common error format of the 4 services (Session 3):
// { "status": 404, "message": "Announcement 99 not found", "errors": {} }
public class ErrorResponse {

    private int status;
    private String message;
    private Map<String, String> errors = new HashMap<>();

    public ErrorResponse(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
