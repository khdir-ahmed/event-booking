package tn.iit.eventbooking.event.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.iit.eventbooking.event.dto.EventDTO;
import tn.iit.eventbooking.event.service.EventService;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<EventDTO> create(@Valid @RequestBody EventDTO dto) {
        EventDTO created = eventService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<EventDTO> getAll() {
        return eventService.findAll();
    }

    @GetMapping("/{id}")
    public EventDTO getById(@PathVariable Long id) {
        return eventService.findById(id);
    }

    // Contract with booking-service: PUT /api/events/{id}/reserve?seats=n
    @PutMapping("/{id}/reserve")
    public EventDTO reserve(@PathVariable Long id, @RequestParam int seats) {
        return eventService.reserve(id, seats);
    }

    // Contract with booking-service: PUT /api/events/{id}/release?seats=n
    @PutMapping("/{id}/release")
    public EventDTO release(@PathVariable Long id, @RequestParam int seats) {
        return eventService.release(id, seats);
    }
}
