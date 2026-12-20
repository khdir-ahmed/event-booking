package tn.iit.eventbooking.booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import tn.iit.eventbooking.booking.model.Booking;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    /**
     * Cancels the booking only if it is still CONFIRMED, in a single UPDATE.
     * Returns 1 if it was cancelled, 0 if it was already cancelled. Two requests arriving
     * at the same time can therefore never both succeed and release the seats twice.
     */
    @Modifying(clearAutomatically = true)
    @Query("""
            update Booking b set b.status = BookingStatus.CANCELLED
            where b.id = :id and b.status = BookingStatus.CONFIRMED
            """)
    int cancelIfConfirmed(Long id);
}
