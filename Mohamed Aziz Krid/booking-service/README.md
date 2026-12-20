# booking-service

Event Booking project, owner: **Mohamed Aziz Krid**. Port **8084**, package `tn.iit.eventbooking.booking`, its own in-memory H2 database.

Stores the bookings: which user booked how many seats for which event.
Calls **user-service** (8081) and **event-service** (8083) with OpenFeign.

## Run

    ./mvnw spring-boot:run        (Windows: mvnw.cmd spring-boot:run)
    ./mvnw test


H2 console: http://localhost:8084/h2-console (JDBC URL `jdbc:h2:mem:bookingdb`, user `sa`, no password).

## Endpoints

| Request | Success | Errors |
|---|---|---|
| `POST /api/bookings` `{userId, eventId, seats}` | 201 | 400, 404 user or event, 409 not enough seats, 503 |
| `GET /api/bookings/{id}` | 200 | 404 |
| `GET /api/bookings?userId=1` | 200 | 400 |
| `DELETE /api/bookings/{id}` | 200, the cancelled booking | 404, 409 already cancelled, 503 |

Every error uses the common format:

```json
{ "status": 404, "message": "Booking 99 not found", "errors": {} }
```

When the validation fails, `errors` contains the invalid fields: `{ "seats": "seats must be at least 1" }`.

Import `booking-service.postman_collection.json` in Postman to try them. It needs user 1 and event 1 to exist.
Run request 11 separately, after stopping event-service.

## What each class does

| Class | Role |
|---|---|
| `BookingServiceApplication` | Starts the application and turns on the Feign clients |
| `BookingController` | Receives the HTTP requests and calls the service. Only uses DTOs |
| `BookingService` | The business rules: create, read, cancel |
| `BookingRepository` | Database access. `cancelIfConfirmed` cancels only a CONFIRMED booking |
| `Booking`, `BookingStatus` | The table and its two statuses |
| `BookingRequest`, `BookingResponse` | The JSON received (validated) and the JSON returned |
| `UserClient`, `EventClient`, `UserDto` | The HTTP calls to the other services |
| `BookingNotFoundException`, `BookingAlreadyCancelledException` | Our own 404 and 409 |
| `GlobalExceptionHandler` | Turns every exception into the common error JSON |
| `ErrorResponse` | The common JSON error body `{status, message, errors}` |

## Questions to expect

- **Why are userId and eventId numbers and not JPA relations?** Users and events are in other databases, so we only keep their ids.
- **What if the booking cannot be saved after the seats were reserved?** We call release to give the seats back.
- **What if event-service is down during a cancel?** We answer 503 and the transaction rolls back, so the booking stays CONFIRMED and can be cancelled later.
- **What if two cancels arrive together?** The UPDATE only matches a CONFIRMED booking, so one succeeds and the other gets 409. Seats are released once.
- **Where does the 503 come from?** Feign throws a `FeignException` when it cannot connect or times out, and `GlobalExceptionHandler` turns it into 503.
