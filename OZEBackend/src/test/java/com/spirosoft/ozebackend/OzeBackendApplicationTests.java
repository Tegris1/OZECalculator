package com.spirosoft.ozebackend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class OzeBackendApplicationTests {

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void confirmedReservationBlocksRebookingUntilCancelled() {
        long chargerId = jdbcClient.sql("""
                INSERT INTO chargers (name, time_zone) VALUES ('Test charger', 'Europe/London') RETURNING id
                """).query(Long.class).single();
        long chargerDayId = jdbcClient.sql("""
                INSERT INTO charger_days (charger_id, availability_date, open_for_booking)
                VALUES (:chargerId, CURRENT_DATE, true) RETURNING id
                """).param("chargerId", chargerId).query(Long.class).single();
        var bookDay = jdbcClient.sql("""
                INSERT INTO reservations (charger_day_id, reserved_by, created_at, status)
                VALUES (:dayId, 'test-account', CURRENT_TIMESTAMP, 'CONFIRMED')
                ON CONFLICT (charger_day_id) WHERE status = 'CONFIRMED' DO NOTHING
                """).param("dayId", chargerDayId);

        assertEquals(1, bookDay.update());
        assertEquals(0, bookDay.update());

        jdbcClient.sql("""
                UPDATE reservations SET status = 'CANCELLED' WHERE charger_day_id = :dayId
                """).param("dayId", chargerDayId).update();
        assertEquals(1, bookDay.update());
    }
}
