package com.spirosoft.ozebackend.chargers.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
// Hibernate exports a parenthesized expression as an index, so PostgreSQL can apply the predicate.
@Table(name = "reservations", indexes = @Index(
        name = "uq_reservations_confirmed_charger_day", columnList = "(charger_day_id)", unique = true,
        options = "WHERE status = 'CONFIRMED'"))
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charger_day_id", nullable = false)
    private ChargerDay chargerDay;

    @Column(name = "reserved_by", nullable = false)
    private String reservedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    public Reservation(ChargerDay chargerDay, String reservedBy, Instant createdAt) {
        this.chargerDay = chargerDay;
        this.reservedBy = reservedBy;
        this.createdAt = createdAt;
        this.status = ReservationStatus.CONFIRMED;
    }

    public void cancel() {
        status = ReservationStatus.CANCELLED;
    }
}
