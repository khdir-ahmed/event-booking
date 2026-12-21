# Event Booking

A small microservices application for a university final project (Spring Boot 3, Java 21, Maven, H2, OpenFeign, Spring Cloud Gateway, Docker).

## Team

| Member | Part |
|---|---|
| Mohamed Baati | API gateway, Docker, README |
| Ahmed Dammak | user-service |
| Youssef Ayadi | announcement-service |
| Ahmed Khdir | event-service |
| Mohamed Aziz Krid | booking-service |

## Topic

Event Booking lets users book seats for events such as concerts or conferences. Organisers publish events and announcements, and the application checks that the user exists and that enough seats are left before it confirms a booking.

## Architecture

```
client (Postman, browser)
        |
        v
  gateway :8080   (the only open port)
   |      |       |       |
   v      v       v       v
 user  announce  event  booking
 :8081  :8082    :8083   :8084
                   ^       |
                   |       |  OpenFeign
 user-service <----+-------+
```

- The client calls only the gateway on port 8080. The gateway reads the start of the path and forwards the request to the right service. The answer comes back unchanged (same status, same JSON).
- booking-service calls user-service (does the user exist?) and event-service (reserve and release seats).
- Each service has its own in-memory H2 database.

## Services

| Service | Owner | Port | Main endpoints | Calls |
|---|---|---|---|---|
| gateway | Mohamed Baati | 8080 | routes `/api/users/**`, `/api/announcements/**`, `/api/events/**`, `/api/bookings/**` | the four services |
| user-service | Ahmed Dammak | 8081 | `POST /api/users`, `GET /api/users`, `GET /api/users/{id}`, `PUT /api/users/{id}`, `DELETE /api/users/{id}` | - |
| announcement-service | Youssef Ayadi | 8082 | `POST /api/announcements`, `GET /api/announcements`, `GET /api/announcements/{id}`, `PUT /api/announcements/{id}`, `DELETE /api/announcements/{id}` | - |
| event-service | Ahmed Khdir | 8083 | `POST /api/events`, `GET /api/events`, `GET /api/events/{id}`, `PUT /api/events/{id}/reserve?seats=n`, `PUT /api/events/{id}/release?seats=n` | - |
| booking-service | Mohamed Aziz Krid | 8084 | `POST /api/bookings`, `GET /api/bookings/{id}`, `GET /api/bookings?userId=`, `DELETE /api/bookings/{id}` (cancel) | user-service, event-service |

See also `services.txt`.

## How to run

You need only Docker Desktop (no Java or Maven). In the folder that holds `docker-compose.yml`:

```
docker compose up --build
```

Useful commands:

| Command | What it does |
|---|---|
| `docker compose up --build` | Builds the images and starts the five containers |
| `docker compose ps` | Lists the containers |
| `docker compose logs <service>` | Shows the logs of one service, e.g. `docker compose logs booking-service` |
| `docker compose stop <service>` | Stops one container, e.g. `docker compose stop event-service` |
| `docker compose down` | Stops and removes everything |

Only the gateway publishes a port, so `http://localhost:8083/api/events` gets no answer: clients call only `http://localhost:8080`.

## Main scenario (through http://localhost:8080)

The Postman collection `event-booking.postman_collection.json` runs these requests in order.

1. Create a user: `POST /api/users` `{"fullName": "Sami Ben Ali", "email": "sami@example.com"}` -> 201
2. Create an event: `POST /api/events` `{"title": "Spring Boot Conference", "date": "2027-06-15", "location": "Tunis", "totalSeats": 50}` -> 201
3. Create an announcement: `POST /api/announcements` `{"title": "Doors open at 9", "message": "Please come early.", "author": "Organiser"}` -> 201
4. List the announcements: `GET /api/announcements` -> 200
5. Book seats: `POST /api/bookings` `{"userId": 1, "eventId": 1, "seats": 2}` -> 201
6. Get the booking: `GET /api/bookings/1` -> 200
7. Cancel the booking: `DELETE /api/bookings/1` -> 200

## Error cases

| Request | Expected |
|---|---|
| `POST /api/bookings` with an unknown user (`"userId": 999`) | 404 User not found |
| `POST /api/bookings` with more seats than are left | 409 Not enough seats available |
| `POST /api/bookings` with an invalid body (`"seats": 0`, no `userId`) | 400 Validation failed |
| `DELETE /api/bookings/1` a second time | 409 already cancelled |
| `docker compose stop event-service`, then `POST /api/bookings` | 503 event-service is unavailable |

With event-service stopped, `GET /api/users` still works: each service runs in its own container.
