package tn.iit.eventbooking.booking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.eventbooking.booking.client.EventClient;
import tn.iit.eventbooking.booking.client.UserClient;
import tn.iit.eventbooking.booking.dto.BookingRequest;
import tn.iit.eventbooking.booking.dto.BookingResponse;
import tn.iit.eventbooking.booking.model.Booking;
import tn.iit.eventbooking.booking.exception.BookingAlreadyCancelledException;
import tn.iit.eventbooking.booking.exception.BookingNotFoundException;
import tn.iit.eventbooking.booking.repository.BookingRepository;

import java.util.List;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final UserClient userClient;
    private final EventClient eventClient;

    public BookingService(BookingRepository bookingRepository, UserClient userClient, EventClient eventClient) {
        this.bookingRepository = bookingRepository;
        this.userClient = userClient;
        this.eventClient = eventClient;
    }

    /** If a Feign call fails, its exception goes up to GlobalExceptionHandler and nothing is saved. */
    public BookingResponse create(BookingRequest request) {
        // 1. The user must exist
        userClient.getUser(request.userId());

        // 2. event-service checks the event and takes the seats
        eventClient.reserveSeats(request.eventId(), request.seats());

        // 3. Save the booking
        Booking booking = new Booking(request.userId(), request.eventId(), request.seats());
        try {
            return BookingResponse.from(bookingRepository.save(booking));
        } catch (RuntimeException e) {
            giveSeatsBack(booking);
            throw e;
        }
    }

    public BookingResponse findById(Long id) {
        return bookingRepository.findById(id)
                .map(BookingResponse::from)
                .orElseThrow(() -> new BookingNotFoundException(id));
    }

    public List<BookingResponse> findByUser(Long userId) {
        return bookingRepository.findByUserId(userId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    /**
     * The status change and the release are in one transaction: if event-service is down,
     * the exception rolls the status back to CONFIRMED and the client can try again later.
     */
    @Transactional
    public BookingResponse cancel(Long id) {
        if (!bookingRepository.existsById(id)) {
            throw new BookingNotFoundException(id);
        }
        if (bookingRepository.cancelIfConfirmed(id) == 0) {
            throw new BookingAlreadyCancelledException(id);
        }
        BookingResponse booking = findById(id);
        eventClient.releaseSeats(booking.eventId(), booking.seats());
        return booking;
    }

    /** The seats were reserved but the booking could not be saved, so undo the reservation. */
    private void giveSeatsBack(Booking booking) {
        try {
            eventClient.releaseSeats(booking.getEventId(), booking.getSeats());
        } catch (RuntimeException e) {
            log.error("Could not release {} seats of event {}", booking.getSeats(), booking.getEventId(), e);
        }
    }
}
