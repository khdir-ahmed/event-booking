package tn.iit.eventbooking.booking.client;

/** The JSON that user-service returns for a user. */
public record UserDto(Long id, String fullName, String email) {
}
