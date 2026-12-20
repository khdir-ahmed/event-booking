# user-service — Event Booking project

Owner: Ahmed Dammak · Port **8081** · Package `tn.iit.eventbooking.user` · Own in-memory H2 database · Calls no other service · Called by **booking-service**

Stores the people who can book seats (full name + email). Plain CRUD.
**Business rule:** two users cannot have the same email → **409**.
booking-service calls `GET /api/users/{id}` before it accepts a booking. If the user is unknown, this service answers **404** and the booking is refused.

## Run

```bash
# with Maven
mvn spring-boot:run

# or with Docker
docker build -t eventbooking/user-service .
docker run -p 8081:8081 eventbooking/user-service
```

H2 console: http://localhost:8081/h2-console (JDBC URL `jdbc:h2:mem:userdb`, user `sa`, empty password).

## Endpoints

| Method | URL | Success | Errors |
|---|---|---|---|
| POST | `/api/users` | 201 + user | 400 invalid, 409 email exists |
| GET | `/api/users` | 200 list | — |
| GET | `/api/users/{id}` | 200 `{id, fullName, email}` | 404 |
| PUT | `/api/users/{id}` | 200 | 400, 404, 409 email belongs to another user |
| DELETE | `/api/users/{id}` | 204 | 404 |

## Error format (same in all 4 services)

```json
{ "status": 404, "message": "User 999 not found", "errors": {} }

{ "status": 400, "message": "Validation failed",
  "errors": { "email": "email must be a valid email address" } }
```

`errors` lists each invalid field and its message. It is empty for every other error.

## Demo (Postman)

Import `user-service.postman_collection.json` and run requests 1–4 in order:

1. **Create a user → 201**
   `POST /api/users` `{"fullName":"Ahmed Dammak","email":"ahmed@example.com"}`
2. **Same email again → 409**
   `POST /api/users` `{"fullName":"Someone Else","email":"ahmed@example.com"}`
3. **Invalid email → 400**
   `POST /api/users` `{"fullName":"Bad Email","email":"not-an-email"}`
4. **Unknown id → 404**
   `GET /api/users/999`

## The classes, one by one (for the presentation)

| Layer | Class | What it does |
|---|---|---|
| Boot | `UserServiceApplication` | `main` method. `@SpringBootApplication` turns on auto-configuration and component scanning for the package. |
| Entity | `entity/User` | JPA entity mapped to the table `users` (`user` is a reserved word in H2). Fields: `id` (auto-generated with IDENTITY), `fullName`, `email` (`unique = true` in the DB as a second safety net). It is **never** returned by the controller. |
| Repository | `repository/UserRepository` | Extends `JpaRepository<User, Long>`, so it gets save/findById/findAll/delete for free. Two derived queries: `existsByEmailIgnoreCase` (used on create) and `existsByEmailIgnoreCaseAndIdNot` (used on update, so that a user who keeps their own email does not get a 409). |
| DTO | `dto/UserRequest` | Request body for POST/PUT (a Java record). Bean Validation: `@NotBlank` on both fields and `@Email` on email. `@Valid` in the controller triggers it, and a failure gives a 400. |
| DTO | `dto/UserResponse` | What the API returns: `{id, fullName, email}`. `from(User)` converts entity → DTO. |
| Service | `service/UserService` | Business logic, `@Transactional`. Enforces the unique-email rule (throws `EmailAlreadyExistsException`), throws `UserNotFoundException` for unknown ids, trims and lower-cases the email so `A@x.com` and `a@x.com` count as the same address, and converts entities to DTOs. |
| Controller | `controller/UserController` | `@RestController` on `/api/users`. Only receives and returns DTOs. POST returns `201 Created` with a `Location` header, DELETE returns `204 No Content`. No try/catch: errors go to the global handler. |
| Exception | `exception/UserNotFoundException` | Custom runtime exception, mapped to 404. |
| Exception | `exception/EmailAlreadyExistsException` | Custom runtime exception, mapped to 409. |
| Exception | `exception/ErrorResponse` | The common error JSON (record): `status`, `message`, `errors` (field → message). Same in all four services. |
| Exception | `exception/GlobalExceptionHandler` | `@RestControllerAdvice`: one place that turns every exception into `ErrorResponse`. Validation error / bad JSON / non-numeric id → 400. Not found → 404. Duplicate email (and the DB unique-constraint fallback) → 409. Anything else → 500. |

Other files:
- `application.properties`: `server.port=8081` and its own H2 database `jdbc:h2:mem:userdb`. `ddl-auto=create-drop` creates the table at startup.
- `Dockerfile`: multi-stage. Stage 1 builds the jar on `maven:3.9-eclipse-temurin-21`. Stage 2 copies only the jar into the small `eclipse-temurin:21-jre` image, `EXPOSE 8081`.
- No 503 here: this service calls no other service, so it can never get "dependency down".

## Likely questions at the demo

- **Why DTOs instead of returning the entity?** They separate the API contract from the database model, keep internal fields from leaking, and avoid JPA lazy-loading and serialization problems.
- **Why check the email in the service when the DB already has a unique constraint?** It gives a clean 409 with a clear message. The DB constraint (caught as `DataIntegrityViolationException` → 409) still covers two requests arriving at the same moment.
- **Why `IdNot` on update?** So a user can keep their own email when they change their name.
- **Why does each service have its own database?** It is the database-per-service pattern: services stay loosely coupled and can be deployed on their own. booking-service only talks to this one over HTTP.
