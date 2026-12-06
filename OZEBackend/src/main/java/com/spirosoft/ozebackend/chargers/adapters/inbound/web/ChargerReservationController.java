package com.spirosoft.ozebackend.chargers.adapters.inbound.web;

import com.spirosoft.ozebackend.chargers.application.ReservationRejectedException;
import com.spirosoft.ozebackend.chargers.application.port.inbound.CancelChargerReservation;
import com.spirosoft.ozebackend.chargers.application.port.inbound.FindChargerReservations;
import com.spirosoft.ozebackend.chargers.application.port.inbound.ReserveCharger;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/chargers")
@RequiredArgsConstructor
public class ChargerReservationController {
    private final ReserveCharger reservations;
    private final FindChargerReservations reservationQueries;
    private final CancelChargerReservation cancellations;

    @GetMapping("/reservations")
    public List<ChargerReservationSummary> allReservations() {
        return reservationQueries.find(Optional.empty());
    }

    @GetMapping("/reservations/mine")
    public ResponseEntity<List<ChargerReservationSummary>> myReservations(Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(reservationQueries.find(Optional.of(principal.getName())));
    }

    @DeleteMapping("/reservations/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable("reservationId") String reservationId, Principal principal) {
        if (!cancellations.cancel(reservationId, principal.getName())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found.");
        }
    }

    @PostMapping("/{chargerId}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ChargerReservation create(@PathVariable("chargerId") long chargerId,
                                     @Valid @RequestBody ReservationRequest request, Principal principal) {
        try {
            return reservations.reserve(chargerId, request.startDate(), request.endDate(), principal.getName());
        } catch (ReservationRejectedException exception) {
            HttpStatus status = switch (exception.reason()) {
                case INVALID_DATES -> HttpStatus.BAD_REQUEST;
                case CHARGER_NOT_FOUND -> HttpStatus.NOT_FOUND;
                case CHARGER_UNAVAILABLE -> HttpStatus.CONFLICT;
            };
            throw new ResponseStatusException(status, exception.getMessage(), exception);
        }
    }

    public record ReservationRequest(@NotNull Instant startDate, @NotNull Instant endDate) {}
}
