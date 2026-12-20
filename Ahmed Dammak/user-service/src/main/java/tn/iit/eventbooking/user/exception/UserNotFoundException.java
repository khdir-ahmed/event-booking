package tn.iit.eventbooking.user.exception;

/** Thrown when no user has the given id. Mapped to 404. */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(Long id) {
        super("User " + id + " not found");
    }
}
