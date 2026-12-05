package com.spirosoft.ozebackend.chargers.domain.model;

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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "charger_days", indexes = @Index(
        name = "uq_charger_days_charger_date", columnList = "charger_id, availability_date", unique = true))
public class ChargerDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charger_id", nullable = false)
    private Charger charger;

    @Column(name = "availability_date", nullable = false)
    private LocalDate availabilityDate;

    @Column(name = "open_for_booking", nullable = false)
    private boolean openForBooking;

    public ChargerDay(Charger charger, LocalDate availabilityDate, boolean openForBooking) {
        this.charger = charger;
        this.availabilityDate = availabilityDate;
        this.openForBooking = openForBooking;
    }
}
