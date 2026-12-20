package tn.iit.eventbooking.booking;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.iit.eventbooking.booking.model.Booking;
import tn.iit.eventbooking.booking.repository.BookingRepository;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the whole service with real Feign calls to small fake user and event services. */
@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    static final List<String> calls = new CopyOnWriteArrayList<>();
    static volatile int userStatus;
    static volatile int eventStatus;
    static final HttpServer userService = fakeService(true);
    static final HttpServer eventService = fakeService(false);

    @Autowired
    MockMvc mvc;
    @MockitoSpyBean
    BookingRepository repository;

    static HttpServer fakeService(boolean user) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                calls.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
                byte[] body = "{\"id\":1,\"fullName\":\"Test User\",\"email\":\"test@example.com\"}".getBytes();
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(user ? userStatus : eventStatus, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry registry) {
        registry.add("user-service.url", () -> "http://localhost:" + userService.getAddress().getPort());
        registry.add("event-service.url", () -> "http://localhost:" + eventService.getAddress().getPort());
    }

    @BeforeEach
    void reset() {
        repository.deleteAll();
        calls.clear();
        userStatus = 200;
        eventStatus = 200;
    }

    @AfterAll
    static void stop() {
        userService.stop(0);
        eventService.stop(0);
    }

    ResultActions book(String json) throws Exception {
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions bookTwoSeats() throws Exception {
        return book("{\"userId\":1,\"eventId\":5,\"seats\":2}");
    }

    Long savedBooking() {
        return repository.save(new Booking(1L, 5L, 2)).getId();
    }

    @Test
    void createChecksUserThenReservesThenSaves() throws Exception {
        bookTwoSeats().andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        assertThat(calls).containsExactly("GET /api/users/1", "PUT /api/events/5/reserve?seats=2");
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void invalidDataIs400AndCallsNobody() throws Exception {
        book("{\"userId\":1,\"eventId\":5,\"seats\":0}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.seats").value("seats must be at least 1"));
        book("{}").andExpect(status().isBadRequest());
        book("not json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request"));
        mvc.perform(get("/api/bookings/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for 'id'"));
        mvc.perform(get("/api/bookings")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parameter 'userId' is required"));
        assertThat(calls).isEmpty();
    }

    @Test
    void unknownUserIs404AndReservesNothing() throws Exception {
        userStatus = 404;
        bookTwoSeats().andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User not found"));
        assertThat(calls).containsExactly("GET /api/users/1");
    }

    @Test
    void eventErrorsAreTranslatedAndNothingIsSaved() throws Exception {
        eventStatus = 404;
        bookTwoSeats().andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Event not found"));
        eventStatus = 409;
        bookTwoSeats().andExpect(status().isConflict());
        eventStatus = 500;
        bookTwoSeats().andExpect(status().isServiceUnavailable());
        assertThat(repository.count()).isZero();
    }

    @Test
    void seatsAreReleasedWhenSavingFails() throws Exception {
        doThrow(new DataIntegrityViolationException("test")).when(repository).save(any());
        bookTwoSeats().andExpect(status().isInternalServerError());
        assertThat(calls).last().isEqualTo("PUT /api/events/5/release?seats=2");
    }

    @Test
    void readBookings() throws Exception {
        Long id = savedBooking();
        mvc.perform(get("/api/bookings/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.seats").value(2));
        mvc.perform(get("/api/bookings/999999")).andExpect(status().isNotFound())
                .andExpect(content().json(
                        "{\"status\":404,\"message\":\"Booking 999999 not found\",\"errors\":{}}", JsonCompareMode.STRICT));
        mvc.perform(get("/api/bookings?userId=1")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/bookings?userId=2")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void cancelReleasesSeatsOnlyOnce() throws Exception {
        Long id = savedBooking();
        mvc.perform(delete("/api/bookings/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(delete("/api/bookings/" + id)).andExpect(status().isConflict());
        mvc.perform(delete("/api/bookings/999999")).andExpect(status().isNotFound());
        assertThat(calls).containsExactly("PUT /api/events/5/release?seats=2");
    }

    @Test
    void cancelStaysConfirmedWhenEventServiceFails() throws Exception {
        Long id = savedBooking();
        eventStatus = 503;
        mvc.perform(delete("/api/bookings/" + id)).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/bookings/" + id)).andExpect(jsonPath("$.status").value("CONFIRMED"));
    }
}
