package tn.iit.eventbooking.event.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.eventbooking.event.dto.EventDTO;
import tn.iit.eventbooking.event.exception.BadRequestException;
import tn.iit.eventbooking.event.exception.ConflictException;
import tn.iit.eventbooking.event.exception.ResourceNotFoundException;
import tn.iit.eventbooking.event.model.Event;
import tn.iit.eventbooking.event.repository.EventRepository;

@Service
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public List<EventDTO> findAll() {
        List<EventDTO> result = new ArrayList<>();
        for (Event event : eventRepository.findAll()) {
            result.add(toDTO(event));
        }
        return result;
    }

    public EventDTO findById(Long id) {
        return toDTO(findEvent(id));
    }

    public EventDTO create(EventDTO dto) {
        Event event = new Event(dto.getTitle(), dto.getDate(), dto.getLocation(), dto.getTotalSeats());
        return toDTO(eventRepository.save(event));
    }

    // Called by booking-service when a booking is created
    @Transactional
    public EventDTO reserve(Long id, int seats) {
        checkSeats(seats);
        Event event = findEvent(id);
        if (seats > event.getAvailableSeats()) {
            throw new ConflictException("Not enough seats for event " + id + ": "
                    + event.getAvailableSeats() + " left, " + seats + " requested");
        }
        event.setAvailableSeats(event.getAvailableSeats() - seats);
        return toDTO(eventRepository.save(event));
    }

    // Called by booking-service when a booking is cancelled
    @Transactional
    public EventDTO release(Long id, int seats) {
        checkSeats(seats);
        Event event = findEvent(id);
        int newAvailable = Math.min(event.getAvailableSeats() + seats, event.getTotalSeats());
        event.setAvailableSeats(newAvailable);
        return toDTO(eventRepository.save(event));
    }

    private void checkSeats(int seats) {
        if (seats < 1) {
            throw new BadRequestException("Seats must be at least 1");
        }
    }

    private Event findEvent(Long id) {
        Optional<Event> optional = eventRepository.findById(id);
        if (optional.isEmpty()) {
            throw new ResourceNotFoundException("Event " + id + " not found");
        }
        return optional.get();
    }

    private EventDTO toDTO(Event event) {
        return new EventDTO(event.getId(), event.getTitle(), event.getDate(), event.getLocation(),
                event.getTotalSeats(), event.getAvailableSeats());
    }
}
