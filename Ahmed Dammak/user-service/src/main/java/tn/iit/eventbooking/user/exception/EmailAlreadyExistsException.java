package tn.iit.eventbooking.user.exception;

/** Thrown when the email already belongs to another user. Mapped to 409. */
public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException(String email) {
        super("A user with email " + email + " already exists");
    }
}
