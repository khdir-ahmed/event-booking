# event-service

Event Booking project, owner: **Ahmed Khdir**. Port **8083**, package `tn.iit.eventbooking.event`, its own in-memory H2 database. It calls no other service; **booking-service** calls it.

## Endpoints

| Method | URL | Result |
|---|---|---|
| POST | `/api/events` | 201, 400 if invalid |
| GET | `/api/events` | 200, list |
| GET | `/api/events/{id}` | 200, 404 |
| PUT | `/api/events/{id}/reserve?seats=n` | 200, 400 if n < 1, 404, 409 if not enough seats |
| PUT | `/api/events/{id}/release?seats=n` | 200, 400 if n < 1, 404 (never above totalSeats) |

The reserve/release URLs are the contract with booking-service: do not change them.

Every error uses the common format:

```json
{ "status": 404, "message": "Event 99 not found", "errors": {} }
```

## Run

```bash
mvn spring-boot:run
# or
docker build -t event-service .
docker run -p 8083:8083 event-service
```

H2 console: http://localhost:8083/h2-console (JDBC URL `jdbc:h2:mem:eventdb`, user `sa`, no password).

Postman: import `event-service.postman_collection.json` and run the 5 demo requests in order.

## Classes

- **EventServiceApplication**: starts Spring Boot.
- **model/Event**: JPA entity (table EVENT). The constructor sets `availableSeats = totalSeats`. `date` is stored in column `event_date` because `date` is reserved in H2.
- **repository/EventRepository**: `JpaRepository<Event, Long>`; Spring Data writes the SQL.
- **dto/EventDTO**: what the API sends and receives. Bean Validation rules: title/location not blank, date in the future, totalSeats ≥ 1. `availableSeats` is only filled in the answer.
- **service/EventService**: business logic. `reserve` throws `ConflictException` (409) when seats > availableSeats; `release` adds seats back but caps at totalSeats; both are `@Transactional`.
- **controller/EventController**: maps HTTP to the service, returns DTOs only, `@Valid` on the body, 201 on create.
- **exception/ResourceNotFoundException, ConflictException, BadRequestException**: thrown by the service for 404, 409 and 400.
- **exception/ErrorResponse**: the common JSON error body `{status, message, errors}`.
- **exception/GlobalExceptionHandler**: `@RestControllerAdvice` that turns every exception into an `ErrorResponse` with the right status (also invalid/malformed JSON, missing or wrong `seats` parameter).
- **Dockerfile**: multi-stage: Maven + JDK 21 builds the jar, then a JRE 21 image runs it on port 8083.
