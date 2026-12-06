package com.spirosoft.ozebackend.chargers.adapters.outbound.persistence;

import com.spirosoft.ozebackend.chargers.domain.model.Charger;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationId;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationSummary;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "charger_reservations",
        indexes = @Index(name = "ix_charger_reservations_charger_start", columnList = "charger_id, starts_at"),
        check = @CheckConstraint(name = "ck_charger_reservation_dates", constraint = "starts_at < ends_at"))
public class ChargerReservationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charger_id", nullable = false)
    private Charger charger;

    @Column(name = "starts_at", nullable = false)
    private Instant startDate;

    @Column(name = "ends_at", nullable = false)
    private Instant endDate;

    @Column(name = "reserved_by", nullable = false, length = 254)
    private String reservedBy;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected ChargerReservationEntity() {}

    ChargerReservationEntity(Charger charger, Instant startDate, Instant endDate, String reservedBy) {
        this.charger = charger;
        this.startDate = startDate;
        this.endDate = endDate;
        this.reservedBy = reservedBy;
    }

    ChargerReservation toDomain() {
        return new ChargerReservation(id, charger.getId(), startDate, endDate, reservedBy);
    }

    ChargerReservationSummary toSummary() {
        return new ChargerReservationSummary(new ChargerReservationId(id, false).externalId(),
                charger.getId(), charger.getName(), startDate, endDate);
    }
}
