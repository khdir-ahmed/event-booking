package tn.iit.eventbooking.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotNull(message = "userId is required") Long userId,
        @NotNull(message = "eventId is required") Long eventId,
        @NotNull(message = "seats is required")
        @Min(value = 1, message = "seats must be at least 1") Integer seats) {
}
