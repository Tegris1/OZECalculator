package com.spirosoft.ozebackend.chargers.adapters.outbound.persistence;

import com.spirosoft.ozebackend.chargers.application.ReservationRejectedException;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerReservationStore;
import com.spirosoft.ozebackend.chargers.domain.model.Charger;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationId;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationSummary;
import com.spirosoft.ozebackend.chargers.domain.model.Reservation;
import com.spirosoft.ozebackend.chargers.domain.model.ReservationStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static com.spirosoft.ozebackend.chargers.application.ReservationRejectedException.Reason.CHARGER_NOT_FOUND;
import static com.spirosoft.ozebackend.chargers.application.ReservationRejectedException.Reason.CHARGER_UNAVAILABLE;

@Repository
@RequiredArgsConstructor
public class JpaChargerReservationStore implements ChargerReservationStore {
    private final EntityManager entityManager;

    /**
     * Holds a lock on the charger until the transaction commits so competing
     * requests cannot both pass the availability checks for the same slot.
     */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ChargerReservation create(long chargerId, Instant startDate, Instant endDate, String reservedBy) {
        Charger charger = entityManager.find(Charger.class, chargerId, LockModeType.PESSIMISTIC_WRITE);
        if (charger == null) {
            throw new ReservationRejectedException(CHARGER_NOT_FOUND, "The charger does not exist.");
        }
        if (overlapsReservation(chargerId, startDate, endDate) || hasUnavailableDay(charger, startDate, endDate)) {
            throw new ReservationRejectedException(CHARGER_UNAVAILABLE, "The charger is unavailable during the requested time.");
        }

        var reservation = new ChargerReservationEntity(charger, startDate, endDate, reservedBy);
        entityManager.persist(reservation);
        return reservation.toDomain();
    }

    @Override
    @Transactional
    public boolean cancel(ChargerReservationId id, String reservedBy, Instant cancelledAt) {
        if (id.wholeDay()) {
            return entityManager.createQuery("""
                    update Reservation r set r.status = :cancelled
                    where r.id = :id and r.reservedBy = :owner
                    """)
                    .setParameter("cancelled", ReservationStatus.CANCELLED)
                    .setParameter("id", id.value())
                    .setParameter("owner", reservedBy)
                    .executeUpdate() > 0;
        }
        return entityManager.createQuery("""
                update ChargerReservationEntity r set r.cancelledAt = coalesce(r.cancelledAt, :cancelledAt)
                where r.id = :id and r.reservedBy = :owner
                """)
                .setParameter("cancelledAt", cancelledAt)
                .setParameter("id", id.value())
                .setParameter("owner", reservedBy)
                .executeUpdate() > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChargerReservationSummary> find(Optional<String> reservedBy) {
        String owner = reservedBy.orElse(null);
        var timedBookings = entityManager.createQuery("""
                select r from ChargerReservationEntity r join fetch r.charger
                where r.cancelledAt is null and (:owner is null or r.reservedBy = :owner)
                """, ChargerReservationEntity.class)
                .setParameter("owner", owner)
                .getResultList();
        var wholeDayBookings = entityManager.createQuery("""
                select r from Reservation r join fetch r.chargerDay d join fetch d.charger
                where r.status = :confirmed and (:owner is null or r.reservedBy = :owner)
                """, Reservation.class)
                .setParameter("confirmed", ReservationStatus.CONFIRMED)
                .setParameter("owner", owner)
                .getResultList();

        return Stream.concat(timedBookings.stream().map(ChargerReservationEntity::toSummary),
                        wholeDayBookings.stream().map(this::wholeDaySummary))
                .sorted(Comparator.comparing(ChargerReservationSummary::startDate)
                        .thenComparingLong(ChargerReservationSummary::chargerId)
                        .thenComparing(ChargerReservationSummary::id))
                .toList();
    }

    private ChargerReservationSummary wholeDaySummary(Reservation reservation) {
        var day = reservation.getChargerDay();
        Charger charger = day.getCharger();
        ZoneId zone = ZoneId.of(charger.getTimeZone());
        var date = day.getAvailabilityDate();
        return new ChargerReservationSummary(new ChargerReservationId(reservation.getId(), true).externalId(),
                charger.getId(), charger.getName(),
                date.atStartOfDay(zone).toInstant(), date.plusDays(1).atStartOfDay(zone).toInstant());
    }

    private boolean overlapsReservation(long chargerId, Instant startDate, Instant endDate) {
        return !entityManager.createQuery("""
                select r.id from ChargerReservationEntity r
                where r.charger.id = :chargerId and r.cancelledAt is null
                and r.startDate < :endDate and r.endDate > :startDate
                """, Long.class)
                .setParameter("chargerId", chargerId)
                .setParameter("startDate", startDate)
                .setParameter("endDate", endDate)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    /**
     * Uses the charger's local dates for whole-day availability. The end instant
     * is exclusive, so a booking ending at midnight does not occupy the next day.
     */
    private boolean hasUnavailableDay(Charger charger, Instant startDate, Instant endDate) {
        ZoneId zone = ZoneId.of(charger.getTimeZone());
        return !entityManager.createQuery("""
                select d.id from ChargerDay d
                where d.charger = :charger and d.availabilityDate between :firstDay and :lastDay
                and (d.openForBooking = false or exists (
                    select r.id from Reservation r where r.chargerDay = d and r.status = :confirmed
                ))
                """, Long.class)
                .setParameter("charger", charger)
                .setParameter("firstDay", startDate.atZone(zone).toLocalDate())
                .setParameter("lastDay", endDate.minusNanos(1).atZone(zone).toLocalDate())
                .setParameter("confirmed", ReservationStatus.CONFIRMED)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }
}
