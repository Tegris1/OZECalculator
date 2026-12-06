package com.spirosoft.ozebackend.chargers;

import com.spirosoft.ozebackend.auth.application.port.inbound.RegisterAccount;
import com.spirosoft.ozebackend.auth.application.port.outbound.AuthTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChargerReservationIntegrationTest {
    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2030-07-14T00:00:00Z"), ZoneOffset.UTC);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RegisterAccount registration;

    @Autowired
    private AuthTokens tokens;

    private long chargerId;
    private String email;
    private String token;

    @BeforeEach
    void setUp() {
        chargerId = jdbc.sql("""
                INSERT INTO chargers (name, time_zone) VALUES ('Test charger', 'Europe/London') RETURNING id
                """).query(Long.class).single();
        email = "charger-test-" + UUID.randomUUID() + "@example.com";
        registration.register("Test rider", email, "test-password");
        token = tokens.issue(email);
    }

    @Test
    void listsExistingChargersForAnonymousRequests() throws Exception {
        String charger = "$[?(@.id == %d)]".formatted(chargerId);
        mvc.perform(get("/api/chargers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(charger + ".name").value(contains("Test charger")))
                .andExpect(jsonPath(charger + ".timeZone").value(contains("Europe/London")));
    }

    @Test
    void persistsTheDatesAndTheAuthenticatedAccount() throws Exception {
        String start = "2030-07-14T21:30:00Z";
        String end = "2030-07-15T03:30:00Z";
        mvc.perform(post("/api/chargers/{id}/reservations", chargerId)
                        .contentType(MediaType.APPLICATION_JSON).content(body(start, end)))
                .andExpect(status().isUnauthorized());
        reserve(chargerId, start, end).andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargerId").value(chargerId))
                .andExpect(jsonPath("$.startDate").value(start))
                .andExpect(jsonPath("$.endDate").value(end))
                .andExpect(jsonPath("$.reservedBy").value(email));

        jdbc.sql("""
                SELECT starts_at, ends_at, reserved_by FROM charger_reservations WHERE charger_id = :chargerId
                """).param("chargerId", chargerId)
                .query((row, number) -> {
                    assertEquals(Instant.parse(start), row.getObject("starts_at", OffsetDateTime.class).toInstant());
                    assertEquals(Instant.parse(end), row.getObject("ends_at", OffsetDateTime.class).toInstant());
                    assertEquals(email, row.getString("reserved_by"));
                    return true;
                }).single();
    }

    @Test
    void acceptsAdjacentBookingsAndRejectsAnOverlap() throws Exception {
        reserve(chargerId, "2030-07-14T10:00:00Z", "2030-07-14T12:00:00Z").andExpect(status().isCreated());
        reserve(chargerId, "2030-07-14T12:00:00Z", "2030-07-14T13:00:00Z").andExpect(status().isCreated());
        reserve(chargerId, "2030-07-14T11:00:00Z", "2030-07-14T13:00:00Z").andExpect(status().isConflict());
    }

    @Test
    void respectsClosedDaysAndExistingWholeDayBookings() throws Exception {
        addDay(LocalDate.of(2030, 7, 15), false);
        addWholeDayReservation(LocalDate.of(2030, 7, 16), "previous@example.com", "CONFIRMED");

        reserve(chargerId, "2030-07-14T22:00:00Z", "2030-07-14T23:00:00Z").andExpect(status().isCreated());
        reserve(chargerId, "2030-07-14T23:00:00Z", "2030-07-15T00:00:00Z").andExpect(status().isConflict());
        reserve(chargerId, "2030-07-16T10:00:00Z", "2030-07-16T11:00:00Z").andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidDatesAndAnUnknownCharger() throws Exception {
        reserve(chargerId, "2030-07-14T12:00:00Z", "2030-07-14T11:00:00Z").andExpect(status().isBadRequest());
        reserve(0, "2030-07-14T10:00:00Z", "2030-07-14T11:00:00Z").andExpect(status().isNotFound());
    }

    @Test
    void enforcesFutureStartAndWholeHourDurations() throws Exception {
        reserve(chargerId, "2030-07-13T23:30:00Z", "2030-07-14T00:30:00Z").andExpect(status().isBadRequest());
        reserve(chargerId, "2030-07-14T10:00:00Z", "2030-07-14T10:30:00Z").andExpect(status().isBadRequest());
        reserve(chargerId, "2030-07-14T10:00:00Z", "2030-07-14T11:30:00Z").andExpect(status().isBadRequest());
        reserve(chargerId, "2030-07-14T10:00:00Z", "2030-07-14T17:00:00Z").andExpect(status().isBadRequest());
        reserve(chargerId, "2030-07-14T10:00:00Z", "2030-07-14T16:00:01Z").andExpect(status().isBadRequest());
        assertEquals(0L, jdbc.sql("SELECT COUNT(*) FROM charger_reservations WHERE charger_id = :id")
                .param("id", chargerId).query(Long.class).single());
    }

    @Test
    void onlyTheOwnerCanCancelAndTheSlotCanBeRebooked() throws Exception {
        String start = "2030-07-14T10:00:00Z";
        String end = "2030-07-14T11:00:00Z";
        reserve(chargerId, start, end).andExpect(status().isCreated());
        long reservationId = jdbc.sql("SELECT id FROM charger_reservations WHERE charger_id = :id")
                .param("id", chargerId).query(Long.class).single();
        String otherEmail = "charger-test-" + UUID.randomUUID() + "@example.com";
        registration.register("Other rider", otherEmail, "test-password");
        String otherToken = tokens.issue(otherEmail);

        mvc.perform(delete("/api/chargers/reservations/{id}", reservationId)).andExpect(status().isUnauthorized());
        cancelAs(otherToken, Long.toString(reservationId)).andExpect(status().isNotFound());
        reserveAs(otherToken, chargerId, start, end).andExpect(status().isConflict());
        cancelAs(token, Long.toString(reservationId)).andExpect(status().isNoContent());
        cancelAs(token, Long.toString(reservationId)).andExpect(status().isNoContent());

        mvc.perform(get("/api/chargers/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.chargerId == %d)]".formatted(chargerId)).isEmpty());
        mvc.perform(get("/api/chargers/reservations/mine").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        assertTrue(jdbc.sql("SELECT cancelled_at IS NOT NULL FROM charger_reservations WHERE id = :id")
                .param("id", reservationId).query(Boolean.class).single());
        reserveAs(otherToken, chargerId, start, end).andExpect(status().isCreated());
    }

    @Test
    void cancelsAnOwnedWholeDayBookingAndReopensTheDay() throws Exception {
        long bookingId = addWholeDayReservation(LocalDate.of(2030, 7, 16), email, "CONFIRMED");
        cancelAs(token, "day-" + bookingId).andExpect(status().isNoContent());
        mvc.perform(get("/api/chargers/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.chargerId == %d)]".formatted(chargerId)).isEmpty());
        reserve(chargerId, "2030-07-16T10:00:00Z", "2030-07-16T11:00:00Z").andExpect(status().isCreated());
    }

    @Test
    void listsPublicBookingsWithoutOwnersAndFiltersPersonalBookingsByToken() throws Exception {
        String otherEmail = "charger-test-" + UUID.randomUUID() + "@example.com";
        registration.register("Other rider", otherEmail, "test-password");
        String otherToken = tokens.issue(otherEmail);
        reserve(chargerId, "2030-07-14T10:00:00Z", "2030-07-14T11:00:00Z").andExpect(status().isCreated());
        reserveAs(otherToken, chargerId, "2030-07-14T11:00:00Z", "2030-07-14T12:00:00Z")
                .andExpect(status().isCreated());
        addWholeDayReservation(LocalDate.of(2026, 10, 25), email, "CONFIRMED");
        addWholeDayReservation(LocalDate.of(2030, 7, 15), otherEmail, "CANCELLED");

        String chargerBookings = "$[?(@.chargerId == %d)]".formatted(chargerId);
        mvc.perform(get("/api/chargers/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(chargerBookings + ".startDate").value(contains(
                        "2026-10-24T23:00:00Z", "2030-07-14T10:00:00Z", "2030-07-14T11:00:00Z")))
                .andExpect(jsonPath(chargerBookings + ".endDate").value(contains(
                        "2026-10-26T00:00:00Z", "2030-07-14T11:00:00Z", "2030-07-14T12:00:00Z")))
                .andExpect(jsonPath(chargerBookings + ".chargerName").value(
                        contains("Test charger", "Test charger", "Test charger")))
                .andExpect(jsonPath("$[*].reservedBy").isEmpty());

        mvc.perform(get("/api/chargers/reservations/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/chargers/reservations/mine").param("reservedBy", otherEmail)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$[*].startDate").value(contains("2026-10-24T23:00:00Z", "2030-07-14T10:00:00Z")));
        mvc.perform(get("/api/chargers/reservations/mine").header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].startDate").value(contains("2030-07-14T11:00:00Z")));
    }

    private long addWholeDayReservation(LocalDate date, String owner, String status) {
        return jdbc.sql("""
                INSERT INTO reservations (charger_day_id, reserved_by, created_at, status)
                VALUES (:dayId, :owner, CURRENT_TIMESTAMP, :status)
                RETURNING id
                """).param("dayId", addDay(date, true)).param("owner", owner).param("status", status)
                .query(Long.class).single();
    }

    private long addDay(LocalDate date, boolean open) {
        return jdbc.sql("""
                INSERT INTO charger_days (charger_id, availability_date, open_for_booking)
                VALUES (:chargerId, :date, :open) RETURNING id
                """).param("chargerId", chargerId).param("date", date).param("open", open)
                .query(Long.class).single();
    }

    private ResultActions reserve(long id, String start, String end) throws Exception {
        return reserveAs(token, id, start, end);
    }

    private ResultActions reserveAs(String bearerToken, long id, String start, String end) throws Exception {
        return mvc.perform(post("/api/chargers/{id}/reservations", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body(start, end)));
    }

    private ResultActions cancelAs(String bearerToken, String id) throws Exception {
        return mvc.perform(delete("/api/chargers/reservations/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken));
    }

    private String body(String start, String end) {
        return """
                {"startDate":"%s","endDate":"%s"}
                """.formatted(start, end);
    }
}
