# announcement-service

Event Booking project, owner: **Youssef Ayadi**. Port **8082**, package `tn.iit.eventbooking.announcement`, its own in-memory H2 database. It calls no other service and no other service calls it; clients reach it through the gateway.

## Endpoints

| Method | URL | Result |
|---|---|---|
| POST | `/api/announcements` | 201, 400 if invalid, 409 if the title already exists |
| GET | `/api/announcements` | 200, list, newest first |
| GET | `/api/announcements/{id}` | 200, 404 |
| PUT | `/api/announcements/{id}` | 200, 400, 404, 409 if the title belongs to another announcement |
| DELETE | `/api/announcements/{id}` | 204, 404 |

Every error uses the common format:

```json
{ "status": 404, "message": "Announcement 99 not found", "errors": {} }
```

## Run

```bash
mvn spring-boot:run
# or
docker build -t announcement-service .
docker run -p 8082:8082 announcement-service
```

H2 console: http://localhost:8082/h2-console (JDBC URL `jdbc:h2:mem:announcementdb`, user `sa`, no password).

Postman: import `announcement-service.postman_collection.json` and run the requests in order on a freshly started service.

## Classes

- **AnnouncementServiceApplication**: starts Spring Boot.
- **model/Announcement**: JPA entity (table ANNOUNCEMENT). The constructor sets `createdAt`; `title` is unique in the database.
- **repository/AnnouncementRepository**: `JpaRepository<Announcement, Long>`; Spring Data writes the SQL from the method names (newest first, title already used).
- **dto/AnnouncementDTO**: what the API sends and receives. Bean Validation rules: title/message/author not blank, message max 500 characters. `id` and `createdAt` are only filled in the answer.
- **service/AnnouncementService**: business logic. `create` and `update` throw `ConflictException` (409) when the title is already used; an announcement may keep its own title on update.
- **controller/AnnouncementController**: maps HTTP to the service, returns DTOs only, `@Valid` on the body, 201 on create, 204 on delete.
- **exception/ResourceNotFoundException, ConflictException**: thrown by the service for 404 and 409.
- **exception/ErrorResponse**: the common JSON error body `{status, message, errors}`.
- **exception/GlobalExceptionHandler**: `@RestControllerAdvice` that turns these exceptions into an `ErrorResponse` with the right status (also invalid/malformed JSON and a non-numeric id).
- **Dockerfile**: multi-stage: Maven + JDK 21 builds the jar, then a JRE 21 image runs it on port 8082.
