package tn.iit.eventbooking.event.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.iit.eventbooking.event.model.Event;

public interface EventRepository extends JpaRepository<Event, Long> {
}
