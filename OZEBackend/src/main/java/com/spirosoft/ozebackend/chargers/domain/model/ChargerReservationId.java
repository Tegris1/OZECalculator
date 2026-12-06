package com.spirosoft.ozebackend.chargers.domain.model;

import java.util.Optional;

public record ChargerReservationId(long value, boolean wholeDay) {
    private static final String WHOLE_DAY_PREFIX = "day-";

    public static Optional<ChargerReservationId> parse(String id) {
        boolean wholeDay = id.startsWith(WHOLE_DAY_PREFIX);
        String number = wholeDay ? id.substring(WHOLE_DAY_PREFIX.length()) : id;
        try {
            long value = Long.parseLong(number);
            return value > 0 ? Optional.of(new ChargerReservationId(value, wholeDay)) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    public String externalId() {
        return wholeDay ? WHOLE_DAY_PREFIX + value : Long.toString(value);
    }
}
