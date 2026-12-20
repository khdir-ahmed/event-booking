package tn.iit.eventbooking.booking.dto;

import tn.iit.eventbooking.booking.model.Booking;
import tn.iit.eventbooking.booking.model.BookingStatus;

import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long userId,
        Long eventId,
        int seats,
        BookingStatus status,
        LocalDateTime createdAt) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.getId(), booking.getUserId(), booking.getEventId(),
                booking.getSeats(), booking.getStatus(), booking.getCreatedAt());
    }
}
