package tn.iit.eventbooking.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "event-service", url = "${event-service.url}")
public interface EventClient {

    @PutMapping("/api/events/{id}/reserve")
    void reserveSeats(@PathVariable("id") Long id, @RequestParam("seats") int seats);

    @PutMapping("/api/events/{id}/release")
    void releaseSeats(@PathVariable("id") Long id, @RequestParam("seats") int seats);
}
