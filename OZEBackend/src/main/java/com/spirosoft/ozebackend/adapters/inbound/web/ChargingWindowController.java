package com.spirosoft.ozebackend.adapters.inbound.web;

import com.spirosoft.ozebackend.application.port.inbound.FindChargingWindow;
import com.spirosoft.ozebackend.domain.model.ChargingWindow;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/energy")
@RequiredArgsConstructor
public class ChargingWindowController {
    private final FindChargingWindow findChargingWindow;
    private final ChargingWindowHttpPresenter presenter;

    @GetMapping("/charging-window")
    public ResponseEntity<ChargingWindowResponse> getChargingWindow(
            @RequestParam("hours") int hours, @RequestParam("days") int days){
                if(hours < 1 || hours > 6){
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "hours must be between 1 and 6"
                    );
                }
                if(days <= 0 || days > 3){
                    throw new ResponseStatusException
                            (HttpStatus.BAD_REQUEST,"days cannot be negative");
                }
                return findChargingWindow.execute(hours, days, presenter);
    }
}
